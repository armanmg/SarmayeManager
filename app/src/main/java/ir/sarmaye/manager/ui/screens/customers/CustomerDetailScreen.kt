package ir.sarmaye.manager.ui.screens.customers

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sarmaye.manager.domain.model.InvestmentStatus
import ir.sarmaye.manager.domain.util.PersianDate
import ir.sarmaye.manager.domain.util.formatCurrencyFa
import ir.sarmaye.manager.domain.util.formatProfitLabelFa
import ir.sarmaye.manager.reports.PdfReportGenerator
import ir.sarmaye.manager.ui.components.ConfirmDeleteDialog
import ir.sarmaye.manager.ui.components.PersianDatePickerDialog
import ir.sarmaye.manager.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Long,
    onBack: () -> Unit,
    onEditCustomer: (Long) -> Unit,
    onAddInvestment: (Long) -> Unit,
    onEditInvestment: (Long) -> Unit,
    onOpenDecision: (Long) -> Unit,
    onEditDecision: (Long, Long) -> Unit,
    onOpenImageReport: (Long) -> Unit,
    viewModel: CustomersViewModel = hiltViewModel()
) {
    val customerWithInv by viewModel.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
    val investments by viewModel.observeCustomerInvestments(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPdfDialog by remember { mutableStateOf(false) }
    var pdfFromDate by remember { mutableStateOf<PersianDate?>(null) }
    var pdfToDate by remember { mutableStateOf<PersianDate?>(null) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val customer = customerWithInv?.customer ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PdfReportGenerator.writeCustomerReportPdf(
                        context = context,
                        customer = customer,
                        investments = investments,
                        fromDateMillis = pdfFromDate?.toEpochMillis(),
                        toDateMillis = pdfToDate?.toEpochMillis(),
                        outputStream = out
                    )
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "فایل PDF با موفقیت ذخیره شد", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val customer = customerWithInv?.customer

    if (showDeleteConfirm && customer != null) {
        ConfirmDeleteDialog(
            title = "حذف مشتری",
            message = "آیا از حذف «${customer.name}» و تمامی دوره‌های سرمایه‌گذاری او مطمئن هستید؟",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteCustomer(customer, onBack)
            }
        )
    }

    if (pickingFrom) {
        PersianDatePickerDialog(
            initialDate = pdfFromDate ?: PersianDate.today(),
            onDismiss = { pickingFrom = false },
            onConfirm = {
                pdfFromDate = it
                pickingFrom = false
            }
        )
    }

    if (pickingTo) {
        PersianDatePickerDialog(
            initialDate = pdfToDate ?: PersianDate.today(),
            onDismiss = { pickingTo = false },
            onConfirm = {
                pdfToDate = it
                pickingTo = false
            }
        )
    }

    if (showPdfDialog && customer != null) {
        AlertDialog(
            onDismissRequest = { showPdfDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("گزارش کامل مشتری (PDF)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "در صورت نیاز بازه زمانی را انتخاب کنید (یا خالی بگذارید تا کل دوره‌ها چاپ شوند):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { pickingFrom = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("از تاریخ: ${pdfFromDate?.formatLong() ?: "ابتدای سوابق"}")
                    }
                    OutlinedButton(
                        onClick = { pickingTo = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تا تاریخ: ${pdfToDate?.formatLong() ?: "امروز"}")
                    }
                    if (pdfFromDate != null || pdfToDate != null) {
                        TextButton(onClick = {
                            pdfFromDate = null
                            pdfToDate = null
                        }) {
                            Text("پاک کردن فیلتر تاریخ")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showPdfDialog = false
                    scope.launch(Dispatchers.IO) {
                        val file = PdfReportGenerator.generateCustomerReportFile(
                            context = context,
                            customer = customer,
                            investments = investments,
                            fromDateMillis = pdfFromDate?.toEpochMillis(),
                            toDateMillis = pdfToDate?.toEpochMillis()
                        )
                        val shareIntent = PdfReportGenerator.createSharePdfIntent(context, file)
                        withContext(Dispatchers.Main) {
                            context.startActivity(
                                android.content.Intent.createChooser(shareIntent, "اشتراک‌گذاری گزارش PDF")
                            )
                        }
                    }
                }) {
                    Text("اشتراک‌گذاری")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPdfDialog = false
                    savePdfLauncher.launch("Report_${customer.name}.pdf")
                }) {
                    Text("ذخیره فایل PDF")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(customer?.name ?: "جزئیات مشتری", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    if (customer != null) {
                        IconButton(onClick = { onEditCustomer(customer.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (customer == null) return@Scaffold

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(customer.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        customer.phone?.let {
                            Text("تلفن: $it", style = MaterialTheme.typography.bodyMedium)
                        }
                        customer.note?.let {
                            Text(
                                "یادداشت: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onAddInvestment(customer.id) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text(" سرمایه جدید")
                            }
                            OutlinedButton(
                                onClick = { showPdfDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Text(" خروجی PDF")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "دوره‌های سرمایه‌گذاری",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(investments, key = { it.investment.id }) { item ->
                val inv = item.investment
                val startStr = PersianDate.fromEpochMillis(inv.startDate).formatLong()
                val endStr = PersianDate.fromEpochMillis(inv.endDate).formatLong()
                val tx = item.transactions.firstOrNull()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatCurrencyFa(inv.principalAmount, inv.currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(inv.status)
                        }

                        Text(
                            text = "دوره ${inv.durationType.labelFa}  |  سود: ${formatProfitLabelFa(inv.profitType, inv.profitValue, inv.currency)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "شروع: $startStr  •  سررسید: $endStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (tx != null) {
                            Text(
                                text = "تصمیم ثبت‌شده: ${tx.type.labelFa} (سود: ${formatCurrencyFa(tx.calculatedProfit, inv.currency)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (inv.status == InvestmentStatus.ACTIVE) {
                                Button(
                                    onClick = { onOpenDecision(inv.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("ثبت تصمیم")
                                }
                                OutlinedButton(
                                    onClick = { onEditInvestment(inv.id) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("ویرایش")
                                }
                            } else if (tx != null) {
                                OutlinedButton(
                                    onClick = { onOpenImageReport(tx.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("گزارش تصویری")
                                }
                                OutlinedButton(
                                    onClick = { onEditDecision(inv.id, tx.id) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("ویرایش تصمیم")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
