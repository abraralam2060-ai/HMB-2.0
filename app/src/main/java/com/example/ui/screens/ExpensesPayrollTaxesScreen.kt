package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.OrgBundle
import com.example.ui.components.BsDateInputField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import kotlin.math.max

@Composable
fun ExpensesScreen(
  bundle: OrgBundle,
  onAddExpense: (String, String, String, String, String, String, Double, Boolean, Double, String) -> Unit,
  onCancelExpense: (Long, String) -> Unit
) {
  var showAdd by remember { mutableStateOf(false) }
  var catFilter by remember { mutableStateOf("ALL") }
  var cancelTargetId by remember { mutableStateOf<Long?>(null) }

  val filtered = remember(bundle.expenses, catFilter) {
    if (catFilter == "ALL") bundle.expenses else bundle.expenses.filter { it.category == catFilter }
  }
  val totalShown = filtered.filter { it.status == "ACTIVE" }.sumOf { it.totalAmount }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Expenses", style = MaterialTheme.typography.headlineSmall)
        Text("Rent, utilities, travel and other running costs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(onClick = { showAdd = true }, modifier = Modifier.testTag("add_expense_btn"), shape = RoundedCornerShape(10.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text("Add expense")
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
      listOf("ALL", "Rent", "Utilities", "Travel", "Office Supplies", "Repairs", "Other").forEach { c ->
        FilterChip(selected = catFilter == c, onClick = { catFilter = c }, label = { Text(if (c == "ALL") "All categories" else c) })
      }
    }

    if (filtered.isEmpty()) {
      EmptyStateCard(Icons.Filled.Receipt, "No expenses yet", "Record rent, utilities and running costs with supplier bill number, VAT and TDS.")
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        items(filtered, key = { it.id }) { exp ->
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${exp.category} · ${exp.paidTo}", style = MaterialTheme.typography.titleSmall)
                Text("${exp.dateBs} · Paid by ${exp.paidBy}${if (exp.supplierBillNo.isNotBlank()) " · Bill ${exp.supplierBillNo}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(CurrencyUtils.formatNpr(exp.totalAmount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
                if (exp.status == "CANCELLED") {
                  StatusPill("Cancelled", CrimsonContainer, CrimsonAccent)
                } else {
                  TextButton(onClick = { cancelTargetId = exp.id }) { Text("Cancel", color = CrimsonAccent) }
                }
              }
            }
          }
        }
      }
      Text("Total active shown: ${CurrencyUtils.formatNpr(totalShown)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
    }
  }

  if (showAdd) {
    var dateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var category by remember { mutableStateOf("Rent") }
    var paidTo by remember { mutableStateOf("") }
    var pan by remember { mutableStateOf("") }
    var billNo by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf("Cash") }
    var amountStr by remember { mutableStateOf("") }
    var vatClaimable by remember { mutableStateOf(false) }
    var tdsRateStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAdd = false },
      title = { Text("Add expense") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Rent", "Utilities", "Travel", "Office Supplies", "Repairs", "Other").forEach { c ->
              FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
            }
          }
          OutlinedTextField(value = paidTo, onValueChange = { paidTo = it }, label = { Text("Paid to *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = pan, onValueChange = { pan = it.filter { c -> c.isDigit() }.take(9) }, label = { Text("PAN") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = billNo, onValueChange = { billNo = it }, label = { Text("Bill no") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount (excl. VAT) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = tdsRateStr, onValueChange = { tdsRateStr = it }, label = { Text("TDS %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.7f))
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = vatClaimable, onCheckedChange = { vatClaimable = it })
            Text("VAT 13% claimable")
          }
          OutlinedTextField(value = paidBy, onValueChange = { paidBy = it }, label = { Text("Paid by (Cash / Bank Transfer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          onAddExpense(dateBs, category, paidTo, pan, billNo, paidBy, amountStr.toDoubleOrNull() ?: 0.0, vatClaimable, tdsRateStr.toDoubleOrNull() ?: 0.0, notes)
          showAdd = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
    )
  }

  cancelTargetId?.let { id ->
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { cancelTargetId = null },
      title = { Text("Cancel expense") },
      text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason (mandatory) *") }) },
      confirmButton = {
        Button(onClick = { onCancelExpense(id, reason); cancelTargetId = null }, colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)) { Text("Cancel expense") }
      },
      dismissButton = { TextButton(onClick = { cancelTargetId = null }) { Text("Go back") } }
    )
  }
}

