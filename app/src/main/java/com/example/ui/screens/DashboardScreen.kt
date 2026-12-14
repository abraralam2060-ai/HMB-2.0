package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.OrgBundle
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.KpiMetricCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import kotlin.math.max

@Composable
fun DashboardScreen(
  bundle: OrgBundle,
  onNewBill: () -> Unit,
  onNewPurchase: () -> Unit,
  onOpenBill: (Long) -> Unit,
  onViewAllBills: () -> Unit,
  onViewInventory: () -> Unit,
  onViewReports: () -> Unit,
  onOpenCashBank: () -> Unit,
  onOpenFixedAssets: () -> Unit
) {
  val todayBs = remember { BikramSambat.todayBs() }
  val todayIso = remember { todayBs.toIsoBs() }
  val monthPrefix = remember { todayIso.take(7) }

  val activeIssuedBills = remember(bundle.bills) {
    bundle.bills.filter { it.status == "ISSUED" }
  }

  val todayBills = remember(activeIssuedBills, todayIso) {
    activeIssuedBills.filter { it.dateBs == todayIso }
  }
  val todaySales = remember(todayBills) {
    todayBills.sumOf { if (it.billType == "CREDIT_NOTE") -it.totalAmount else it.totalAmount }
  }

  val monthBills = remember(activeIssuedBills, monthPrefix) {
    activeIssuedBills.filter { it.dateBs.startsWith(monthPrefix) }
  }
  val monthSales = remember(monthBills) {
    monthBills.sumOf { if (it.billType == "CREDIT_NOTE") -it.totalAmount else it.totalAmount }
  }

  val customersOwe = remember(activeIssuedBills, bundle.parties) {
    val billDues = activeIssuedBills
      .filter { it.billType != "CREDIT_NOTE" }
      .sumOf { max(0.0, it.totalAmount - it.paidAmount) }
    val openingDues = bundle.parties.filter { it.openingBalance > 0 }.sumOf { it.openingBalance }
    CurrencyUtils.round2(billDues + openingDues)
  }

  val oweSuppliers = remember(bundle.purchases, bundle.parties) {
    val purchaseDues = bundle.purchases
      .filter { it.status == "ACTIVE" }
      .sumOf { max(0.0, (it.totalAmount - it.tdsAmount) - it.paidAmount) }
    val openingCredit = bundle.parties.filter { it.openingBalance < 0 }.sumOf { -it.openingBalance }
    CurrencyUtils.round2(purchaseDues + openingCredit)
  }

  val vatCollectedMonth = remember(monthBills) {
    monthBills.sumOf { if (it.billType == "CREDIT_NOTE") -it.vatAmount else it.vatAmount }
  }
  val vatPaidMonth = remember(bundle.purchases, bundle.expenses, monthPrefix) {
    val purVat = bundle.purchases
      .filter { it.status == "ACTIVE" && it.dateBs.startsWith(monthPrefix) }
      .sumOf { it.vatAmount }
    val expVat = bundle.expenses
      .filter { it.status == "ACTIVE" && it.dateBs.startsWith(monthPrefix) }
      .sumOf { it.vatAmount }
    CurrencyUtils.round2(purVat + expVat)
  }
  val vatToPay = CurrencyUtils.round2(vatCollectedMonth - vatPaidMonth)

  val lowStockItems = remember(bundle.items) {
    bundle.items.filter { !it.isService && it.currentStock <= it.lowStockThreshold }
  }

  val cashInHand = remember(bundle.journalLines) {
    CurrencyUtils.round2(bundle.journalLines.filter { it.accountCode == "1010" }.sumOf { it.debit - it.credit })
  }
  val bankBalance = remember(bundle.journalLines) {
    CurrencyUtils.round2(bundle.journalLines.filter { it.accountCode == "1020" }.sumOf { it.debit - it.credit })
  }
  val totalLiquidCashBank = CurrencyUtils.round2(cashInHand + bankBalance)

  val activeFixedAssets = remember(bundle.fixedAssets) {
    bundle.fixedAssets.filter { it.status == "ACTIVE" }
  }
  val fixedAssetsGrossCost = remember(activeFixedAssets) {
    CurrencyUtils.round2(activeFixedAssets.sumOf { it.cost })
  }
  val fixedAssetsAccumDep = remember(activeFixedAssets) {
    CurrencyUtils.round2(activeFixedAssets.sumOf { it.accumulatedDepreciation })
  }
  val fixedAssetsNetWdv = remember(fixedAssetsGrossCost, fixedAssetsAccumDep) {
    CurrencyUtils.round2((fixedAssetsGrossCost - fixedAssetsAccumDep).coerceAtLeast(0.0))
  }

  // Last 14 days BS chart data
  val chartSeries = remember(activeIssuedBills, todayIso) {
    (-13..0).map { delta ->
      val d = BikramSambat.addDaysBs(todayIso, delta)
      val iso = d.toIsoBs()
      val dayTotal = activeIssuedBills
        .filter { it.dateBs == iso }
        .sumOf { if (it.billType == "CREDIT_NOTE") -it.totalAmount else it.totalAmount }
      val label = "${iso.substring(5, 7)}-${iso.substring(8, 10)}"
      label to dayTotal
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header + Quick Actions
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("नमस्ते", style = MaterialTheme.typography.headlineMedium)
        Text(
          text = "${todayBs.toDisplayBs()} · Fiscal year ${todayBs.fiscalYearDisplay()}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onNewPurchase,
          modifier = Modifier.testTag("dashboard_new_purchase_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Purchase")
        }
        Button(
          onClick = onNewBill,
          modifier = Modifier.testTag("dashboard_new_bill_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("New Bill")
        }
      }
    }

    // Responsive 2x2 or 4-column KPI grid
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 720.dp
      if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          KpiMetricCard(
            title = "Today's Sales",
            value = CurrencyUtils.formatNpr(todaySales),
            subtitle = "${todayBills.size} bill(s)",
            icon = Icons.Filled.Today,
            accentColor = CobaltPrimary,
            modifier = Modifier.weight(1f)
          )
          KpiMetricCard(
            title = "Sales (${todayBs.monthName})",
            value = CurrencyUtils.formatNpr(monthSales),
            subtitle = "${monthBills.size} bill(s)",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            accentColor = EmeraldSuccess,
            modifier = Modifier.weight(1f)
          )
          KpiMetricCard(
            title = "Customers Owe You",
            value = CurrencyUtils.formatNpr(customersOwe),
            subtitle = "Receivables",
            icon = Icons.Filled.ArrowDownward,
            accentColor = CobaltPrimary,
            modifier = Modifier.weight(1f)
          )
          KpiMetricCard(
            title = "You Owe Suppliers",
            value = CurrencyUtils.formatNpr(oweSuppliers),
            subtitle = "Payables",
            icon = Icons.Filled.ArrowUpward,
            accentColor = CrimsonAccent,
            modifier = Modifier.weight(1f)
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMetricCard(
              title = "Today's Sales",
              value = CurrencyUtils.formatNpr(todaySales),
              subtitle = "${todayBills.size} bill(s)",
              icon = Icons.Filled.Today,
              accentColor = CobaltPrimary,
              modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
              title = "Sales (${todayBs.monthName})",
              value = CurrencyUtils.formatNpr(monthSales),
              subtitle = "${monthBills.size} bill(s)",
              icon = Icons.AutoMirrored.Filled.TrendingUp,
              accentColor = EmeraldSuccess,
              modifier = Modifier.weight(1f)
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMetricCard(
              title = "Customers Owe",
              value = CurrencyUtils.formatNpr(customersOwe),
              subtitle = "Receivables",
              icon = Icons.Filled.ArrowDownward,
              accentColor = CobaltPrimary,
              modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
              title = "Owe Suppliers",
              value = CurrencyUtils.formatNpr(oweSuppliers),
              subtitle = "Payables",
              icon = Icons.Filled.ArrowUpward,
              accentColor = CrimsonAccent,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // 14-day Sales Chart + VAT Position
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 720.dp
      if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          SalesChartCard(chartSeries, modifier = Modifier.weight(1.4f))
          VatPositionCard(
            monthName = todayBs.monthName,
            vatCollected = vatCollectedMonth,
            vatPaid = vatPaidMonth,
            vatPayable = vatToPay,
            isVatOrg = bundle.organization?.isVatRegistered ?: true,
            onViewReports = onViewReports,
            modifier = Modifier.weight(1f)
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          SalesChartCard(chartSeries)
          VatPositionCard(
            monthName = todayBs.monthName,
            vatCollected = vatCollectedMonth,
            vatPaid = vatPaidMonth,
            vatPayable = vatToPay,
            isVatOrg = bundle.organization?.isVatRegistered ?: true,
            onViewReports = onViewReports
          )
        }
      }
    }

    // Cash & Bank + Fixed Assets System Position
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 720.dp
      if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          CashBankDashboardCard(
            cashInHand = cashInHand,
            bankBalance = bankBalance,
            totalLiquid = totalLiquidCashBank,
            accountCount = bundle.bankAccounts.size,
            onOpenCashBank = onOpenCashBank,
            modifier = Modifier.weight(1f)
          )
          FixedAssetsDashboardCard(
            activeCount = activeFixedAssets.size,
            grossCost = fixedAssetsGrossCost,
            accumulatedDep = fixedAssetsAccumDep,
            netBookValue = fixedAssetsNetWdv,
            onOpenFixedAssets = onOpenFixedAssets,
            modifier = Modifier.weight(1f)
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CashBankDashboardCard(
            cashInHand = cashInHand,
            bankBalance = bankBalance,
            totalLiquid = totalLiquidCashBank,
            accountCount = bundle.bankAccounts.size,
            onOpenCashBank = onOpenCashBank
          )
          FixedAssetsDashboardCard(
            activeCount = activeFixedAssets.size,
            grossCost = fixedAssetsGrossCost,
            accumulatedDep = fixedAssetsAccumDep,
            netBookValue = fixedAssetsNetWdv,
            onOpenFixedAssets = onOpenFixedAssets
          )
        }
      }
    }

    // Recent Bills + Low Stock
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 720.dp
      if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          RecentBillsCard(bundle, onOpenBill, onViewAllBills, modifier = Modifier.weight(1.4f))
          LowStockCard(lowStockItems, onViewInventory, modifier = Modifier.weight(1f))
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          RecentBillsCard(bundle, onOpenBill, onViewAllBills)
          LowStockCard(lowStockItems, onViewInventory)
        }
      }
    }
  }
}

