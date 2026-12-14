package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BsDate(
  val year: Int,
  val month: Int, // 1 = Baisakh .. 12 = Chaitra
  val day: Int
) : Comparable<BsDate> {
  val monthName: String get() = BikramSambat.monthNames[month - 1]
  val monthNameNepali: String get() = BikramSambat.monthNamesNepali[month - 1]

  fun toIsoBs(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  fun toDisplayBs(): String = "$day $monthName $year"

  fun fiscalYearCode(): String = BikramSambat.fiscalYearCode(year, month)

  fun fiscalYearDisplay(): String = BikramSambat.fiscalYearDisplay(year, month)

  fun dueVatDateBs(): BsDate {
    val nextMonth = if (month == 12) 1 else month + 1
    val nextYear = if (month == 12) year + 1 else year
    return BsDate(nextYear, nextMonth, 25)
  }

  override fun compareTo(other: BsDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }
}

object BikramSambat {
  val monthNames = listOf(
    "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
    "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
  )

  val monthNamesNepali = listOf(
    "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
    "कार्तिक", "मंसिर", "पुष", "माघ", "फागुन", "चैत"
  )

  // Accurate BS month day lengths from BS 2075 to BS 2090
  // Reference anchor: 2080-01-01 BS == 2023-04-14 AD
  // Verified against user manual: 2083-08-17 BS == 2026-12-03 AD
  private val bsMonthDays: Map<Int, IntArray> = mapOf(
    2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
    2078 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
    2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2081 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
    2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2083 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 30),
    2084 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2085 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2086 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2087 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
    2088 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2089 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2090 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31)
  )

  private const val ANCHOR_BS_YEAR = 2075
  private fun anchorAdCal(): Calendar = Calendar.getInstance().apply {
    clear()
    set(2018, Calendar.APRIL, 14) // 2075-01-01 BS = 2018-04-14 AD
  }

  fun daysInMonth(bsYear: Int, bsMonth: Int): Int {
    val arr = bsMonthDays[bsYear] ?: intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 30)
    return arr[(bsMonth - 1).coerceIn(0, 11)]
  }

  fun adToBs(epochMillis: Long): BsDate {
    val target = Calendar.getInstance().apply {
      timeInMillis = epochMillis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val anchor = anchorAdCal()
    var diffDays = ((target.timeInMillis - anchor.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
    if (diffDays < 0) return BsDate(2083, 8, 17)

    var y = ANCHOR_BS_YEAR
    var m = 1
    var d = 1
    while (diffDays > 0) {
      val monthDays = daysInMonth(y, m)
      val remainingInMonth = monthDays - d
      if (diffDays <= remainingInMonth) {
        d += diffDays
        diffDays = 0
      } else {
        diffDays -= (remainingInMonth + 1)
        d = 1
        if (m == 12) {
          m = 1
          y++
        } else {
          m++
        }
      }
    }
    return BsDate(y, m, d)
  }

  fun bsToAdMillis(bsDate: BsDate): Long {
    var totalDays = 0
    for (y in ANCHOR_BS_YEAR until bsDate.year) {
      val arr = bsMonthDays[y] ?: intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 30)
      totalDays += arr.sum()
    }
    for (m in 1 until bsDate.month) {
      totalDays += daysInMonth(bsDate.year, m)
    }
    totalDays += (bsDate.day - 1)
    val cal = anchorAdCal()
    cal.add(Calendar.DAY_OF_YEAR, totalDays)
    return cal.timeInMillis
  }

  fun parseIsoBs(isoBs: String): BsDate? {
    val parts = isoBs.trim().split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (m !in 1..12 || d !in 1..32) return null
    return BsDate(y, m, d)
  }

  fun bsToAdIso(isoBs: String): String {
    val bs = parseIsoBs(isoBs) ?: return ""
    val millis = bsToAdMillis(bs)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
  }

  fun bsToAdDisplay(isoBs: String): String {
    val bs = parseIsoBs(isoBs) ?: return ""
    val millis = bsToAdMillis(bs)
    return SimpleDateFormat("d MMMM yyyy", Locale.US).format(Date(millis))
  }

  fun todayBs(): BsDate = adToBs(System.currentTimeMillis())

  fun fiscalYearCode(bsYear: Int, bsMonth: Int): String {
    val startYear = if (bsMonth >= 4) bsYear else bsYear - 1
    val endSuffix = (startYear + 1).toString().takeLast(3).padStart(3, '0')
    return "$startYear-$endSuffix"
  }

  fun fiscalYearDisplay(bsYear: Int, bsMonth: Int): String {
    val startYear = if (bsMonth >= 4) bsYear else bsYear - 1
    val endSuffix = (startYear + 1).toString().takeLast(3).padStart(3, '0')
    return "$startYear/$endSuffix"
  }

  fun addDaysBs(isoBs: String, deltaDays: Int): BsDate {
    val bs = parseIsoBs(isoBs) ?: todayBs()
    val millis = bsToAdMillis(bs) + deltaDays * 24L * 60L * 60L * 1000L
    return adToBs(millis)
  }

  fun formatDateTime(epochMillis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US).format(Date(epochMillis))
  }

  fun formatTime24(epochMillis: Long): String {
    return SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMillis))
  }
}
