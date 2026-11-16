package ir.sarmaye.manager.reports

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.sarmaye.manager.R
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentWithDetails
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatProfitLabelFa
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateCustomerReportFile(
        context: Context,
        customer: CustomerEntity,
        investments: List<InvestmentWithDetails>,
        fromDateMillis: Long?,
        toDateMillis: Long?
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "customer_report_${customer.id}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            writeCustomerReportPdf(context, customer, investments, fromDateMillis, toDateMillis, out)
        }
        return file
    }

    fun writeCustomerReportPdf(
        context: Context,
        customer: CustomerEntity,
        investments: List<InvestmentWithDetails>,
        fromDateMillis: Long?,
        toDateMillis: Long?,
        outputStream: OutputStream
    ) {
        val filtered = investments
            .filter { item ->
                val startOk = fromDateMillis == null || item.investment.startDate >= fromDateMillis
                val endOk = toDateMillis == null || item.investment.startDate <= toDateMillis
                startOk && endOk
            }
            .sortedBy { it.investment.startDate }

        val regular = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun nextPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN
        }

        val contentWidth = (PAGE_WIDTH - (MARGIN * 2)).toInt()
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D9488") }
        val lightBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Header Banner
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f), 12f, 12f, accentPaint)
        y += drawStaticText(
            canvas,
            "گزارش جامع حساب مشتری - ${customer.name}",
            MARGIN + 12f,
            y + 14f,
            contentWidth - 24,
            Color.WHITE,
            16f,
            bold
        )
        val rangeText = buildString {
            append("تاریخ تهیه گزارش: ${PersianDate.today().formatLong()}")
            if (fromDateMillis != null || toDateMillis != null) {
                val fromStr = fromDateMillis?.let { PersianDate.fromEpochMillis(it).formatNumeric() } ?: "..."
                val toStr = toDateMillis?.let { PersianDate.fromEpochMillis(it).formatNumeric() } ?: "..."
                append("  |  بازه: $fromStr تا $toStr")
            }
        }
        drawStaticText(
            canvas,
            rangeText,
            MARGIN + 12f,
            y + 20f,
            contentWidth - 24,
            Color.parseColor("#E6FFFA"),
            10f,
            regular
        )
        y = MARGIN + 86f

        // Customer Details & Summary
        val activeTotals = Currency.entries.mapNotNull { cur ->
            val sum = filtered
                .filter { it.investment.status == InvestmentStatus.ACTIVE && it.investment.currency == cur }
                .sumOf { it.investment.principalAmount }
            if (sum > 0.0) formatCurrencyFa(sum, cur) else null
        }
        val profitTotals = Currency.entries.mapNotNull { cur ->
            val sum = filtered
                .filter { it.investment.currency == cur }
                .flatMap { it.transactions }
                .sumOf { it.calculatedProfit }
            if (sum > 0.0) formatCurrencyFa(sum, cur) else null
        }

        val summaryLines = buildList {
            customer.phone?.takeIf { it.isNotBlank() }?.let { add("شماره تماس: $it") }
            customer.note?.takeIf { it.isNotBlank() }?.let { add("یادداشت: $it") }
            add("تعداد کل دوره‌ها در بازه: ${filtered.size}")
            add("موجودی فعال فعلی: ${if (activeTotals.isEmpty()) "۰" else activeTotals.joinToString(" | ")}")
            add("مجموع سودهای ثبت‌شده: ${if (profitTotals.isEmpty()) "۰" else profitTotals.joinToString(" | ")}")
        }.joinToString("\n")

        val summaryHeight = measureStaticTextHeight(summaryLines, contentWidth - 24, 11f, regular) + 24f
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + summaryHeight), 10f, 10f, lightBoxPaint)
        drawStaticText(
            canvas,
            summaryLines,
            MARGIN + 12f,
            y + 12f,
            contentWidth - 24,
            Color.parseColor("#0F172A"),
            11f,
            regular
        )
        y += summaryHeight + 18f

        // Section Title
        y += drawStaticText(
            canvas,
            "لیست دوره‌های سرمایه‌گذاری و تراکنش‌ها",
            MARGIN,
            y,
            contentWidth,
            Color.parseColor("#0F766E"),
            13f,
            bold
        ) + 10f

        if (filtered.isEmpty()) {
            drawStaticText(
                canvas,
                "هیچ دوره‌ای در این بازه زمانی یافت نشد.",
                MARGIN,
                y,
                contentWidth,
                Color.parseColor("#64748B"),
                11f,
                regular
            )
        } else {
            filtered.forEachIndexed { index, item ->
                val inv = item.investment
                val startStr = PersianDate.fromEpochMillis(inv.startDate).formatLong()
                val endStr = PersianDate.fromEpochMillis(inv.endDate).formatLong()
                val principalStr = formatCurrencyFa(inv.principalAmount, inv.currency)
                val profitStr = formatProfitLabelFa(inv.profitType, inv.profitValue, inv.currency)

                val txLines = if (item.transactions.isEmpty()) {
                    "تراکنش ثبت‌شده: ندارد (${inv.status.labelFa})"
                } else {
                    item.transactions.joinToString("\n") { tx ->
                        val txDate = PersianDate.fromEpochMillis(tx.transactionDate).formatNumeric()
                        val profitPaid = formatCurrencyFa(tx.calculatedProfit, inv.currency)
                        val newPrin = formatCurrencyFa(tx.newPrincipal, inv.currency)
                        "• تصمیم ($txDate): ${tx.type.labelFa} | سود: $profitPaid | موجودی بعدی: $newPrin"
                    }
                }

                val blockText = buildString {
                    appendLine("${index + 1}. دوره ${inv.durationType.labelFa} (${inv.status.labelFa})  |  مبلغ اصل: $principalStr")
                    appendLine("شروع: $startStr  |  سررسید: $endStr  |  سود: $profitStr")
                    append(txLines)
                }

                val blockHeight = measureStaticTextHeight(blockText, contentWidth - 20, 10.5f, regular) + 20f
                if (y + blockHeight > PAGE_HEIGHT - MARGIN) {
                    nextPage()
                }

                canvas.drawRoundRect(
                    RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + blockHeight),
                    8f,
                    8f,
                    lightBoxPaint
                )
                drawStaticText(
                    canvas,
                    blockText,
                    MARGIN + 10f,
                    y + 10f,
                    contentWidth - 20,
                    Color.parseColor("#1E293B"),
                    10.5f,
                    regular
                )
                y += blockHeight + 10f
                canvas.drawLine(MARGIN, y - 5f, PAGE_WIDTH - MARGIN, y - 5f, linePaint)
            }
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    fun createSharePdfIntent(context: Context, file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawStaticText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        sizePt: Float,
        typeface: Typeface
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizePt
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureStaticTextHeight(
        text: String,
        width: Int,
        sizePt: Float,
        typeface: Typeface
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = sizePt
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
    }
}
