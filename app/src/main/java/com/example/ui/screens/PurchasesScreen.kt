package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PurchaseEntity
import com.example.data.local.PurchaseLineEntity
import com.example.data.repository.BillLineDraft
import com.example.ui.OrgBundle
import com.example.ui.components.BsDateInputField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import kotlinx.coroutines.flow.Flow

@Composable
fun PurchasesScreen(
  bundle: OrgBundle,
  showNewPurchase: Boolean,
  selectedPurchaseId: Long?,
  observePurchaseLines: (Long) -> Flow<List<PurchaseLineEntity>>,
  onOpenNewPurchase: (Boolean) -> Unit,
  onOpenPurchaseDetail: (Long?) -> Unit,
  onRecordPurchase: (
    supplierId: Long?,
    supplierName: String,
    supplierPan: String,
    supplierAddress: String,
    supplierBillNo: String,
    dateBs: String,
    paymentMethod: String,
    isImport: Boolean,
    customsDeclarationNo: String,
    customsDuty: Double,
    exciseDuty: Double,
    tdsCategory: String,
    tdsRatePercent: Double,
    lines: List<BillLineDraft>,
    remarks: String
  ) -> Unit,
  onPaySupplier: (Long, Double, String, String, String) -> Unit,
  onCancelPurchase: (Long, String) -> Unit
) {
  when {
    showNewPurchase -> {
      BackHandler { onOpenNewPurchase(false) }
      PurchaseEditorScreen(
        bundle = bundle,
        onBack = { onOpenNewPurchase(false) },
        onSavePurchase = onRecordPurchase
      )
    }

    selectedPurchaseId != null -> {
      val purchase = bundle.purchases.find { it.id == selectedPurchaseId }
      if (purchase != null) {
        BackHandler { onOpenPurchaseDetail(null) }
        val lines by observePurchaseLines(purchase.id).collectAsState(initial = emptyList())
        PurchaseDetailScreen(
          purchase = purchase,
          lines = lines,
          onBack = { onOpenPurchaseDetail(null) },
          onPay = { amt, dateBs, method, ref -> onPaySupplier(purchase.id, amt, dateBs, method, ref) },
          onCancel = { reason -> onCancelPurchase(purchase.id, reason) }
        )
      }
    }

    else -> {
      var search by remember { mutableStateOf("") }
      val filtered = remember(bundle.purchases, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) bundle.purchases
        else bundle.purchases.filter {
          it.supplierName.lowercase().contains(q) || it.supplierPan.contains(q) || it.supplierBillNo.lowercase().contains(q)
        }
      }

      Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Purchases", style = MaterialTheme.typography.headlineSmall)
            Text("Bills from your suppliers — they add stock and input VAT credit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Button(onClick = { onOpenNewPurchase(true) }, modifier = Modifier.testTag("record_purchase_btn"), shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Record purchase")
          }
        }

        OutlinedTextField(
          value = search,
          onValueChange = { search = it },
          placeholder = { Text("Search supplier, PAN or bill number...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Filled.ShoppingCart,
            title = "No purchases recorded",
            description = "Record local or import supplier bills to update stock, input VAT and TDS."
          )
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { p ->
              val due = CurrencyUtils.round2((p.totalAmount - p.tdsAmount) - p.paidAmount)
              Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenPurchaseDetail(p.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(p.supplierName, style = MaterialTheme.typography.titleMedium)
                    Text(
                      "${p.dateBs} · Bill ${p.supplierBillNo}${if (p.supplierPan.isNotBlank()) " · PAN ${p.supplierPan}" else ""}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(CurrencyUtils.formatNpr(p.totalAmount, false), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(4.dp))
                    when {
                      p.status == "CANCELLED" -> StatusPill("Cancelled", CrimsonContainer, CrimsonAccent)
                      due > 0.01 -> StatusPill("Due ${CurrencyUtils.formatNpr(due, false)}", AmberContainer, AmberWarning)
                      else -> StatusPill("Paid", EmeraldContainer, EmeraldSuccess)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PurchaseEditorScreen(
  bundle: OrgBundle,
  onBack: () -> Unit,
  onSavePurchase: (Long?, String, String, String, String, String, String, Boolean, String, Double, Double, String, Double, List<BillLineDraft>, String) -> Unit
) {
  val todayBs = remember { BikramSambat.todayBs().toIsoBs() }
  var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
  var supplierName by remember { mutableStateOf("") }
  var supplierPan by remember { mutableStateOf("") }
  var supplierAddress by remember { mutableStateOf("") }
  var supplierBillNo by remember { mutableStateOf("") }
  var dateBs by remember { mutableStateOf(todayBs) }
  var paymentMethod by remember { mutableStateOf("Credit") }
  var isImport by remember { mutableStateOf(false) }
  var customsDeclNo by remember { mutableStateOf("") }
  var customsDutyStr by remember { mutableStateOf("") }
  var exciseDutyStr by remember { mutableStateOf("") }
  var tdsCategory by remember { mutableStateOf("None" to 0.0) }
  var remarks by remember { mutableStateOf("") }

  val lines = remember { mutableStateListOf<BillLineDraft>() }
  var showSupplierPicker by remember { mutableStateOf(false) }
  var showItemPicker by remember { mutableStateOf(false) }

  val taxableAmount = CurrencyUtils.round2(lines.filter { it.vatRate > 0 }.sumOf { it.taxableAmount })
  val nonTaxable = CurrencyUtils.round2(lines.filter { it.vatRate == 0.0 }.sumOf { it.taxableAmount })
  val dutyTotal = if (isImport) CurrencyUtils.round2((customsDutyStr.toDoubleOrNull() ?: 0.0) + (exciseDutyStr.toDoubleOrNull() ?: 0.0)) else 0.0
  val vatAmount = CurrencyUtils.round2(lines.sumOf { it.vatAmount } + if (isImport && lines.any { it.vatRate > 0 }) dutyTotal * 0.13 else 0.0)
  val totalAmount = CurrencyUtils.round2(taxableAmount + nonTaxable + dutyTotal + vatAmount)

  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
      Text("Record purchase", style = MaterialTheme.typography.titleLarge)
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Supplier details", style = MaterialTheme.typography.titleSmall)
          TextButton(onClick = { showSupplierPicker = true }) { Text("Pick saved supplier") }
        }
        OutlinedTextField(value = supplierName, onValueChange = { selectedSupplierId = null; supplierName = it }, label = { Text("Supplier name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("purchase_supplier_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = supplierPan, onValueChange = { supplierPan = it.filter { c -> c.isDigit() }.take(9) }, label = { Text("Supplier PAN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = supplierBillNo, onValueChange = { supplierBillNo = it }, label = { Text("Supplier Bill No *") }, singleLine = true, modifier = Modifier.weight(1f).testTag("purchase_bill_no_input"))
        }
        BsDateInputField(value = dateBs, onValueChange = { dateBs = it }, modifier = Modifier.fillMaxWidth())

        Text("Paid by", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          listOf("Credit", "Cash", "Bank Transfer", "Cheque", "eSewa", "Khalti").forEach { m ->
            FilterChip(selected = paymentMethod == m, onClick = { paymentMethod = m }, label = { Text(if (m == "Credit") "Not paid yet (credit)" else m) })
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isImport, onCheckedChange = { isImport = it })
          Text("Import (customs bill) — adds customs & excise duty")
        }
        if (isImport) {
          OutlinedTextField(value = customsDeclNo, onValueChange = { customsDeclNo = it }, label = { Text("Customs declaration number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = customsDutyStr, onValueChange = { customsDutyStr = it }, label = { Text("Customs duty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = exciseDutyStr, onValueChange = { exciseDutyStr = it }, label = { Text("Excise duty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          }
        }
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Items", style = MaterialTheme.typography.titleMedium)
          Row {
            OutlinedButton(onClick = { showItemPicker = true }) { Text("+ Inventory") }
            TextButton(onClick = { lines += BillLineDraft(description = "", rate = 0.0, vatRate = 13.0) }) { Text("+ Custom") }
          }
        }
        lines.forEachIndexed { idx, line ->
          Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp)) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = line.description, onValueChange = { lines[idx] = line.copy(description = it) }, label = { Text("Item") }, singleLine = true, modifier = Modifier.weight(1f))
                IconButton(onClick = { lines.removeAt(idx) }) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CrimsonAccent) }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = if (line.quantity == 0.0) "" else line.quantity.toString(), onValueChange = { lines[idx] = line.copy(quantity = it.toDoubleOrNull() ?: 0.0) }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = if (line.rate == 0.0) "" else line.rate.toString(), onValueChange = { lines[idx] = line.copy(rate = it.toDoubleOrNull() ?: 0.0) }, label = { Text("Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.2f))
                FilterChip(selected = line.vatRate > 0, onClick = { lines[idx] = line.copy(vatRate = if (line.vatRate > 0) 0.0 else 13.0) }, label = { Text(if (line.vatRate > 0) "13%" else "0%") })
              }
            }
          }
        }

        Text("Tax withheld at source (TDS)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          listOf(
            "None" to 0.0,
            "Services (15%)" to 15.0,
            "Services VAT-bill (1.5%)" to 1.5,
            "Rent (10%)" to 10.0,
            "Contracts (1.5%)" to 1.5
          ).forEach { pair ->
            FilterChip(selected = tdsCategory.first == pair.first, onClick = { tdsCategory = pair }, label = { Text(pair.first) })
          }
        }

        OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Total (incl. VAT)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(CurrencyUtils.formatNpr(totalAmount), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
      }
    }

    Button(
      onClick = {
        onSavePurchase(
          selectedSupplierId, supplierName, supplierPan, supplierAddress, supplierBillNo,
          dateBs, paymentMethod, isImport, customsDeclNo,
          customsDutyStr.toDoubleOrNull() ?: 0.0,
          exciseDutyStr.toDoubleOrNull() ?: 0.0,
          tdsCategory.first, tdsCategory.second, lines.toList(), remarks
        )
      },
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_purchase_btn"),
      shape = RoundedCornerShape(10.dp)
    ) { Text("Save purchase · ${CurrencyUtils.formatNpr(totalAmount)}") }
  }

  if (showSupplierPicker) {
    AlertDialog(
      onDismissRequest = { showSupplierPicker = false },
      title = { Text("Select supplier") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          bundle.parties.filter { it.type != "CUSTOMER" }.forEach { p ->
            Surface(
              modifier = Modifier.fillMaxWidth().clickable {
                selectedSupplierId = p.id
                supplierName = p.name
                supplierPan = p.pan
                supplierAddress = p.address
                showSupplierPicker = false
              },
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall)
                Text("PAN: ${p.pan.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showSupplierPicker = false }) { Text("Close") } }
    )
  }

  if (showItemPicker) {
    AlertDialog(
      onDismissRequest = { showItemPicker = false },
      title = { Text("Add item") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          bundle.items.forEach { item ->
            Surface(
              modifier = Modifier.fillMaxWidth().clickable {
                lines += BillLineDraft(
                  itemId = item.id,
                  description = item.name,
                  unit = item.unit,
                  quantity = 1.0,
                  rate = item.purchasePrice,
                  vatRate = if (item.vatApplicable) 13.0 else 0.0
                )
                showItemPicker = false
              },
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant
            ) {
              Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.name, modifier = Modifier.weight(1f))
                Text(CurrencyUtils.formatNpr(item.purchasePrice), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showItemPicker = false }) { Text("Close") } }
    )
  }
}

@Composable
private fun PurchaseDetailScreen(
  purchase: PurchaseEntity,
  lines: List<PurchaseLineEntity>,
  onBack: () -> Unit,
  onPay: (Double, String, String, String) -> Unit,
  onCancel: (String) -> Unit
) {
  val remainingDue = CurrencyUtils.round2((purchase.totalAmount - purchase.tdsAmount) - purchase.paidAmount)
  var showPayDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
      Text("Purchase ${purchase.supplierBillNo}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
      if (purchase.status == "ACTIVE" && remainingDue > 0.01) {
        StatusPill("${CurrencyUtils.formatNpr(remainingDue)} to pay", AmberContainer, AmberWarning)
      }
    }

    if (purchase.status == "ACTIVE") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (remainingDue > 0.01) {
          Button(onClick = { showPayDialog = true }) {
            Icon(Icons.Filled.Payments, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Record payment")
          }
        }
        OutlinedButton(onClick = { showCancelDialog = true }, colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent)) {
          Icon(Icons.Filled.Cancel, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Cancel purchase")
        }
      }
    } else {
      Surface(color = CrimsonContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Cancelled: ${purchase.cancelledReason.orEmpty()}", color = CrimsonAccent, modifier = Modifier.padding(12.dp))
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(purchase.supplierName, style = MaterialTheme.typography.titleMedium)
        Text("PAN ${purchase.supplierPan.ifBlank { "-" }} · Date ${purchase.dateBs} · Payment: ${purchase.paymentMethod}", style = MaterialTheme.typography.bodySmall)
        if (purchase.isImport) {
          Text("Import Decl: ${purchase.customsDeclarationNo} · Customs ${CurrencyUtils.formatNpr(purchase.customsDuty)}", style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        lines.forEach { l ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${l.description} (${l.quantity} ${l.unit} × ${l.rate})", modifier = Modifier.weight(1f))
            Text(CurrencyUtils.formatNpr(l.lineTotal, false), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
          }
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Total", fontWeight = FontWeight.Bold)
          Text(CurrencyUtils.formatNpr(purchase.totalAmount), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
        }
        if (purchase.tdsAmount > 0) {
          Text("TDS Withheld (${purchase.tdsCategory}): ${CurrencyUtils.formatNpr(purchase.tdsAmount)}", style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }

  if (showPayDialog) {
    var amt by remember { mutableStateOf(remainingDue.toString()) }
    var dateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var method by remember { mutableStateOf("Bank Transfer") }
    var ref by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPayDialog = false },
      title = { Text("Record supplier payment") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it })
          OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Method") }, singleLine = true)
          OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Reference") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = { onPay(amt.toDoubleOrNull() ?: 0.0, dateBs, method, ref); showPayDialog = false }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text("Cancel") } }
    )
  }

  if (showCancelDialog) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Cancel purchase") },
      text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason (mandatory) *") }) },
      confirmButton = {
        Button(onClick = { onCancel(reason); showCancelDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)) { Text("Cancel purchase") }
      },
      dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("Go back") } }
    )
  }
}
