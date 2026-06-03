package com.xpnz.expensetracker.ocr

import com.xpnz.expensetracker.data.model.Expense
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.regex.Pattern

/**
 * Heuristic parser for receipt / invoice OCR text.
 * User can always correct fields in the edit form.
 */
object OcrParser {
    private val amountPattern = Pattern.compile(
        """(\d{1,3}(?:[.,\s]\d{3})*[.,]\d{2}|\d+[.,]\d{2})""",
    )
    private val datePatterns = listOf(
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
    )

    data class ParsedFields(
        val vendor: String = "",
        val docNumber: String = "",
        val date: LocalDate = LocalDate.now(),
        val zeroVat: Double = 0.0,
        val vat: Double = 0.0,
        val withVat: Double = 0.0,
        val tag: String = "",
    )

    fun parse(rawText: String): ParsedFields {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val vendor = lines.firstOrNull()?.take(120) ?: ""
        val docNumber = findDocNumber(rawText)
        val date = findDate(rawText) ?: LocalDate.now()
        val amounts = findAmounts(rawText)
        val (zero, vat, total) = inferAmounts(amounts, rawText)
        return ParsedFields(
            vendor = vendor,
            docNumber = docNumber,
            date = date,
            zeroVat = zero,
            vat = vat,
            withVat = total,
        )
    }

    fun toExpenseDraft(parsed: ParsedFields): Expense =
        Expense(
            date = parsed.date,
            docNumber = parsed.docNumber,
            vendor = parsed.vendor,
            tag = parsed.tag,
            zeroVat = parsed.zeroVat,
            vat = parsed.vat,
            withVat = parsed.withVat,
        )

    private fun findDocNumber(text: String): String {
        val patterns = listOf(
            Pattern.compile("""(?i)(?:invoice|doc|receipt|nr|no|#)[\s.:]*([A-Z0-9\-/]+)"""),
            Pattern.compile("""(?i)number[\s.:]*([A-Z0-9\-/]+)"""),
        )
        for (p in patterns) {
            val m = p.matcher(text)
            if (m.find()) return m.group(1)?.trim() ?: ""
        }
        return ""
    }

    private fun findDate(text: String): LocalDate? {
        val regex = Pattern.compile("""(\d{1,4}[./\-]\d{1,2}[./\-]\d{1,4})""")
        val m = regex.matcher(text)
        while (m.find()) {
            val candidate = m.group(1) ?: continue
            for (fmt in datePatterns) {
                runCatching {
                    return LocalDate.parse(candidate.replace('/', '.'), fmt)
                }
            }
        }
        return null
    }

    private fun findAmounts(text: String): List<Double> {
        val m = amountPattern.matcher(text)
        val results = mutableListOf<Double>()
        while (m.find()) {
            val raw = m.group(1)?.replace(" ", "")?.replace(",", ".") ?: continue
            val normalized = if (raw.count { it == '.' } > 1) {
                raw.replace(".", "").let { if (it.contains(',')) it.replace(',', '.') else it }
            } else {
                raw
            }
            normalized.toDoubleOrNull()?.let { results.add(it) }
        }
        return results.distinct()
    }

    private fun inferAmounts(amounts: List<Double>, text: String): Triple<Double, Double, Double> {
        if (amounts.isEmpty()) return Triple(0.0, 0.0, 0.0)
        val lower = text.lowercase(Locale.getDefault())
        val totalLine = amounts.lastOrNull() ?: 0.0
        val vatMatch = Pattern.compile("""(?i)vat[\s:]*(\d+[.,]?\d*)""").matcher(text)
        var vat = 0.0
        if (vatMatch.find()) {
            vat = vatMatch.group(1)?.replace(',', '.')?.toDoubleOrNull() ?: 0.0
        }
        val total = when {
            lower.contains("total") || lower.contains("amount due") -> totalLine
            else -> amounts.maxOrNull() ?: totalLine
        }
        val zero = if (vat > 0 && total > vat) total - vat else total
        if (vat == 0.0 && amounts.size >= 2) {
            val sorted = amounts.sorted()
            val maybeVat = sorted[sorted.size - 2]
            val maybeTotal = sorted.last()
            if (maybeVat < maybeTotal * 0.3) {
                return Triple(maybeTotal - maybeVat, maybeVat, maybeTotal)
            }
        }
        return Triple(zero, vat, total)
    }
}
