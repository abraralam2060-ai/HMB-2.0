package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.OrgBundle
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import com.example.util.PrintAndExportUtils

enum class ReportType(val title: String, val group: String) {
  SALES_BOOK("Sales book (बिक्री खाता)", "IRD / VAT"),
  PURCHASE_BOOK("Purchase book (खरिद खाता)", "IRD / VAT"),
  VAT_SUMMARY("VAT summary", "IRD / VAT"),
  VAT_WORKSHEET("VAT return worksheet", "IRD / VAT"),
  MATERIALIZED_VIEW("Materialized view", "IRD / VAT"),
  ANNEX_13("Annex 13 (अनुसूची १३)", "INCOME TAX"),
  TDS_REGISTER("TDS register", "INCOME TAX"),
  TDS_FROM_CUSTOMERS("TDS from customers", "INCOME TAX"),
  PROFIT_AND_LOSS("Profit & loss", "ACCOUNTS"),
  BALANCE_SHEET("Balance sheet", "ACCOUNTS"),
  TRIAL_BALANCE("Trial balance", "ACCOUNTS"),
  GENERAL_LEDGER("General ledger", "ACCOUNTS"),
  RECEIVABLES_PAYABLES("Receivables & payables", "BUSINESS"),
  SALES_BY_ITEM("Sales by item", "BUSINESS"),
  ACTIVITY_LOG("Activity log", "BUSINESS")
}

private data class ReportTable(
  val title: String,
  val subtitle: String,
  val headers: List<String>,
  val rows: List<List<String>>,
  val footerNote: String = ""
)