@Composable
fun PayrollScreen(
  bundle: OrgBundle,
  onSaveEmployee: (String, String, String, String, Double, Double, Boolean) -> Unit,
  onRunPayroll: (Int, Int, String) -> Unit
) {
  var tab by remember { mutableIntStateOf(0) }
  var showAddEmp by remember { mutableStateOf(false) }
  var showRunSalary by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Payroll", style = MaterialTheme.typography.headlineSmall)
        Text("Monthly salary, SSF / provident fund and salary TDS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(onClick = { if (tab == 1) showAddEmp = true else showRunSalary = true }, shape = RoundedCornerShape(10.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text(if (tab == 1) "Add employee" else "New month's salary")
      }
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Salary by month") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Employees") })
      Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Tax slabs") })
    }

    when (tab) {
      0 -> {
        if (bundle.payrollRuns.isEmpty()) {
          EmptyStateCard(Icons.Filled.Badge, "No salary recorded yet", "Add your employees, then run a month's salary. Nepal tax slabs and SSF are computed automatically.")
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bundle.payrollRuns, key = { it.id }) { run ->
              Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${run.employeeName} · ${run.monthBs}", style = MaterialTheme.typography.titleSmall)
                    Text("Net ${CurrencyUtils.formatNpr(run.netPayable)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = EmeraldSuccess)
                  }
                  Text(
                    "Gross ${CurrencyUtils.formatNpr(run.grossSalary, false)} · SSF Emp ${CurrencyUtils.formatNpr(run.ssfEmployee, false)} · TDS ${CurrencyUtils.formatNpr(run.incomeTaxTds + run.socialSecurityTax, false)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }
      1 -> {
        if (bundle.employees.isEmpty()) {
          EmptyStateCard(Icons.Filled.Badge, "No employees yet", "Tap Add employee to enter basic salary, marital status and SSF enrollment.")
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bundle.employees, key = { it.id }) { emp ->
              Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column {
                    Text(emp.name, style = MaterialTheme.typography.titleMedium)
                    Text("${emp.designation.ifBlank { "Staff" }} · ${emp.maritalStatus} · ${if (emp.ssfApplicable) "SSF 11%/20%" else "No SSF"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(CurrencyUtils.formatNpr(emp.monthlyBasicSalary + emp.monthlyAllowance), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
                }
              }
            }
          }
        }
      }
      else -> {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nepal Income Tax Act 2058 — Annual Salary Slabs", style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            Text("Slab 1: Up to Rs 5,00,000 (Single) / Rs 6,00,000 (Married) → 1% Social Security Tax (waived if enrolled in SSF)")
            Text("Slab 2: Next Rs 2,00,000 → 10%")
            Text("Slab 3: Next Rs 3,00,000 → 20%")
            Text("Slab 4: Next Rs 10,00,000 → 30%")
            Text("Slab 5: Above Rs 20,00,000 (Single) / Rs 21,00,000 (Married) → 36%")
          }
        }
      }
    }
  }

  if (showAddEmp) {
    var name by remember { mutableStateOf("") }
    var pan by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("") }
    var marital by remember { mutableStateOf("SINGLE") }
    var basic by remember { mutableStateOf("") }
    var allowance by remember { mutableStateOf("0") }
    var ssf by remember { mutableStateOf(true) }

    AlertDialog(
      onDismissRequest = { showAddEmp = false },
      title = { Text("Add employee") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true)
          OutlinedTextField(value = pan, onValueChange = { pan = it.filter { c -> c.isDigit() }.take(9) }, label = { Text("PAN") }, singleLine = true)
          OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = marital == "SINGLE", onClick = { marital = "SINGLE" }, label = { Text("Single") })
            FilterChip(selected = marital == "MARRIED", onClick = { marital = "MARRIED" }, label = { Text("Married") })
          }
          OutlinedTextField(value = basic, onValueChange = { basic = it }, label = { Text("Monthly basic salary *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
          OutlinedTextField(value = allowance, onValueChange = { allowance = it }, label = { Text("Monthly allowance") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = ssf, onCheckedChange = { ssf = it })
            Text("Enrolled in SSF (11% emp + 20% employer)")
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveEmployee(name, pan, designation, marital, basic.toDoubleOrNull() ?: 0.0, allowance.toDoubleOrNull() ?: 0.0, ssf)
          showAddEmp = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showAddEmp = false }) { Text("Cancel") } }
    )
  }

  if (showRunSalary) {
    val todayBs = remember { BikramSambat.todayBs() }
    var yearBs by remember { mutableStateOf(todayBs.year.toString()) }
    var monthIdx by remember { mutableStateOf(todayBs.month) }
    var paidBy by remember { mutableStateOf("Bank Transfer") }
    AlertDialog(
      onDismissRequest = { showRunSalary = false },
      title = { Text("Run monthly salary") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = yearBs, onValueChange = { yearBs = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("BS Year") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            BikramSambat.monthNames.forEachIndexed { i, mName ->
              FilterChip(selected = monthIdx == i + 1, onClick = { monthIdx = i + 1 }, label = { Text(mName) })
            }
          }
          OutlinedTextField(value = paidBy, onValueChange = { paidBy = it }, label = { Text("Paid by") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onRunPayroll(yearBs.toIntOrNull() ?: todayBs.year, monthIdx, paidBy)
          showRunSalary = false
        }) { Text("Run payroll") }
      },
      dismissButton = { TextButton(onClick = { showRunSalary = false }) { Text("Cancel") } }
    )
  }
}

