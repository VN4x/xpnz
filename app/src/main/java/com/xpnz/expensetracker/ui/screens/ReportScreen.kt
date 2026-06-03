package com.xpnz.expensetracker.ui.screens

import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.xpnz.expensetracker.data.model.ReportPeriod
import com.xpnz.expensetracker.data.model.ReportSummary
import com.xpnz.expensetracker.ocr.ReportExporter
import com.xpnz.expensetracker.ui.viewmodel.ReportViewModel
import java.io.File
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: ReportViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val report = viewModel.report.value
    val currency = NumberFormat.getCurrencyInstance()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = viewModel.selectedPeriod.value == period,
                        onClick = {
                            viewModel.selectedPeriod.value = period
                            viewModel.loadReport()
                        },
                        label = { Text(period.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            if (viewModel.selectedPeriod.value == ReportPeriod.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.customFrom.value.toString(),
                        onValueChange = { v ->
                            runCatching { java.time.LocalDate.parse(v) }.onSuccess {
                                viewModel.customFrom.value = it
                                viewModel.loadReport()
                            }
                        },
                        label = { Text("From") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = viewModel.customTo.value.toString(),
                        onValueChange = { v ->
                            runCatching { java.time.LocalDate.parse(v) }.onSuccess {
                                viewModel.customTo.value = it
                                viewModel.loadReport()
                            }
                        },
                        label = { Text("To") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (viewModel.isLoading.value) {
                CircularProgressIndicator()
            } else if (report != null) {
                ReportContent(report, currency)
                ReportActions(
                    report = report,
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, ReportExporter.toPlainText(report))
                            putExtra(Intent.EXTRA_SUBJECT, report.periodLabel)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share report"))
                    },
                    onExport = {
                        val file = File(context.cacheDir, "expense_report.txt")
                        file.writeText(ReportExporter.toPlainText(report))
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export report"))
                    },
                    onPrint = {
                        val webView = WebView(context)
                        webView.webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                val printManager = context.getSystemService(PrintManager::class.java)
                                printManager?.print(
                                    "Expense Report",
                                    webView.createPrintDocumentAdapter("Expense Report"),
                                    PrintAttributes.Builder().build(),
                                )
                            }
                        }
                        webView.loadDataWithBaseURL(null, ReportExporter.toHtml(report), "text/html", "UTF-8", null)
                    },
                )
            }
        }
    }
}

@Composable
private fun ReportContent(report: ReportSummary, currency: NumberFormat) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(report.periodLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                currency.format(report.totalZeroVat),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text("Total ex VAT", style = MaterialTheme.typography.labelMedium)
            Text(
                currency.format(report.totalWithVat),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text("Total inc VAT · VAT ${currency.format(report.totalVat)}", style = MaterialTheme.typography.bodyMedium)
        }
    }
    Text("By vendor", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    report.vendorTotals.forEach { v ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(v.vendor, fontWeight = FontWeight.Medium)
            Column(horizontalAlignment = Alignment.End) {
                Text(currency.format(v.withVat), fontWeight = FontWeight.SemiBold)
                Text("ex VAT ${currency.format(v.zeroVat)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ReportActions(
    report: ReportSummary,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onPrint: () -> Unit,
) {
    val currency = NumberFormat.getCurrencyInstance()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Period: ${report.dateFrom} – ${report.dateTo}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Totals: ${currency.format(report.totalZeroVat)} ex VAT · ${currency.format(report.totalWithVat)} inc VAT",
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share")
                }
                IconButton(onClick = onExport) {
                    Icon(Icons.Default.SaveAlt, contentDescription = "Export")
                }
                IconButton(onClick = onPrint) {
                    Icon(Icons.Default.Print, contentDescription = "Print")
                }
            }
        }
    }
}
