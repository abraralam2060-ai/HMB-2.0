package com.example

import com.example.util.BikramSambat
import com.example.util.BsDate
import com.example.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
  @Test
  fun bikramSambatMatchesUserManualDates() {
    val adDec3 = Calendar.getInstance().apply {
      clear()
      set(2026, Calendar.DECEMBER, 3)
    }
    val bs = BikramSambat.adToBs(adDec3.timeInMillis)
    assertEquals(BsDate(2083, 8, 17), bs)
    assertEquals("2083-08-17", bs.toIsoBs())
    assertEquals("17 Mangsir 2083", bs.toDisplayBs())
    assertEquals("2083-084", bs.fiscalYearCode())
    assertEquals("2026-12-03", BikramSambat.bsToAdIso("2083-08-17"))
  }

  @Test
  fun nepaliCurrencyAndWordsFormatting() {
    assertEquals("Rs 2,52,597.60", CurrencyUtils.formatNpr(252597.60))
    assertEquals("Rs 14,690.00", CurrencyUtils.formatNpr(14690.0))
    assertEquals(
      "One Thousand One Hundred Thirty Rupees Only",
      CurrencyUtils.amountInWords(1130.0)
    )
    assertEquals(
      "Fourteen Thousand Six Hundred Ninety Rupees Only",
      CurrencyUtils.amountInWords(14690.0)
    )
  }

  @Test
  fun fixedAssetSchedule2DiminishingBalanceAndRounding() {
    val cost = 40000.0
    val rate = 25.0
    val yr1Dep = CurrencyUtils.round2(cost * (rate / 100.0))
    val yr1Wdv = CurrencyUtils.round2(cost - yr1Dep)
    val yr2Dep = CurrencyUtils.round2(yr1Wdv * (rate / 100.0))
    val yr2Wdv = CurrencyUtils.round2(yr1Wdv - yr2Dep)
    assertEquals(10000.0, yr1Dep, 0.001)
    assertEquals(30000.0, yr1Wdv, 0.001)
    assertEquals(7500.0, yr2Dep, 0.001)
    assertEquals(22500.0, yr2Wdv, 0.001)
  }
}