@Composable
private fun SalesChartCard(
  series: List<Pair<String, Double>>,
  modifier: Modifier = Modifier
) {
  val barColor = MaterialTheme.colorScheme.primary
  val negColor = MaterialTheme.colorScheme.error
  val gridColor = MaterialTheme.colorScheme.outlineVariant

  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text("Sales — last 14 days (BS)", style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(12.dp))
      val maxVal = max(100.0, series.maxOfOrNull { kotlin.math.abs(it.second) } ?: 100.0)
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
      ) {
        val count = series.size.coerceAtLeast(1)
        val step = size.width / count
        val barWidth = step * 0.56f
        val baseline = size.height * 0.85f

        for (i in 0..3) {
          val y = baseline * (i / 3f)
          drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        series.forEachIndexed { idx, (_, value) ->
          val ratio = (kotlin.math.abs(value) / maxVal).toFloat().coerceIn(0f, 1f)
          val barH = (baseline * 0.9f) * ratio
          val left = idx * step + (step - barWidth) / 2f
          if (value >= 0) {
            drawRoundRect(
              color = barColor,
              topLeft = Offset(left, baseline - barH),
              size = Size(barWidth, barH.coerceAtLeast(2.dp.toPx())),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
          } else {
            drawRoundRect(
              color = negColor,
              topLeft = Offset(left, baseline),
              size = Size(barWidth, (size.height - baseline) * ratio),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
          }
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(series.firstOrNull()?.first.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(series.getOrNull(series.size / 2)?.first.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(series.lastOrNull()?.first.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun VatPositionCard(
  monthName: String,
  vatCollected: Double,
  vatPaid: Double,
  vatPayable: Double,
  isVatOrg: Boolean,
  onViewReports: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("VAT — $monthName", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onViewReports) { Text("Details") }
      }
      if (!isVatOrg) {
        Text(
          "This organization is registered as PAN-only (non-VAT). VAT is not charged on bills.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        VatRow("VAT collected on sales", CurrencyUtils.formatNpr(vatCollected))
        VatRow("VAT paid on purchases", "- ${CurrencyUtils.formatNpr(vatPaid)}")
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            if (vatPayable >= 0) "VAT to pay IRD" else "VAT credit carried forward",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            CurrencyUtils.formatNpr(kotlin.math.abs(vatPayable)),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = if (vatPayable >= 0) MaterialTheme.colorScheme.primary else EmeraldSuccess
          )
        }
        Text(
          "File VAT return on the IRD portal by the 25th of next BS month.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun VatRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
  }
}

@Composable
private fun RecentBillsCard(
  bundle: OrgBundle,
  onOpenBill: (Long) -> Unit,
  onViewAllBills: () -> Unit,
  modifier: Modifier = Modifier
) {
  val recent = bundle.bills.take(5)
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Recent bills", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onViewAllBills) { Text("View all") }
      }
      if (recent.isEmpty()) {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(Modifier.width(10.dp))
          Text("No bills yet. Tap + New Bill or POS / Counter to issue your first invoice.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      } else {
        recent.forEachIndexed { index, bill ->
          if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenBill(bill.id) }
              .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(bill.billNumber, style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
              Text(
                "${bill.buyerName} · ${bill.dateBs}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                CurrencyUtils.formatNpr(bill.totalAmount, false),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
              )
              Spacer(Modifier.height(2.dp))
              BillStatusBadge(bill.status, bill.totalAmount, bill.paidAmount)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LowStockCard(
  lowStockItems: List<com.example.data.local.ItemEntity>,
  onViewInventory: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Low stock", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onViewInventory) { Text("View all") }
      }
      if (lowStockItems.isEmpty()) {
        Text("Stock levels look fine.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        lowStockItems.take(5).forEach { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberWarning)
            Spacer(Modifier.width(8.dp))
            Text(item.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.currentStock} ${item.unit}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = AmberWarning)
          }
        }
      }
    }
  }
}

@Composable
private fun CashBankDashboardCard(
  cashInHand: Double,
  bankBalance: Double,
  totalLiquid: Double,
  accountCount: Int,
  onOpenCashBank: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("dashboard_cash_bank_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = CobaltPrimary)
          Text("Cash & Bank", style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onOpenCashBank, modifier = Modifier.testTag("dashboard_open_cash_bank_btn")) {
          Text("Manage")
        }
      }
      VatRow("Cash in Hand (1010)", CurrencyUtils.formatNpr(cashInHand))
      VatRow("Bank & Wallets (1020)", CurrencyUtils.formatNpr(bankBalance))
      HorizontalDivider()
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Total Liquid Funds", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          CurrencyUtils.formatNpr(totalLiquid),
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
          color = EmeraldSuccess
        )
      }
      Text(
        "$accountCount linked bank / wallet account(s) synced with General Ledger.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun FixedAssetsDashboardCard(
  activeCount: Int,
  grossCost: Double,
  accumulatedDep: Double,
  netBookValue: Double,
  onOpenFixedAssets: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("dashboard_fixed_assets_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Domain, contentDescription = null, tint = CobaltPrimary)
          Text("Fixed Assets", style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onOpenFixedAssets, modifier = Modifier.testTag("dashboard_open_fixed_assets_btn")) {
          Text("Register")
        }
      }
      VatRow("Gross Asset Cost (1080)", CurrencyUtils.formatNpr(grossCost))
      VatRow("Accum. Depreciation (1085)", "- ${CurrencyUtils.formatNpr(accumulatedDep)}")
      HorizontalDivider()
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Net Book Value (WDV)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          CurrencyUtils.formatNpr(netBookValue),
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
          color = CobaltPrimary
        )
      }
      Text(
        "$activeCount active asset(s) tracked under Nepal Tax Schedule 2 blocks.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
