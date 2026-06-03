package com.xpnz.expensetracker.ocr

import com.xpnz.expensetracker.data.model.ReportSummary
import java.text.NumberFormat
import java.util.Locale

object ReportExporter {
    private val currency = NumberFormat.getCurrencyInstance(Locale.getDefault())

    fun toPlainText(report: ReportSummary): String = buildString {
        appendLine(report.periodLabel)
        appendLine("=".repeat(40))
        appendLine()
        appendLine("TOTAL (ex VAT): ${format(report.totalZeroVat)}")
        appendLine("TOTAL (inc VAT): ${format(report.totalWithVat)}")
        appendLine("VAT: ${format(report.totalVat)}")
        appendLine("Entries: ${report.entryCount}")
        appendLine()
        appendLine("By vendor")
        appendLine("-".repeat(40))
        report.vendorTotals.forEach { v ->
            appendLine("${v.vendor}")
            appendLine("  ex VAT: ${format(v.zeroVat)}  |  inc VAT: ${format(v.withVat)}")
        }
        appendLine()
        appendLine("-".repeat(40))
        appendLine("Period: ${report.dateFrom} – ${report.dateTo}")
        appendLine("TOTAL ex VAT: ${format(report.totalZeroVat)}")
        appendLine("TOTAL inc VAT: ${format(report.totalWithVat)}")
    }

    fun toHtml(report: ReportSummary): String = """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8"><title>Expense Report</title>
        <style>
          body{font-family:sans-serif;padding:16px;max-width:600px;margin:auto}
          .hero{background:#1B5E20;color:#fff;padding:20px;border-radius:12px;margin-bottom:20px}
          .hero h1{margin:0 0 8px;font-size:1.1em}
          .hero .big{font-size:1.8em;font-weight:bold}
          .vendor{border-bottom:1px solid #ddd;padding:12px 0}
          footer{margin-top:24px;padding-top:16px;border-top:2px solid #1B5E20;color:#333}
        </style></head><body>
        <div class="hero">
          <h1>${escape(report.periodLabel)}</h1>
          <div class="big">${format(report.totalZeroVat)} <small>ex VAT</small></div>
          <div class="big">${format(report.totalWithVat)} <small>inc VAT</small></div>
          <div>VAT: ${format(report.totalVat)} · ${report.entryCount} entries</div>
        </div>
        <h2>By vendor</h2>
        ${report.vendorTotals.joinToString("") { v ->
            """<div class="vendor"><strong>${escape(v.vendor)}</strong><br>
            ex VAT: ${format(v.zeroVat)} · inc VAT: ${format(v.withVat)}</div>"""
        }}
        <footer>
          <p><strong>Period:</strong> ${report.dateFrom} – ${report.dateTo}</p>
          <p><strong>Totals:</strong> ${format(report.totalZeroVat)} ex VAT · ${format(report.totalWithVat)} inc VAT</p>
        </footer>
        </body></html>
    """.trimIndent()

    private fun format(value: Double) = currency.format(value)

    private fun escape(s: String) = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
