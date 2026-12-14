package com.example.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyUtils {

  /**
   * Formats amount using Nepali / South Asian comma grouping: e.g. 2,52,597.60
   */
  fun formatNpr(amount: Double, showSymbol: Boolean = true): String {
    val isNegative = amount < -0.004
    val absVal = abs(amount)
    val roundedCents = (absVal * 100.0).roundToLong()
    val whole = roundedCents / 100
    val frac = (roundedCents % 100).toInt()
    val wholeStr = whole.toString()

    val formattedWhole = if (wholeStr.length <= 3) {
      wholeStr
    } else {
      val lastThree = wholeStr.takeLast(3)
      val prefix = wholeStr.dropLast(3)
      val groupedPrefix = prefix.reversed().chunked(2).joinToString(",").reversed()
      "$groupedPrefix,$lastThree"
    }

    val fracStr = String.format(Locale.US, "%02d", frac)
    val sign = if (isNegative) "-" else ""
    val prefixSymbol = if (showSymbol) "Rs " else ""
    return "$sign$prefixSymbol$formattedWhole.$fracStr"
  }

  fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

  private val units = arrayOf(
    "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
    "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
    "Seventeen", "Eighteen", "Nineteen"
  )

  private val tens = arrayOf(
    "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
  )

  private fun convertTwoDigits(n: Int): String {
    return when {
      n == 0 -> ""
      n < 20 -> units[n]
      else -> {
        val t = tens[n / 10]
        val u = units[n % 10]
        if (u.isEmpty()) t else "$t $u"
      }
    }
  }

  private fun convertUpTo999(n: Int): String {
    if (n == 0) return ""
    val h = n / 100
    val rem = n % 100
    val hStr = if (h > 0) "${units[h]} Hundred" else ""
    val remStr = convertTwoDigits(rem)
    return listOf(hStr, remStr).filter { it.isNotEmpty() }.joinToString(" ")
  }

  private fun numberToNepaliWords(n: Long): String {
    if (n == 0L) return "Zero"
    val crore = (n / 10_000_000L).toInt()
    val lakh = ((n % 10_000_000L) / 100_000L).toInt()
    val thousand = ((n % 100_000L) / 1_000L).toInt()
    val rest = (n % 1_000L).toInt()

    val parts = mutableListOf<String>()
    if (crore > 0) parts += "${convertUpTo999(crore)} Crore"
    if (lakh > 0) parts += "${convertTwoDigits(lakh)} Lakh"
    if (thousand > 0) parts += "${convertTwoDigits(thousand)} Thousand"
    if (rest > 0) parts += convertUpTo999(rest)
    return parts.joinToString(" ")
  }

  fun amountInWords(amount: Double): String {
    val absVal = abs(amount)
    val totalPaisa = (absVal * 100.0).roundToLong()
    val rupees = totalPaisa / 100L
    val paisa = (totalPaisa % 100L).toInt()

    val rupeePart = "${numberToNepaliWords(rupees)} Rupees"
    return if (paisa > 0) {
      "$rupeePart and ${convertTwoDigits(paisa)} Paisa Only"
    } else {
      "$rupeePart Only"
    }
  }
}
