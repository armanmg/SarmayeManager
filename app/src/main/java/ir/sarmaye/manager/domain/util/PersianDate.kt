package ir.sarmaye.manager.domain.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class PersianDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<PersianDate> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) { "Invalid Jalali day $day for $year/$month (max $maxDay)" }
    }

    val monthNameFa: String
        get() = MONTH_NAMES_FA[month - 1]

    fun formatNumeric(persianDigits: Boolean = true): String {
        val raw = "%04d/%02d/%02d".format(year, month, day)
        return if (persianDigits) raw.toPersianDigits() else raw
    }

    fun formatLong(persianDigits: Boolean = true): String {
        val raw = "$day $monthNameFa $year"
        return if (persianDigits) raw.toPersianDigits() else raw
    }

    fun addMonths(monthsToAdd: Int): PersianDate {
        val totalMonths = (year * 12) + (month - 1) + monthsToAdd
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val maxDay = daysInMonth(newYear, newMonth)
        return PersianDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    fun addDays(daysToAdd: Long): PersianDate {
        return fromLocalDate(toLocalDate().plusDays(daysToAdd))
    }

    fun daysUntil(other: PersianDate): Long {
        return ChronoUnit.DAYS.between(this.toLocalDate(), other.toLocalDate())
    }

    fun toLocalDate(): LocalDate {
        val (gy, gm, gd) = jalaliToGregorian(year, month, day)
        return LocalDate.of(gy, gm, gd)
    }

    fun toEpochMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return toLocalDate()
            .atTime(12, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    override fun compareTo(other: PersianDate): Int {
        return compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
    }

    companion object {
        val MONTH_NAMES_FA = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )

        val WEEKDAY_SHORT_FA = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

        fun today(zoneId: ZoneId = ZoneId.systemDefault()): PersianDate {
            return fromLocalDate(LocalDate.now(zoneId))
        }

        fun fromEpochMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): PersianDate {
            val localDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
            return fromLocalDate(localDate)
        }

        fun fromLocalDate(date: LocalDate): PersianDate {
            val (jy, jm, jd) = gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
            return PersianDate(jy, jm, jd)
        }

        /**
         * 33-year Birashk/Iranian cycle leap-year check (accurate for 1244..1472 SH and beyond).
         */
        fun isLeapYear(year: Int): Boolean {
            val (gy1, gm1, gd1) = jalaliToGregorian(year, 1, 1)
            val (gy2, gm2, gd2) = jalaliToGregorian(year + 1, 1, 1)
            val start = LocalDate.of(gy1, gm1, gd1)
            val end = LocalDate.of(gy2, gm2, gd2)
            return ChronoUnit.DAYS.between(start, end) == 366L
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid month: $month")
        }

        /**
         * Day of week where Saturday = 0, Sunday = 1, ..., Friday = 6
         */
        fun dayOfWeekIndexSaturdayStart(date: PersianDate): Int {
            // java.time.DayOfWeek: MONDAY=1 .. SATURDAY=6, SUNDAY=7
            val dow = date.toLocalDate().dayOfWeek.value
            return (dow + 1) % 7
        }

        fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
            val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
            val gy2 = if (gm > 2) gy + 1 else gy
            var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
            var jy = -1595 + (33 * (days / 12053))
            days %= 12053
            jy += 4 * (days / 1461)
            days %= 1461
            if (days > 365) {
                jy += (days - 1) / 365
                days = (days - 1) % 365
            }
            val jm: Int
            val jd: Int
            if (days < 186) {
                jm = 1 + (days / 31)
                jd = 1 + (days % 31)
            } else {
                jm = 7 + ((days - 186) / 30)
                jd = 1 + ((days - 186) % 30)
            }
            return Triple(jy, jm, jd)
        }

        fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
            val jyAdj = jy + 1595
            var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
                if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
            var gy = 400 * (days / 146097)
            days %= 146097
            if (days > 36524) {
                days--
                gy += 100 * (days / 36524)
                days %= 36524
                if (days >= 365) days++
            }
            gy += 4 * (days / 1461)
            days %= 1461
            if (days > 365) {
                gy += (days - 1) / 365
                days = (days - 1) % 365
            }
            var gd = days + 1
            val salA = intArrayOf(
                0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
                31, 30, 31, 30, 31, 31, 30, 31, 30, 31
            )
            var gm = 0
            while (gm < 13 && gd > salA[gm]) {
                gd -= salA[gm]
                gm++
            }
            return Triple(gy, gm, gd)
        }
    }
}
