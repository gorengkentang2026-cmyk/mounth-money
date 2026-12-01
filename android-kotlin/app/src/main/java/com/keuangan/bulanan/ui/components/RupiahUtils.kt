package com.keuangan.bulanan.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.roundToLong

private val idSymbols = DecimalFormatSymbols().apply {
    groupingSeparator = '.'
    decimalSeparator = ','
}
private val idFormatter = DecimalFormat("#,###", idSymbols)

fun formatRupiahDots(amount: Double): String {
    val rounded = amount.roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val absVal = kotlin.math.abs(rounded)
    return "${sign}Rp ${idFormatter.format(absVal)}"
}

/**
 * Formats raw digit string (e.g. "1500000") visually as "1.500.000" while keeping
 * the underlying state purely numeric for reliable editing and parsing.
 */
class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val formatted = buildString {
            var count = 0
            for (i in raw.length - 1 downTo 0) {
                append(raw[i])
                count++
                if (count % 3 == 0 && i != 0) {
                    append('.')
                }
            }
        }.reversed()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                if (clamped == 0) return 0
                val digitsFromRight = raw.length - clamped
                val totalDots = (raw.length - 1) / 3
                val dotsRight = if (digitsFromRight == 0) 0 else (digitsFromRight - 1) / 3
                val dotsLeft = totalDots - dotsRight
                return (clamped + dotsLeft).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                var digits = 0
                for (i in 0 until clamped) {
                    if (formatted[i] != '.') digits++
                }
                return digits.coerceIn(0, raw.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
