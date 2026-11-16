package ir.sarmaye.manager.reports

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.sarmaye.manager.R
import ir.sarmaye.manager.data.local.entity.CustomerEntity
import ir.sarmaye.manager.data.local.entity.InvestmentEntity
import ir.sarmaye.manager.data.local.entity.TransactionEntity
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatProfitLabelFa
import java.io.File
import java.io.FileOutputStream

data class ImageReportData(
    val customer: CustomerEntity,
    val investment: InvestmentEntity,
    val transaction: TransactionEntity,
    val nextInvestment: InvestmentEntity?
)

object ImageReportGenerator {

    fun generateBitmap(
        context: Context,
        data: ImageReportData,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val regularTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val boldTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

        val bgColor = if (darkTheme) Color.parseColor("#0B1120") else Color.parseColor("#F1F5F9")
        val cardColor = if (darkTheme) Color.parseColor("#111827") else Color.WHITE
        val borderColor = if (darkTheme) Color.parseColor("#1F2937") else Color.parseColor("#E2E8F0")
        val accentColor = Color.parseColor("#0D9488")
        val accentSoftColor = if (darkTheme) Color.parseColor("#134E4A") else Color.parseColor("#CCFBF1")
        val textPrimary = if (darkTheme) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val textSecondary = if (darkTheme) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val boxBgColor = if (darkTheme) Color.parseColor("#1E293B") else Color.parseColor("#F8FAFC")

        // Background
        canvas.drawColor(bgColor)

        // Card container
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        val cardRect = RectF(56f, 64f, width - 56f, height - 64f)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        // Top accent header banner
        val bannerRect = RectF(56f, 64f, width - 56f, 290f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(bannerRect, 40f, 40f, bannerPaint)
        canvas.drawRect(56f, 230f, width - 56f, 290f, bannerPaint)

        val contentWidth = (width - 192) // padding 96 each side

        drawText(
            canvas = canvas,
            text = "گزارش حساب",
            x = 96f,
            y = 108f,
            width = contentWidth,
            color = Color.WHITE,
            sizePx = 54f,
            typeface = boldTypeface,
            alignment = Layout.Alignment.ALIGN_CENTER
        )

        drawText(
            canvas = canvas,
            text = data.customer.name,
            x = 96f,
            y = 190f,
            width = contentWidth,
            color = Color.parseColor("#E6FFFA"),
            sizePx = 40f,
            typeface = regularTypeface,
            alignment = Layout.Alignment.ALIGN_CENTER
        )

        var currentY = 340f

        val startDateText = PersianDate.fromEpochMillis(data.investment.startDate).formatLong()
        val endDateText = PersianDate.fromEpochMillis(data.investment.endDate).formatLong()
        val principalText = formatCurrencyFa(data.investment.principalAmount, data.investment.currency)
        val profitLabel = formatProfitLabelFa(
            data.investment.profitType,
            data.investment.profitValue,
            data.investment.currency
        )
        val profitAmountText = formatCurrencyFa(data.transaction.calculatedProfit, data.investment.currency)

        // Row 1: Opening balance
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY,
            width = width,
            boxBg = boxBgColor,
            label = "موجودی در تاریخ $startDateText:",
            value = principalText,
            labelColor = textSecondary,
            valueColor = textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 2: Period profit
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = boxBgColor,
            label = "سود دوره ${data.investment.durationType.labelFa} ($profitLabel):",
            value = profitAmountText,
            labelColor = textSecondary,
            valueColor = accentColor,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 3: Decision
        val decisionExtra = buildString {
            append(data.transaction.type.labelFa)
            if (data.transaction.withdrawAmount > 0.0 && data.transaction.type != TransactionType.FULL_WITHDRAW) {
                append(" (${formatCurrencyFa(data.transaction.withdrawAmount, data.investment.currency)})")
            }
            if (data.transaction.additionalDeposit > 0.0) {
                append(" (+${formatCurrencyFa(data.transaction.additionalDeposit, data.investment.currency)})")
            }
        }
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = boxBgColor,
            label = "تصمیم پایان دوره:",
            value = decisionExtra,
            labelColor = textSecondary,
            valueColor = textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 4: New balance (highlighted)
        val newBalanceText = formatCurrencyFa(data.transaction.newPrincipal, data.investment.currency)
        currentY = drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = accentSoftColor,
            label = "موجودی جدید در تاریخ $endDateText:",
            value = newBalanceText,
            labelColor = if (darkTheme) Color.parseColor("#A7F3D0") else Color.parseColor("#0F766E"),
            valueColor = if (darkTheme) Color.WHITE else Color.parseColor("#064E3B"),
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Row 5: Next due date
        val nextDueText = if (data.nextInvestment != null) {
            PersianDate.fromEpochMillis(data.nextInvestment.endDate).formatLong()
        } else {
            "حساب بسته شد"
        }
        drawSectionBox(
            canvas = canvas,
            y = currentY + 24f,
            width = width,
            boxBg = boxBgColor,
            label = "تاریخ سررسید بعدی:",
            value = nextDueText,
            labelColor = textSecondary,
            valueColor = textPrimary,
            regular = regularTypeface,
            bold = boldTypeface
        )

        // Footer
        val todayText = PersianDate.today().formatLong()
        drawText(
            canvas = canvas,
            text = "تاریخ صدور گزارش: $todayText",
            x = 96f,
            y = height - 155f,
            width = contentWidth,
            color = textSecondary,
            sizePx = 28f,
            typeface = regularTypeface,
            alignment = Layout.Alignment.ALIGN_CENTER
        )

        return bitmap
    }

    private fun drawSectionBox(
        canvas: Canvas,
        y: Float,
        width: Int,
        boxBg: Int,
        label: String,
        value: String,
        labelColor: Int,
        valueColor: Int,
        regular: Typeface,
        bold: Typeface
    ): Float {
        val boxHeight = 166f
        val rect = RectF(96f, y, width - 96f, y + boxHeight)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxBg }
        canvas.drawRoundRect(rect, 24f, 24f, paint)

        val contentWidth = width - 256
        drawText(
            canvas = canvas,
            text = label,
            x = 128f,
            y = y + 26f,
            width = contentWidth,
            color = labelColor,
            sizePx = 30f,
            typeface = regular,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        drawText(
            canvas = canvas,
            text = value,
            x = 128f,
            y = y + 86f,
            width = contentWidth,
            color = valueColor,
            sizePx = 40f,
            typeface = bold,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        return y + boxHeight
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        sizePx: Float,
        typeface: Typeface,
        alignment: Layout.Alignment
    ) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizePx
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, width)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/SarmayeManager"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }

    fun createShareIntent(context: Context, bitmap: Bitmap, fileName: String): Intent {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
