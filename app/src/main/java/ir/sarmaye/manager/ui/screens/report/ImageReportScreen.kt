package ir.sarmaye.manager.ui.screens.report

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.sarmaye.manager.reports.ImageReportData
import ir.sarmaye.manager.reports.ImageReportGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageReportScreen(
    transactionId: Long,
    onBack: () -> Unit,
    viewModel: ImageReportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var reportData by remember { mutableStateOf<ImageReportData?>(null) }
    var isDarkCard by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(transactionId) {
        reportData = viewModel.loadReportData(transactionId)
    }

    LaunchedEffect(reportData, isDarkCard) {
        reportData?.let { data ->
            bitmap = ImageReportGenerator.generateBitmap(context, data, darkTheme = isDarkCard)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("گزارش تصویری حساب", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { innerPadding ->
        val bmp = bitmap
        val data = reportData
        if (bmp == null || data == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !isDarkCard,
                    onClick = { isDarkCard = false },
                    label = { Text("تم روشن") }
                )
                FilterChip(
                    selected = isDarkCard,
                    onClick = { isDarkCard = true },
                    label = { Text("تم تیره") }
                )
            }

            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "پیش‌نمایش گزارش تصویری",
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.FillWidth
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val fileName = "Sarmaye_${data.customer.name}_${data.transaction.id}"
                        val uri = ImageReportGenerator.saveToGallery(context, bmp, fileName)
                        Toast.makeText(
                            context,
                            if (uri != null) "در گالری ذخیره شد (Pictures/SarmayeManager)" else "خطا در ذخیره تصویر",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Text(" ذخیره در گالری")
                }

                Button(
                    onClick = {
                        val fileName = "Sarmaye_${data.customer.name}_${data.transaction.id}"
                        val shareIntent = ImageReportGenerator.createShareIntent(context, bmp, fileName)
                        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری گزارش"))
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text(" اشتراک‌گذاری")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