@Composable
fun TaxesScreen(
  bundle: OrgBundle,
  onRecordDeposit: (String, String, String, Double, String, String) -> Unit
) {
  var tab by remember { mutableIntStateOf(0) }
  var showDepositDialog by remember { mutableStateOf<Pair<String, String>?>(null) } // taxType, periodLabel
  var returnSheetMonth by remember { mutableStateOf<String?>(null) }

  // Compute monthly VAT ledger
  val todayBs = remember { BikramSambat.todayBs() }
  val activeBills = remember(bundle.bills) { bundle.bills.filter { it.status == "ISSUED" } }
  val activePurchases = remember(bundle.purchases) { bundle.purchases.filter { it.status == "ACTIVE" } }
  val activeExpenses = remember(bundle.expenses) { bundle.expenses.filter { it.status == "ACTIVE" } }

  val months = remember(activeBills, activePurchases, activeExpenses, todayBs) {
    val set = linkedSetOf(todayBs.toIsoBs().take(7))
    activeBills.forEach { set += it.dateBs.take(7) }
    activePurchases.forEach { set += it.dateBs.take(7) }
    activeExpenses.forEach { set += it.dateBs.take(7) }
    set.sorted()
  }

  val vatDeposits = remember(bundle.taxDeposits) { bundle.taxDeposits.filter { it.taxType == "VAT" } }
  val tdsDeposits = remember(bundle.taxDeposits) { bundle.taxDeposits.filter { it.taxType == "TDS" } }
  val advDeposits = remember(bundle.taxDeposits) { bundle.taxDeposits.filter { it.taxType == "ADVANCE_INCOME_TAX" } }

  var creditCarriedForward = 0.0
  val vatRows = months.map { ym ->
    val parts = ym.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: todayBs.year
    val m = parts.getOrNull(1)?.toIntOrNull() ?: todayBs.month
    val label = "${BikramSambat.monthNames.getOrElse(m - 1) { "" }} $y"
    val dueDate = com.example.util.BsDate(y, m, 1).dueVatDateBs().toDisplayBs()

    val outputVat = CurrencyUtils.round2(activeBills.filter { it.dateBs.startsWith(ym) }.sumOf { if (it.billType == "CREDIT_NOTE") -it.vatAmount else it.vatAmount })
    val inputVat = CurrencyUtils.round2(
      activePurchases.filter { it.dateBs.startsWith(ym) }.sumOf { it.vatAmount } +
        activeExpenses.filter { it.dateBs.startsWith(ym) }.sumOf { it.vatAmount }
    )
    val creditBf = creditCarriedForward
    val net = CurrencyUtils.round2(outputVat - inputVat - creditBf)
    val payable = max(0.0, net)
    creditCarriedForward = if (net < 0) CurrencyUtils.round2(-net) else 0.0
    val paid = CurrencyUtils.round2(vatDeposits.filter { it.periodLabel == label }.sumOf { it.amount })
    val toPay = max(0.0, CurrencyUtils.round2(payable - paid))
    Triple(label, dueDate, listOf(outputVat, inputVat, creditBf, payable, paid, toPay))
  }

  val totalVatToPay = vatRows.sumOf { it.third[5] }
  val tdsFromPurchases = activePurchases.sumOf { it.tdsAmount }
  val tdsFromExpenses = activeExpenses.sumOf { it.tdsAmount }
  val tdsFromPayroll = bundle.payrollRuns.sumOf { it.incomeTaxTds + it.socialSecurityTax }
  val totalTdsWithheld = CurrencyUtils.round2(tdsFromPurchases + tdsFromExpenses + tdsFromPayroll)
  val totalTdsDeposited = CurrencyUtils.round2(tdsDeposits.sumOf { it.amount })
  val tdsOutstanding = max(0.0, CurrencyUtils.round2(totalTdsWithheld - totalTdsDeposited))

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Column {
      Text("Taxes", style = MaterialTheme.typography.headlineSmall)
      Text("VAT you pay to IRD, TDS you withhold and deposit, and advance income tax", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("VAT to pay") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("TDS to deposit") })
      Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Advance tax") })
    }

    when (tab) {
      0 -> {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMetricCard("VAT waiting to be paid", CurrencyUtils.formatNpr(totalVatToPay), "Due 25th of next BS month", Icons.Filled.AccountBalance, CobaltPrimary, Modifier.weight(1f))
            KpiMetricCard("Credit carried forward", CurrencyUtils.formatNpr(creditCarriedForward), "Offset against future VAT", Icons.Filled.AccountBalance, EmeraldSuccess, Modifier.weight(1f))
          }
          vatRows.reversed().forEach { (monthLabel, dueDate, nums) ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(monthLabel, style = MaterialTheme.typography.titleMedium)
                  Text("Due $dueDate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  "Output ${CurrencyUtils.formatNpr(nums[0], false)} · Input ${CurrencyUtils.formatNpr(nums[1], false)} · Credit B/F ${CurrencyUtils.formatNpr(nums[2], false)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("To pay: ${CurrencyUtils.formatNpr(nums[5])}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { returnSheetMonth = monthLabel }) { Text("Return sheet") }
                    Button(onClick = { showDepositDialog = "VAT" to monthLabel }) { Text("Record payment") }
                  }
                }
              }
            }
          }
        }
      }
      1 -> {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiMetricCard("TDS to deposit", CurrencyUtils.formatNpr(tdsOutstanding), "Withheld ${CurrencyUtils.formatNpr(totalTdsWithheld)} · Paid ${CurrencyUtils.formatNpr(totalTdsDeposited)}", Icons.Filled.AccountBalance, CobaltPrimary)
          Button(onClick = { showDepositDialog = "TDS" to "${todayBs.monthName} ${todayBs.year}" }) { Text("Record TDS deposit") }
        }
      }
      else -> {
        val totalIncome = activeBills.sumOf { if (it.billType == "CREDIT_NOTE") -it.taxableAmount - it.nonTaxableAmount else it.taxableAmount + it.nonTaxableAmount }
        val totalExp = activePurchases.sumOf { it.taxableAmount + it.nonTaxableAmount } + activeExpenses.sumOf { it.amountBeforeVat } + bundle.payrollRuns.sumOf { it.grossSalary }
        val estProfit = max(0.0, totalIncome - totalExp)
        val taxRate = bundle.organization?.incomeTaxRate ?: 25.0
        val estTax = CurrencyUtils.round2(estProfit * (taxRate / 100.0))
        val advPaid = CurrencyUtils.round2(advDeposits.sumOf { it.amount })
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiMetricCard("Estimated Annual Income Tax ($taxRate%)", CurrencyUtils.formatNpr(estTax), "Advance paid: ${CurrencyUtils.formatNpr(advPaid)}", Icons.Filled.AccountBalance, CobaltPrimary)
          Text("Installment schedule: Poush 40% (${CurrencyUtils.formatNpr(estTax * 0.4)}) · Chaitra 70% · Ashadh 100%", style = MaterialTheme.typography.bodyMedium)
          Button(onClick = { showDepositDialog = "ADVANCE_INCOME_TAX" to "FY ${todayBs.fiscalYearDisplay()}" }) { Text("Record advance tax installment") }
        }
      }
    }
  }

  returnSheetMonth?.let { mLabel ->
    val row = vatRows.find { it.first == mLabel }
    AlertDialog(
      onDismissRequest = { returnSheetMonth = null },
      title = { Text("IRD VAT Return Worksheet — $mLabel") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Copy these figures into the IRD taxpayer portal by the 25th of next BS month:")
          HorizontalDivider()
          Text("Output VAT (Sales): ${CurrencyUtils.formatNpr(row?.third?.get(0) ?: 0.0)}")
          Text("Input VAT (Purchases & Expenses): ${CurrencyUtils.formatNpr(row?.third?.get(1) ?: 0.0)}")
          Text("Credit Brought Forward: ${CurrencyUtils.formatNpr(row?.third?.get(2) ?: 0.0)}")
          Text("Net VAT Payable: ${CurrencyUtils.formatNpr(row?.third?.get(3) ?: 0.0)}", fontWeight = FontWeight.Bold)
        }
      },
      confirmButton = { TextButton(onClick = { returnSheetMonth = null }) { Text("Close") } }
    )
  }

  showDepositDialog?.let { (taxType, periodLabel) ->
    var amt by remember { mutableStateOf("") }
    var dateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var voucher by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf("Bank Transfer") }
    AlertDialog(
      onDismissRequest = { showDepositDialog = null },
      title = { Text("Record $taxType deposit") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Period: $periodLabel")
          OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount (Rs) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it })
          OutlinedTextField(value = voucher, onValueChange = { voucher = it }, label = { Text("Revenue voucher / E-payment no") }, singleLine = true)
          OutlinedTextField(value = paidBy, onValueChange = { paidBy = it }, label = { Text("Paid by") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onRecordDeposit(taxType, periodLabel, dateBs, amt.toDoubleOrNull() ?: 0.0, voucher, paidBy)
          showDepositDialog = null
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showDepositDialog = null }) { Text("Cancel") } }
    )
  }
}
