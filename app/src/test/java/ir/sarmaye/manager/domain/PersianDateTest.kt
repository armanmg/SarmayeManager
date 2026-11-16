package ir.sarmaye.manager.domain

import ir.sarmaye.manager.domain.util.PersianDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PersianDateTest {

    @Test
    fun gregorianToJalali_knownDates_areExact() {
        // 2026-03-21 == 1405-01-01
        val nowruz1405 = PersianDate.fromLocalDate(LocalDate.of(2026, 3, 21))
        assertEquals(PersianDate(1405, 1, 1), nowruz1405)

        // 2026-08-03 == 1405-05-12 (12 Mordad 1405)
        val mordad12 = PersianDate.fromLocalDate(LocalDate.of(2026, 8, 3))
        assertEquals(PersianDate(1405, 5, 12), mordad12)
        assertEquals("۱۲ مرداد ۱۴۰۵", mordad12.formatLong())

        // 2025-03-20 == 1403-12-30 (leap year 1403)
        val esfand30 = PersianDate.fromLocalDate(LocalDate.of(2025, 3, 20))
        assertEquals(PersianDate(1403, 12, 30), esfand30)
    }

    @Test
    fun roundTrip_gregorianAndJalali_acrossMultipleYears() {
        var date = LocalDate.of(2020, 1, 1)
        val end = LocalDate.of(2030, 12, 31)
        while (!date.isAfter(end)) {
            val jalali = PersianDate.fromLocalDate(date)
            val back = jalali.toLocalDate()
            assertEquals("Mismatch on $date -> $jalali", date, back)
            date = date.plusDays(1)
        }
    }

    @Test
    fun leapYears_areDetectedAccurately() {
        assertTrue(PersianDate.isLeapYear(1399))
        assertTrue(PersianDate.isLeapYear(1403))
        assertFalse(PersianDate.isLeapYear(1404))
        assertFalse(PersianDate.isLeapYear(1405))
        assertTrue(PersianDate.isLeapYear(1408))
    }

    @Test
    fun addMonths_matchesPrdExamplesAndClampsMonthEnd() {
        // PRD example: 12 Mordad 1405 + 3 months = 12 Aban 1405
        val start = PersianDate(1405, 5, 12)
        val after3Months = start.addMonths(3)
        assertEquals(PersianDate(1405, 8, 12), after3Months)
        assertEquals("۱۲ آبان ۱۴۰۵", after3Months.formatLong())

        // End of month clamping: 31 Farvardin 1405 + 6 months = 30 Mehr 1405
        val farvardin31 = PersianDate(1405, 1, 31)
        assertEquals(PersianDate(1405, 7, 30), farvardin31.addMonths(6))

        // Leap Esfand 30 + 12 months = non-leap Esfand 29
        val esfand30 = PersianDate(1403, 12, 30)
        assertEquals(PersianDate(1404, 12, 29), esfand30.addMonths(12))
    }
}
