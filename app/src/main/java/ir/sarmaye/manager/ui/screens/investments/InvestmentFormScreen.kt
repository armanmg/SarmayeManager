package ir.sarmaye.manager.ui.screens.investments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sarmaye.manager.domain.model.Currency
import ir.sarmaye.manager.domain.model.DurationType
import ir.sarmaye.manager.domain.model.ProfitType
import ir.sarmaye.manager.domain.util.InvestmentCalculator
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.toEnglishDigits
import ir.sarmaye.manager.ui.components.PersianDatePickerDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentFormScreen(
    investmentId: Long,
    preselectedCustomerId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: InvestmentsViewModel = hiltViewModel()
) {
    val isEdit = investmentId > 0L
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()

    var selectedCustomerId by remember { mutableStateOf(if (preselectedCustomerId > 0L) preselectedCustomerId else 0L) }
    var startDate by remember { mutableStateOf(PersianDate.today()) }
    var durationType by remember { mutableStateOf(DurationType.THREE_MONTH) }
    var principalText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(Currency.USDT) }
    var profitType by remember { mutableStateOf(ProfitType.PERCENTAGE) }
    var profitValueText by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var showQuickCustomerDialog by remember { mutableStateOf(false) }
    var quickCustomerName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!isEdit) {
            currency = viewModel.getDefaultCurrency()
        }
    }

    LaunchedEffect(investmentId) {
        if (isEdit) {
            viewModel.getInvestmentDetails(investmentId)?.let { details ->
                val inv = details.investment
                selectedCustomerId = inv.customerId
                startDate = PersianDate.fromEpochMillis(inv.startDate)
                durationType = inv.durationType
                principalText = inv.principalAmount.let {
                    if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
                }
                currency = inv.currency
                profitType = inv.profitType
                profitValueText = inv.profitValue.let {
                    if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
                }
            }
        }
    }

    val principalDouble = principalText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: 0.0
    val profitDouble = profitValueText.toEnglishDigits().replace(",", "").toDoubleOrNull() ?: 0.0
    val previewEndDate = startDate.addMonths(durationType.months)
    val previewProfit = InvestmentCalculator.calculateProfit(principalDouble, profitType, profitDouble)

    if (showDatePicker) {
        PersianDatePickerDialog(
            initialDate = startDate,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                startDate = it
                showDatePicker = false
            }
        )
    }

    if (showQuickCustomerDialog) {
        AlertDialog(
            onDismissRequest = { showQuickCustomerDialog = false },
            title = { Text("مشتری جدید") },
            text = {
                OutlinedTextField(
                    value = quickCustomerName,
                    onValueChange = { quickCustomerName = it },
                    label = { Text("نام مشتری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (quickCustomerName.isNotBlank()) {
                        viewModel.quickCreateCustomer(quickCustomerName) { newId ->
                            selectedCustomerId = newId
                            quickCustomerName = ""
                            showQuickCustomerDialog = false
                        }
                    }
                }) {
                    Text("ثبت")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickCustomerDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "ویرایش دوره سرمایه‌گذاری" else "ثبت سرمایه جدید",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Customer selector
            val selectedCustomer = customers.find { it.id == selectedCustomerId }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = customerMenuExpanded,
                    onExpandedChange = { customerMenuExpanded = !customerMenuExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedCustomer?.name ?: "انتخاب مشتری...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("مشتری *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = customerMenuExpanded,
                        onDismissRequest = { customerMenuExpanded = false }
                    ) {
                        customers.forEach { customer ->
                            DropdownMenuItem(
                                text = { Text(customer.name) },
                                onClick = {
                                    selectedCustomerId = customer.id
                                    customerMenuExpanded = false
                                    errorMessage = null
                                }
                            )
                        }
                    }
                }

                IconButton(onClick = { showQuickCustomerDialog = true }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "افزودن مشتری جدید")
                }
            }

            // Start date picker button
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null)
                Text("  تاریخ شروع: ${startDate.formatLong()}")
            }

            // Duration radio buttons
            Text("دوره سود:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DurationType.entries.forEach { d ->
                    FilterChip(
                        selected = durationType == d,
                        onClick = { durationType = d },
                        label = { Text(d.labelFa) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Principal amount
            OutlinedTextField(
                value = principalText,
                onValueChange = {
                    principalText = it
                    errorMessage = null
                },
                label = { Text("مبلغ سرمایه *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            // Currency selector
            Text("واحد ارز:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Currency.entries.forEach { c ->
                    FilterChip(
                        selected = currency == c,
                        onClick = { currency = c },
                        label = { Text(c.labelFa) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Profit type
            Text("نوع سود:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfitType.entries.forEach { pt ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { profitType = pt }
                    ) {
                        RadioButton(selected = profitType == pt, onClick = { profitType = pt })
                        Text(pt.labelFa)
                    }
                }
            }

            // Profit value
            OutlinedTextField(
                value = profitValueText,
                onValueChange = {
                    profitValueText = it
                    errorMessage = null
                },
                label = {
                    Text(
                        if (profitType == ProfitType.PERCENTAGE) "درصد سود دوره (مثلاً 12)"
                        else "مبلغ سود ثابت (${currency.unitFa})"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            // Auto preview card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "پیش‌بینی خودکار دوره",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "تاریخ سررسید: ${previewEndDate.formatLong()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "سود پیش‌بینی‌شده: ${formatCurrencyFa(previewProfit, currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            errorMessage?.let { msg ->
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    when {
                        selectedCustomerId <= 0L -> errorMessage = "لطفاً مشتری را انتخاب کنید"
                        principalDouble <= 0.0 -> errorMessage = "مبلغ سرمایه باید بزرگ‌تر از صفر باشد"
                        profitDouble < 0.0 || profitValueText.isBlank() -> errorMessage = "لطفاً مقدار سود را وارد کنید"
                        else -> viewModel.saveInvestment(
                            investmentId = investmentId,
                            customerId = selectedCustomerId,
                            startDateMillis = startDate.toEpochMillis(),
                            durationType = durationType,
                            principalAmount = principalDouble,
                            currency = currency,
                            profitType = profitType,
                            profitValue = profitDouble,
                            onSaved = onSaved
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isEdit) "ذخیره تغییرات" else "ثبت سرمایه‌گذاری")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
