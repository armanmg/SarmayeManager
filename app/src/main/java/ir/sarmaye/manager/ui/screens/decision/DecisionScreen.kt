package ir.sarmaye.manager.ui.screens.decision

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.model.TransactionType
import ir.sarmaye.manager.domain.util.InvestmentCalculator
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.toEnglishDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecisionScreen(
    investmentId: Long,
    editTransactionId: Long,
    onBack: () -> Unit,
    onSubmitted: (Long) -> Unit,
    viewModel: DecisionViewModel = hiltViewModel()
) {
    var loadData by remember { mutableStateOf<DecisionLoadData?>(null) }
    var isLoaded by remember { mutableStateOf(false) }

    var profitText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransactionType.FULL_PROFIT_REINVEST) }
    var withdrawText by remember { mutableStateOf("") }
    var depositText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }

    var newDuration by remember { mutableStateOf(DurationType.THREE_MONTH) }
    var newProfitType by remember { mutableStateOf(ProfitType.PERCENTAGE) }
    var newProfitValueText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun cleanDoubleStr(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

    LaunchedEffect(investmentId, editTransactionId) {
        val loaded = viewModel.loadData(investmentId, editTransactionId)
        loadData = loaded
        if (loaded != null) {
            val inv = loaded.details.investment
            val tx = loaded.existingTransaction
            val defaultProfit = tx?.calculatedProfit ?: InvestmentCalculator.calculateProfit(
                inv.principalAmount,
                inv.profitType,
                inv.profitValue
            )
            profitText = cleanDoubleStr(defaultProfit)
            selectedType = tx?.type ?: TransactionType.FULL_PROFIT_REINVEST
            withdrawText = if (tx != null && tx.withdrawAmount > 0.0) cleanDoubleStr(tx.withdrawAmount) else ""
            depositText = if (tx != null && tx.additionalDeposit > 0.0) cleanDoubleStr(tx.additionalDeposit) else ""
            descriptionText = tx?.description.orEmpty()
            newDuration = loaded.nextDuration
            newProfitType = loaded.nextProfitType
            newProfitValueText = cleanDoubleStr(loaded.nextProfitValue)
        }
        isLoaded = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (editTransactionId > 0L) "ویرایش تصمیم پایان دوره" else "محاسبه و ثبت تصمیم",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { innerPadding ->
        val data = loadData
        if (!isLoaded) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        if (data == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("اطلاعات دوره یافت نشد")
            }
            return@Scaffold
        }

        val inv = data.details.investment
        val parsedProfit = profitText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: 0.0
        val parsedWithdraw = withdrawText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: 0.0
        val parsedDeposit = depositText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: 0.0
        val totalAvailable = inv.principalAmount + parsedProfit

        val result = InvestmentCalculator.calculateDecisionResult(
            principal = inv.principalAmount,
            calculatedProfit = parsedProfit,
            type = selectedType,
            withdrawAmount = parsedWithdraw,
            additionalDeposit = parsedDeposit
        )

        val effectiveEditTxId = if (editTransactionId > 0L) editTransactionId else (data.existingTransaction?.id ?: 0L)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Period Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = data.details.customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سرمایه اولیه: ${formatCurrencyFa(inv.principalAmount, inv.currency)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "دوره ${inv.durationType.labelFa} • سررسید: ${PersianDate.fromEpochMillis(inv.endDate).formatLong()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Editable calculated profit
            OutlinedTextField(
                value = profitText,
                onValueChange = {
                    profitText = it
                    errorMessage = null
                },
                label = { Text("سود محاسبه‌شده این دوره (${inv.currency.unitFa}) - قابل ویرایش") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            Text(
                text = "موجودی کل (اصل + سود): ${formatCurrencyFa(totalAvailable, inv.currency)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider()

            Text("انتخاب نوع تصمیم:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            TransactionType.entries.forEach { type ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedType = type
                            errorMessage = null
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            errorMessage = null
                        }
                    )
                    Text(type.labelFa, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (selectedType == TransactionType.PARTIAL_WITHDRAW) {
                OutlinedTextField(
                    value = withdrawText,
                    onValueChange = {
                        withdrawText = it
                        errorMessage = null
                    },
                    label = { Text("مبلغ برداشت (${inv.currency.unitFa})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            if (selectedType == TransactionType.PARTIAL_PROFIT_REINVEST) {
                OutlinedTextField(
                    value = withdrawText,
                    onValueChange = {
                        withdrawText = it
                        errorMessage = null
                    },
                    label = { Text("مبلغ برداشت از سود (${inv.currency.unitFa})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            if (selectedType == TransactionType.ADDITIONAL_DEPOSIT) {
                OutlinedTextField(
                    value = depositText,
                    onValueChange = {
                        depositText = it
                        errorMessage = null
                    },
                    label = { Text("مبلغ واریز اضافه (${inv.currency.unitFa})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = descriptionText,
                onValueChange = { descriptionText = it },
                label = { Text("توضیحات (اختیاری)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Preview New Principal
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (result.shouldCloseAccount) "وضعیت نهایی: بسته شدن حساب" else "موجودی جدید برای دوره بعد:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (result.shouldCloseAccount) {
                            "تسویه کامل به مبلغ ${formatCurrencyFa(result.effectiveWithdrawAmount, inv.currency)}"
                        } else {
                            formatCurrencyFa(result.newPrincipal, inv.currency)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Next period settings if renewed
            if (!result.shouldCloseAccount) {
                HorizontalDivider()
                Text("تنظیمات دوره جدید:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DurationType.entries.forEach { d ->
                        FilterChip(
                            selected = newDuration == d,
                            onClick = { newDuration = d },
                            label = { Text(d.labelFa) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfitType.entries.forEach { pt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { newProfitType = pt }
                        ) {
                            RadioButton(selected = newProfitType == pt, onClick = { newProfitType = pt })
                            Text(pt.labelFa)
                        }
                    }
                }
                OutlinedTextField(
                    value = newProfitValueText,
                    onValueChange = { newProfitValueText = it },
                    label = {
                        Text(
                            if (newProfitType == ProfitType.PERCENTAGE) "درصد سود دوره جدید"
                            else "مبلغ سود ثابت دوره جدید (${inv.currency.unitFa})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            errorMessage?.let { msg ->
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val nextProfitVal = newProfitValueText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: inv.profitValue
                    when {
                        selectedType == TransactionType.PARTIAL_WITHDRAW && (parsedWithdraw <= 0.0 || parsedWithdraw > totalAvailable) ->
                            errorMessage = "مبلغ برداشت باید بین ۱ تا کل موجودی (${formatCurrencyFa(totalAvailable, inv.currency)}) باشد"
                        selectedType == TransactionType.PARTIAL_PROFIT_REINVEST && (parsedWithdraw <= 0.0 || parsedWithdraw > parsedProfit) ->
                            errorMessage = "مبلغ برداشت از سود نمی‌تواند بیشتر از سود دوره باشد"
                        selectedType == TransactionType.ADDITIONAL_DEPOSIT && parsedDeposit <= 0.0 ->
                            errorMessage = "لطفاً مبلغ واریز اضافه را وارد کنید"
                        else -> viewModel.submitDecision(
                            investmentId = investmentId,
                            editTransactionId = effectiveEditTxId,
                            decisionType = selectedType,
                            calculatedProfit = parsedProfit,
                            withdrawAmount = parsedWithdraw,
                            additionalDeposit = parsedDeposit,
                            description = descriptionText,
                            newDurationType = newDuration,
                            newProfitType = newProfitType,
                            newProfitValue = nextProfitVal,
                            onCompleted = onSubmitted
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("ثبت و تولید گزارش تصویری")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