@Composable
fun ReportsScreen(
  bundle: OrgBundle,
  onShowMessage: (String) -> Unit
) {
  val context = LocalContext.current
  val todayBs = remember { BikramSambat.todayBs() }
  var selectedReport by remember { mutableStateOf(ReportType.SALES_BOOK) }
  var period by remember { mutableStateOf("THIS_MONTH") } // THIS_MONTH, LAST_MONTH, THIS_FY, ALL
  var selectedAccountCode by remember { mutableStateOf("1010") }
  var logActionFilter by remember { mutableStateOf("ALL") }

  val currentMonthPrefix = remember { todayBs.toIsoBs().take(7) }
  val prevMonthPrefix = remember(todayBs) {
    val pm = if (todayBs.month == 1) 12 else todayBs.month - 1
    val py = if (todayBs.month == 1) todayBs.year - 1 else todayBs.year
    "${py}-${pm.toString().padStart(2, '0')}"
  }
  val currentFy = remember { todayBs.fiscalYearCode() }

  fun inPeriod(dateBs: String): Boolean = when (period) {
    "THIS_MONTH" -> dateBs.startsWith(currentMonthPrefix)
    "LAST_MONTH" -> dateBs.startsWith(prevMonthPrefix)
    "THIS_FY" -> {
      val parsed = BikramSambat.parseIsoBs(dateBs)
      parsed?.fiscalYearCode() == currentFy
    }
    else -> true
  }

  val table = remember(bundle, selectedReport, period, selectedAccountCode, logActionFilter) {
    buildReportTable(
      bundle = bundle,
      report = selectedReport,
      periodLabel = when (period) {
        "THIS_MONTH" -> "This month (${todayBs.monthName} ${todayBs.year})"
        "LAST_MONTH" -> "Last month"
        "THIS_FY" -> "Fiscal Year ${todayBs.fiscalYearDisplay()}"
        else -> "All time"
      },
      inPeriod = ::inPeriod,
      selectedAccountCode = selectedAccountCode,
      logActionFilter = logActionFilter
    )
  }

  val csvLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri: Uri? ->
    if (uri != null) {
      val ok = PrintAndExportUtils.exportCsvToUri(context, uri, table.headers, table.rows)
      onShowMessage(if (ok) "Exported ${selectedReport.title} (.csv)." else "Export failed.")
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Reports", style = MaterialTheme.typography.headlineSmall)
        Text("IRD Schedule 5/6, VAT, Income Tax, Double-Entry Accounts & Audit Trail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
          onClick = {
            val org = bundle.organization ?: return@OutlinedButton
            val html = PrintAndExportUtils.buildReportHtml(org, table.title, table.subtitle, table.headers, table.rows)
            PrintAndExportUtils.printHtml(context, table.title, html)
          },
          modifier = Modifier.testTag("report_print_btn")
        ) {
          Icon(Icons.Filled.Print, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Print")
        }
        OutlinedButton(
          onClick = {
            val safeName = selectedReport.name.lowercase()
            csvLauncher.launch("${safeName}.csv")
          },
          modifier = Modifier.testTag("report_export_btn")
        ) {
          Icon(Icons.Filled.Download, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Excel")
        }
      }
    }

    // Period Chips
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
      listOf(
        "THIS_MONTH" to "This month",
        "LAST_MONTH" to "Last month",
        "THIS_FY" to "This fiscal year",
        "ALL" to "All time"
      ).forEach { (k, lbl) ->
        FilterChip(selected = period == k, onClick = { period = k }, label = { Text(lbl) })
      }
    }

    // Report Selector Chips
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
      ReportType.entries.forEach { r ->
        FilterChip(
          selected = selectedReport == r,
          onClick = { selectedReport = r },
          label = { Text(r.title) },
          modifier = Modifier.testTag("report_chip_${r.name.lowercase()}")
        )
      }
    }

    if (selectedReport == ReportType.GENERAL_LEDGER && bundle.accounts.isNotEmpty()) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        bundle.accounts.forEach { acc ->
          FilterChip(
            selected = selectedAccountCode == acc.code,
            onClick = { selectedAccountCode = acc.code },
            label = { Text("${acc.code} ${acc.name}") }
          )
        }
      }
    }

    if (selectedReport == ReportType.ACTIVITY_LOG) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        listOf("ALL", "ISSUE", "PRINT", "CANCEL", "PAYMENT", "PURCHASE", "CASH_BANK", "FIXED_ASSET", "DEPRECIATION", "ADJUST", "SETTINGS", "BACKUP").forEach { act ->
          FilterChip(selected = logActionFilter == act, onClick = { logActionFilter = act }, label = { Text(act) })
        }
      }
    }

    Card(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(14.dp)
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text(table.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(table.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (table.footerNote.isNotEmpty()) {
          Spacer(Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
            Spacer(Modifier.width(6.dp))
            Text(table.footerNote, style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
          }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()

        val hScroll = rememberScrollState()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
          item {
            Row(
              modifier = Modifier
                .horizontalScroll(hScroll)
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              table.headers.forEach { h ->
                Text(
                  text = h.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.width(120.dp)
                )
              }
            }
            HorizontalDivider()
          }
          items(table.rows) { row ->
            val isCancelled = row.any { it.contains("CANCELLED") || it == "No" }
            Row(
              modifier = Modifier
                .horizontalScroll(hScroll)
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              row.forEach { cell ->
                Text(
                  text = cell,
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                  color = if (isCancelled && (cell.contains("CANCELLED") || cell == "No")) CrimsonAccent else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.width(120.dp)
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }
    }
  }
}

private fun buildReportTable(
  bundle: OrgBundle,
  report: ReportType,
  periodLabel: String,
  inPeriod: (String) -> Boolean,
  selectedAccountCode: String,
  logActionFilter: String
): ReportTable {
  val org = bundle.organization
  val sub = "${org?.businessName.orEmpty()} · PAN ${org?.panVatNumber.orEmpty()} · $periodLabel"

  return when (report) {
    ReportType.SALES_BOOK -> {
      val bills = bundle.bills.filter { it.status != "DRAFT" && inPeriod(it.dateBs) }.sortedBy { it.billNumber }
      val rows = bills.map { b ->
        val sign = if (b.billType == "CREDIT_NOTE") -1.0 else 1.0
        val activeFactor = if (b.status == "CANCELLED") 0.0 else sign
        val typeLabel = b.billType.replace("_", " ") + if (b.status == "CANCELLED") " (CANCELLED)" else ""
        listOf(
          b.dateBs,
          b.billNumber,
          b.buyerName,
          b.buyerPan.ifBlank { "-" },
          typeLabel,
          CurrencyUtils.formatNpr(b.totalAmount * activeFactor, false),
          CurrencyUtils.formatNpr(b.nonTaxableAmount * activeFactor, false),
          CurrencyUtils.formatNpr(b.discountTotal * activeFactor, false),
          CurrencyUtils.formatNpr(b.taxableAmount * activeFactor, false),
          CurrencyUtils.formatNpr(b.vatAmount * activeFactor, false)
        )
      }
      ReportTable(
        title = "Sales Book (बिक्री खाता)",
        subtitle = sub,
        headers = listOf("Date (BS)", "Bill No", "Buyer's Name", "Buyer's PAN", "Type", "Total Sales", "Non-Taxable", "Discount", "Taxable", "VAT"),
        rows = rows
      )
    }

    ReportType.PURCHASE_BOOK -> {
      val purchases = bundle.purchases.filter { inPeriod(it.dateBs) }.sortedBy { it.dateBs }
      val rows = purchases.map { p ->
        val f = if (p.status == "CANCELLED") 0.0 else 1.0
        listOf(
          p.dateBs,
          p.supplierBillNo,
          p.supplierName + if (p.status == "CANCELLED") " (CANCELLED)" else "",
          p.supplierPan.ifBlank { "-" },
          CurrencyUtils.formatNpr(p.totalAmount * f, false),
          CurrencyUtils.formatNpr(p.nonTaxableAmount * f, false),
          CurrencyUtils.formatNpr(p.taxableAmount * f, false),
          CurrencyUtils.formatNpr(p.vatAmount * f, false)
        )
      }
      ReportTable(
        title = "Purchase Book (खरिद खाता)",
        subtitle = sub,
        headers = listOf("Date (BS)", "Bill No", "Supplier's Name", "Supplier's PAN", "Total Purchase", "Non-Taxable", "Taxable", "VAT"),
        rows = rows
      )
    }

    ReportType.VAT_SUMMARY, ReportType.VAT_WORKSHEET -> {
      val bills = bundle.bills.filter { it.status == "ISSUED" && inPeriod(it.dateBs) }
      val purchases = bundle.purchases.filter { it.status == "ACTIVE" && inPeriod(it.dateBs) }
      val expenses = bundle.expenses.filter { it.status == "ACTIVE" && inPeriod(it.dateBs) }
      val months = (bills.map { it.dateBs.take(7) } + purchases.map { it.dateBs.take(7) } + expenses.map { it.dateBs.take(7) }).distinct().sorted()
      val rows = months.map { ym ->
        val mSales = bills.filter { it.dateBs.startsWith(ym) }.sumOf { if (it.billType == "CREDIT_NOTE") -it.totalAmount else it.totalAmount }
        val mTaxableSales = bills.filter { it.dateBs.startsWith(ym) }.sumOf { if (it.billType == "CREDIT_NOTE") -it.taxableAmount else it.taxableAmount }
        val mOutVat = bills.filter { it.dateBs.startsWith(ym) }.sumOf { if (it.billType == "CREDIT_NOTE") -it.vatAmount else it.vatAmount }
        val mPur = purchases.filter { it.dateBs.startsWith(ym) }.sumOf { it.totalAmount }
        val mTaxablePur = purchases.filter { it.dateBs.startsWith(ym) }.sumOf { it.taxableAmount }
        val mInVat = purchases.filter { it.dateBs.startsWith(ym) }.sumOf { it.vatAmount } + expenses.filter { it.dateBs.startsWith(ym) }.sumOf { it.vatAmount }
        val net = mOutVat - mInVat
        listOf(
          ym,
          CurrencyUtils.formatNpr(mSales, false),
          CurrencyUtils.formatNpr(mTaxableSales, false),
          CurrencyUtils.formatNpr(mOutVat, false),
          CurrencyUtils.formatNpr(mPur, false),
          CurrencyUtils.formatNpr(mTaxablePur, false),
          CurrencyUtils.formatNpr(mInVat, false),
          CurrencyUtils.formatNpr(net, false)
        )
      }
      ReportTable(
        title = report.title,
        subtitle = sub,
        headers = listOf("Month (BS)", "Total Sales", "Taxable Sales", "Output VAT", "Total Purchase", "Taxable Purchase", "Input VAT", "VAT Payable (+)"),
        rows = rows
      )
    }

    ReportType.MATERIALIZED_VIEW -> {
      val bills = bundle.bills.filter { it.status != "DRAFT" && inPeriod(it.dateBs) }.sortedBy { it.billNumber }
      val rows = bills.map { b ->
        listOf(
          b.fiscalYear.replace("-", "/"),
          b.billNumber,
          b.buyerName,
          b.buyerPan.ifBlank { "-" },
          b.dateBs,
          CurrencyUtils.formatNpr(b.subtotal, false),
          CurrencyUtils.formatNpr(b.discountTotal, false),
          CurrencyUtils.formatNpr(b.taxableAmount, false),
          CurrencyUtils.formatNpr(b.vatAmount, false),
          CurrencyUtils.formatNpr(b.totalAmount, false),
          if (b.cbmsSynced) "Yes" else "No",
          if (b.printCount > 0) "Yes (${b.printCount})" else "No",
          if (b.isActive) "Yes" else "No",
          b.firstPrintedAtMillis?.let { BikramSambat.formatDateTime(it) } ?: "-",
          b.issuedBy,
          b.firstPrintedBy ?: "-",
          if (b.cbmsRealTime) "Yes" else "No"
        )
      }
      ReportTable(
        title = "Materialized View (Schedule 5)",
        subtitle = sub,
        headers = listOf(
          "Fiscal Year", "Bill No", "Customer Name", "Customer PAN", "Bill Date",
          "Amount", "Discount", "Taxable", "Tax", "Total", "Sync IRD",
          "Printed", "Is Active", "Printed Time", "Entered By", "Printed By", "Real-time"
        ),
        rows = rows
      )
    }

    ReportType.ANNEX_13 -> {
      val rows = bundle.allParties.map { p ->
        val sales = bundle.bills.filter { it.partyId == p.id && it.status == "ISSUED" && inPeriod(it.dateBs) }.sumOf { if (it.billType == "CREDIT_NOTE") -it.taxableAmount - it.nonTaxableAmount else it.taxableAmount + it.nonTaxableAmount }
        val pur = bundle.purchases.filter { it.supplierId == p.id && it.status == "ACTIVE" && inPeriod(it.dateBs) }.sumOf { it.taxableAmount + it.nonTaxableAmount }
        listOf(p.name, p.pan.ifBlank { "-" }, p.type, CurrencyUtils.formatNpr(sales, false), CurrencyUtils.formatNpr(pur, false))
      }.filter { it[3] != "0.00" || it[4] != "0.00" }
      ReportTable("Annex 13 (अनुसूची १३)", sub, listOf("Party Name", "PAN", "Type", "Sales (Excl. VAT)", "Purchases (Excl. VAT)"), rows)
    }

    ReportType.TDS_REGISTER -> {
      val purRows = bundle.purchases.filter { it.status == "ACTIVE" && it.tdsAmount > 0 && inPeriod(it.dateBs) }.map {
        listOf(it.dateBs, it.supplierName, it.supplierPan.ifBlank { "-" }, it.tdsCategory, CurrencyUtils.formatNpr(it.tdsAmount, false))
      }
      val expRows = bundle.expenses.filter { it.status == "ACTIVE" && it.tdsAmount > 0 && inPeriod(it.dateBs) }.map {
        listOf(it.dateBs, it.paidTo, it.supplierPan.ifBlank { "-" }, "${it.category} (${it.tdsRate}%)", CurrencyUtils.formatNpr(it.tdsAmount, false))
      }
      val payRows = bundle.payrollRuns.filter { (it.incomeTaxTds + it.socialSecurityTax) > 0 }.map {
        listOf(it.monthBs, it.employeeName, "-", "Salary TDS", CurrencyUtils.formatNpr(it.incomeTaxTds + it.socialSecurityTax, false))
      }
      ReportTable("TDS Register", sub, listOf("Date/Month", "Party / Employee", "PAN", "Heading", "TDS Amount"), purRows + expRows + payRows)
    }

    ReportType.TDS_FROM_CUSTOMERS -> {
      val rows = bundle.payments.filter { it.direction == "RECEIVED" && it.tdsDeducted > 0 && inPeriod(it.dateBs) }.map {
        listOf(it.dateBs, it.partyName, it.billNumber, CurrencyUtils.formatNpr(it.amount, false), CurrencyUtils.formatNpr(it.tdsDeducted, false))
      }
      ReportTable("TDS Withheld by Customers", sub, listOf("Date (BS)", "Customer", "Bill No", "Net Received", "TDS Deducted"), rows)
    }

    ReportType.PROFIT_AND_LOSS -> {
      val balances = computeAccountBalances(bundle)
      val revenueAccounts = bundle.accounts.filter { it.type == "Revenue" }
      val expenseAccounts = bundle.accounts.filter { it.type == "Expense" }
      val rows = mutableListOf<List<String>>()
      var totalInc = 0.0
      revenueAccounts.forEach { acc ->
        val amt = -(balances[acc.code] ?: 0.0)
        totalInc += amt
        rows += listOf("INCOME", acc.code, acc.name, CurrencyUtils.formatNpr(amt, false))
      }
      rows += listOf("TOTAL INCOME", "", "", CurrencyUtils.formatNpr(totalInc, false))
      var totalExp = 0.0
      expenseAccounts.forEach { acc ->
        val amt = balances[acc.code] ?: 0.0
        totalExp += amt
        rows += listOf("EXPENSE", acc.code, acc.name, CurrencyUtils.formatNpr(amt, false))
      }
      rows += listOf("TOTAL EXPENSES", "", "", CurrencyUtils.formatNpr(totalExp, false))
      val netProfit = CurrencyUtils.round2(totalInc - totalExp)
      rows += listOf(if (netProfit >= 0) "NET PROFIT" else "NET LOSS", "", "", CurrencyUtils.formatNpr(netProfit))
      ReportTable("Profit & Loss", sub, listOf("Section", "Code", "Account", "Amount (Rs)"), rows)
    }

    ReportType.BALANCE_SHEET -> {
      val balances = computeAccountBalances(bundle)
      val assets = bundle.accounts.filter { it.type == "Asset" }
      val liabilities = bundle.accounts.filter { it.type == "Liability" }
      val equity = bundle.accounts.filter { it.type == "Equity" }
      val profit = bundle.accounts.filter { it.type == "Revenue" }.sumOf { -(balances[it.code] ?: 0.0) } -
        bundle.accounts.filter { it.type == "Expense" }.sumOf { balances[it.code] ?: 0.0 }

      val rows = mutableListOf<List<String>>()
      var totalAssets = 0.0
      assets.forEach { a ->
        val bal = balances[a.code] ?: 0.0
        totalAssets += bal
        rows += listOf("ASSET", a.code, a.name, CurrencyUtils.formatNpr(bal, false))
      }
      rows += listOf("TOTAL ASSETS", "", "", CurrencyUtils.formatNpr(totalAssets, false))

      var totalLiab = 0.0
      liabilities.forEach { l ->
        val bal = -(balances[l.code] ?: 0.0)
        totalLiab += bal
        rows += listOf("LIABILITY", l.code, l.name, CurrencyUtils.formatNpr(bal, false))
      }
      var totalEq = profit
      equity.forEach { e ->
        val bal = -(balances[e.code] ?: 0.0)
        totalEq += bal
        rows += listOf("EQUITY", e.code, e.name, CurrencyUtils.formatNpr(bal, false))
      }
      rows += listOf("EQUITY", "-", "Profit / (Loss) to date", CurrencyUtils.formatNpr(profit, false))
      rows += listOf("LIABILITIES + EQUITY", "", "", CurrencyUtils.formatNpr(totalLiab + totalEq, false))

      val balanced = kotlin.math.abs(totalAssets - (totalLiab + totalEq)) < 0.05
      ReportTable(
        title = "Balance Sheet",
        subtitle = sub,
        headers = listOf("Section", "Code", "Account", "Amount (Rs)"),
        rows = rows,
        footerNote = if (balanced) "Assets equal liabilities plus equity" else ""
      )
    }

    ReportType.TRIAL_BALANCE -> {
      val sums = mutableMapOf<String, Pair<Double, Double>>()
      bundle.journalLines.forEach { jl ->
        val prev = sums[jl.accountCode] ?: (0.0 to 0.0)
        sums[jl.accountCode] = (prev.first + jl.debit) to (prev.second + jl.credit)
      }
      var totDr = 0.0
      var totCr = 0.0
      val rows = bundle.accounts.mapNotNull { acc ->
        val (dr, cr) = sums[acc.code] ?: (0.0 to 0.0)
        if (dr == 0.0 && cr == 0.0) null else {
          val net = dr - cr
          val dCol = if (net > 0) net else 0.0
          val cCol = if (net < 0) -net else 0.0
          totDr += dCol
          totCr += cCol
          listOf(acc.code, acc.name, acc.type, CurrencyUtils.formatNpr(dCol, false), CurrencyUtils.formatNpr(cCol, false))
        }
      } + listOf(listOf("", "Total", "", CurrencyUtils.formatNpr(totDr, false), CurrencyUtils.formatNpr(totCr, false)))
      ReportTable("Trial Balance", sub, listOf("Code", "Account", "Type", "Debit", "Credit"), rows)
    }

    ReportType.GENERAL_LEDGER -> {
      val entryMap = bundle.journalEntries.associateBy { it.id }
      var running = 0.0
      val rows = bundle.journalLines.filter { it.accountCode == selectedAccountCode }.map { jl ->
        val e = entryMap[jl.journalEntryId]
        running = CurrencyUtils.round2(running + jl.debit - jl.credit)
        listOf(
          e?.dateBs.orEmpty(),
          e?.referenceNo.orEmpty(),
          e?.description.orEmpty(),
          CurrencyUtils.formatNpr(jl.debit, false),
          CurrencyUtils.formatNpr(jl.credit, false),
          CurrencyUtils.formatNpr(running, false)
        )
      }
      val accName = bundle.accounts.find { it.code == selectedAccountCode }?.name ?: selectedAccountCode
      ReportTable("General Ledger — $selectedAccountCode $accName", sub, listOf("Date (BS)", "Ref", "Description", "Debit", "Credit", "Balance"), rows)
    }

    ReportType.RECEIVABLES_PAYABLES -> {
      val rows = bundle.parties.mapNotNull { p ->
        var bal = p.openingBalance
        bundle.bills.filter { it.partyId == p.id && it.status == "ISSUED" }.forEach { b ->
          bal += if (b.billType == "CREDIT_NOTE") -b.totalAmount else b.totalAmount
        }
        bundle.payments.filter { it.partyId == p.id && it.direction == "RECEIVED" }.forEach { bal -= (it.amount + it.tdsDeducted) }
        bundle.purchases.filter { it.supplierId == p.id && it.status == "ACTIVE" }.forEach { bal -= (it.totalAmount - it.tdsAmount) }
        bundle.payments.filter { it.partyId == p.id && it.direction == "PAID" }.forEach { bal += it.amount }
        if (kotlin.math.abs(bal) < 0.01) null else {
          listOf(p.name, p.type, p.pan.ifBlank { "-" }, if (bal > 0) "Receivable" else "Payable", CurrencyUtils.formatNpr(kotlin.math.abs(bal), false))
        }
      }
      ReportTable("Receivables & Payables", sub, listOf("Party", "Type", "PAN", "Direction", "Balance"), rows)
    }

    ReportType.SALES_BY_ITEM -> {
      val activeBillIds = bundle.bills.filter { it.status == "ISSUED" && inPeriod(it.dateBs) }.associateBy { it.id }
      val grouped = mutableMapOf<String, Pair<Double, Double>>()
      bundle.billLines.forEach { l ->
        val bill = activeBillIds[l.billId] ?: return@forEach
        val sign = if (bill.billType == "CREDIT_NOTE") -1.0 else 1.0
        val prev = grouped[l.description] ?: (0.0 to 0.0)
        grouped[l.description] = (prev.first + l.quantity * sign) to (prev.second + l.taxableAmount * sign)
      }
      val rows = grouped.entries.map { (name, pair) ->
        listOf(name, CurrencyUtils.formatNpr(pair.first, false), CurrencyUtils.formatNpr(pair.second, false))
      }
      ReportTable("Sales by Item", sub, listOf("Item", "Quantity Sold", "Taxable Revenue"), rows)
    }

    ReportType.ACTIVITY_LOG -> {
      val logs = bundle.activityLogs.filter { logActionFilter == "ALL" || it.action == logActionFilter }
      val rows = logs.map { l ->
        listOf(BikramSambat.formatDateTime(l.timestampMillis), l.user, l.action, l.recordTitle, l.details)
      }
      ReportTable("Activity Log (Audit Trail)", sub, listOf("When", "User", "Action", "Record", "Details"), rows)
    }
  }
}

private fun computeAccountBalances(bundle: OrgBundle): Map<String, Double> {
  val map = mutableMapOf<String, Double>()
  bundle.journalLines.forEach { jl ->
    map[jl.accountCode] = (map[jl.accountCode] ?: 0.0) + jl.debit - jl.credit
  }
  return map
}
