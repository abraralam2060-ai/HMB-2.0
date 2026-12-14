package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.local.BillEntity
import com.example.data.local.BillLineEntity
import com.example.data.local.PaymentEntity
import com.example.data.repository.BillLineDraft
import com.example.ui.OrgBundle
import com.example.ui.components.BsDateInputField
import com.example.ui.components.QrCodePreview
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

@Composable
fun BillEditorScreen(
  bundle: OrgBundle,
  draftBill: BillEntity?,
  draftLines: List<BillLineEntity>,
  noteType: String?,
  originalBill: BillEntity?,
  originalLines: List<BillLineEntity>,
  onBack: () -> Unit,
  onSaveOrIssue: (
    existingDraftId: Long?,
    issueNow: Boolean,
    billType: String,
    partyId: Long?,
    buyerName: String,
    buyerPan: String,
    buyerAddress: String,
    dateBs: String,
    paymentMethod: String,
    lines: List<BillLineDraft>,
    notes: String,
    originalBillId: Long?,
    originalBillNumber: String?
  ) -> Unit,
  onDiscardDraft: (BillEntity) -> Unit
) {
  val org = bundle.organization
  val isVatOrg = org?.isVatRegistered ?: true
  val todayBs = remember { BikramSambat.todayBs().toIsoBs() }

  var billType by remember {
    mutableStateOf(
      when {
        noteType != null -> noteType
        draftBill != null -> draftBill.billType
        !isVatOrg -> "PAN_INVOICE"
        else -> "TAX_INVOICE"
      }
    )
  }
  var selectedPartyId by remember { mutableStateOf(originalBill?.partyId ?: draftBill?.partyId) }
  var buyerName by remember { mutableStateOf(originalBill?.buyerName ?: draftBill?.buyerName ?: "") }
  var buyerPan by remember { mutableStateOf(originalBill?.buyerPan ?: draftBill?.buyerPan ?: "") }
  var buyerAddress by remember { mutableStateOf(originalBill?.buyerAddress ?: draftBill?.buyerAddress ?: "") }
  var dateBs by remember { mutableStateOf(draftBill?.dateBs ?: todayBs) }
  var paymentMethod by remember { mutableStateOf(originalBill?.paymentMethod ?: draftBill?.paymentMethod ?: "Cash") }
  var notes by remember { mutableStateOf(draftBill?.notes ?: "") }

  val lines = remember {
    mutableStateListOf<BillLineDraft>().apply {
      val seed = when {
        draftLines.isNotEmpty() -> draftLines
        originalLines.isNotEmpty() -> originalLines
        else -> emptyList()
      }
      if (seed.isNotEmpty()) {
        seed.forEach { l ->
          add(
            BillLineDraft(
              itemId = l.itemId,
              description = l.description,
              hsCode = l.hsCode,
              unit = l.unit,
              quantity = l.quantity,
              rate = l.rate,
              discountPercent = l.discountPercent,
              vatRate = l.vatRate
            )
          )
        }
      }
    }
  }

  var showPartyPicker by remember { mutableStateOf(false) }
  var showItemPicker by remember { mutableStateOf(false) }

  val subtotal = CurrencyUtils.round2(lines.sumOf { it.grossAmount })
  val discountTotal = CurrencyUtils.round2(lines.sumOf { it.discountAmount })
  val taxableAmount = CurrencyUtils.round2(lines.filter { it.vatRate > 0 }.sumOf { it.taxableAmount })
  val nonTaxable = CurrencyUtils.round2(lines.filter { it.vatRate == 0.0 }.sumOf { it.taxableAmount })
  val vatAmount = if (isVatOrg) CurrencyUtils.round2(lines.sumOf { it.vatAmount }) else 0.0
  val totalAmount = CurrencyUtils.round2(taxableAmount + nonTaxable + vatAmount)

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = when (noteType) {
            "CREDIT_NOTE" -> "Credit Note against ${originalBill?.billNumber.orEmpty()}"
            "DEBIT_NOTE" -> "Debit Note against ${originalBill?.billNumber.orEmpty()}"
            else -> if (draftBill != null) "Edit Draft #${draftBill.id}" else "New bill — not issued yet"
          },
          style = MaterialTheme.typography.titleLarge
        )
        Text("Once issued, a bill gets its sequential number and cannot be edited (IRD rule).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (draftBill != null) {
        TextButton(onClick = { onDiscardDraft(draftBill) }) {
          Text("Discard", color = CrimsonAccent)
        }
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Bill Type Selector (if not Credit/Debit note)
        if (noteType == null && isVatOrg) {
          Text("Bill type", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = billType == "TAX_INVOICE", onClick = { billType = "TAX_INVOICE" }, label = { Text("Tax invoice") })
            FilterChip(selected = billType == "ABBREVIATED_TAX_INVOICE", onClick = { billType = "ABBREVIATED_TAX_INVOICE" }, label = { Text("Abbreviated (≤10k)") })
          }
        }

        // Billed To
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Billed to", style = MaterialTheme.typography.labelLarge)
          if (noteType == null) {
            TextButton(onClick = { showPartyPicker = true }, modifier = Modifier.testTag("pick_customer_btn")) {
              Text("Pick saved customer")
            }
          }
        }
        OutlinedTextField(
          value = buyerName,
          onValueChange = {
            selectedPartyId = null
            buyerName = it
          },
          label = { Text("Customer name *") },
          enabled = noteType == null,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("bill_buyer_name_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = buyerPan,
            onValueChange = { input ->
              selectedPartyId = null
              buyerPan = input.filter { it.isDigit() }.take(9)
            },
            label = { Text("PAN (optional)") },
            enabled = noteType == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("bill_buyer_pan_input")
          )
          OutlinedTextField(
            value = buyerAddress,
            onValueChange = {
              selectedPartyId = null
              buyerAddress = it
            },
            label = { Text("Address") },
            enabled = noteType == null,
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        BsDateInputField(
          value = dateBs,
          onValueChange = { dateBs = it },
          modifier = Modifier.fillMaxWidth().testTag("bill_date_bs_input")
        )

        Text("Payment method", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          listOf("Cash", "Bank Transfer", "Cheque", "eSewa", "Khalti", "ConnectIPS", "Credit").forEach { m ->
            FilterChip(selected = paymentMethod == m, onClick = { paymentMethod = m }, label = { Text(m) })
          }
        }
      }
    }

    // Lines
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Items & lines", style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { showItemPicker = true }, modifier = Modifier.testTag("bill_pick_item_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("From inventory")
            }
            TextButton(onClick = {
              lines += BillLineDraft(description = "", rate = 0.0, vatRate = if (isVatOrg) 13.0 else 0.0)
            }) {
              Text("+ Custom")
            }
          }
        }

        if (lines.isEmpty()) {
          Text("No lines added yet. Tap From inventory or + Custom.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          lines.forEachIndexed { idx, line ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp)) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = line.description,
                    onValueChange = { lines[idx] = line.copy(description = it) },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                  )
                  IconButton(onClick = { lines.removeAt(idx) }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove line", tint = CrimsonAccent)
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = if (line.quantity == 0.0) "" else line.quantity.toString(),
                    onValueChange = { lines[idx] = line.copy(quantity = it.toDoubleOrNull() ?: 0.0) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                  )
                  OutlinedTextField(
                    value = if (line.rate == 0.0) "" else line.rate.toString(),
                    onValueChange = { lines[idx] = line.copy(rate = it.toDoubleOrNull() ?: 0.0) },
                    label = { Text("Rate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                  )
                  OutlinedTextField(
                    value = if (line.discountPercent == 0.0) "" else line.discountPercent.toString(),
                    onValueChange = { lines[idx] = line.copy(discountPercent = (it.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)) },
                    label = { Text("Disc %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                  )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  if (isVatOrg) {
                    FilterChip(
                      selected = line.vatRate > 0.0,
                      onClick = { lines[idx] = line.copy(vatRate = if (line.vatRate > 0.0) 0.0 else 13.0) },
                      label = { Text(if (line.vatRate > 0.0) "VAT 13%" else "VAT Exempt") }
                    )
                  } else {
                    Text("No VAT (PAN-only)", style = MaterialTheme.typography.bodySmall)
                  }
                  Text(
                    "Line: ${CurrencyUtils.formatNpr(line.lineTotal)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                  )
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(if (noteType != null) "Reason for ${noteType.replace("_", " ").lowercase()} *" else "Notes (printed on bill)") },
          modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()
        SummaryLine("Subtotal", CurrencyUtils.formatNpr(subtotal))
        if (discountTotal > 0) SummaryLine("Discount", "- ${CurrencyUtils.formatNpr(discountTotal)}")
        if (isVatOrg) {
          SummaryLine("Taxable amount", CurrencyUtils.formatNpr(taxableAmount))
          SummaryLine("VAT 13%", CurrencyUtils.formatNpr(vatAmount))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(CurrencyUtils.formatNpr(totalAmount), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(
        onClick = {
          onSaveOrIssue(
            draftBill?.id, false, billType, selectedPartyId, buyerName, buyerPan, buyerAddress,
            dateBs, paymentMethod, lines.toList(), notes, originalBill?.id, originalBill?.billNumber
          )
        },
        modifier = Modifier.weight(1f).height(50.dp).testTag("save_draft_btn"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Text("Save as draft")
      }
      Button(
        onClick = {
          onSaveOrIssue(
            draftBill?.id, true, billType, selectedPartyId, buyerName, buyerPan, buyerAddress,
            dateBs, paymentMethod, lines.toList(), notes, originalBill?.id, originalBill?.billNumber
          )
        },
        modifier = Modifier.weight(1.4f).height(50.dp).testTag("issue_bill_btn"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Text("Issue & print · ${CurrencyUtils.formatNpr(totalAmount)}")
      }
    }
  }

  if (showPartyPicker) {
    AlertDialog(
      onDismissRequest = { showPartyPicker = false },
      title = { Text("Select customer") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          val customers = bundle.parties.filter { it.type != "SUPPLIER" }
          if (customers.isEmpty()) {
            Text("No saved customers yet. Type a new name directly or add in Parties.")
          } else {
            customers.forEach { p ->
              Surface(
                modifier = Modifier.fillMaxWidth().clickable {
                  selectedPartyId = p.id
                  buyerName = p.name
                  buyerPan = p.pan
                  buyerAddress = p.address
                  showPartyPicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(p.name, style = MaterialTheme.typography.titleSmall)
                  Text("PAN: ${p.pan.ifBlank { "-" }} · ${p.address.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showPartyPicker = false }) { Text("Close") } }
    )
  }

  if (showItemPicker) {
    AlertDialog(
      onDismissRequest = { showItemPicker = false },
      title = { Text("Add item from inventory") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          if (bundle.items.isEmpty()) {
            Text("No inventory items yet. Use + Custom or add items in Inventory.")
          } else {
            bundle.items.forEach { item ->
              Surface(
                modifier = Modifier.fillMaxWidth().clickable {
                  lines += BillLineDraft(
                    itemId = item.id,
                    description = item.name,
                    hsCode = item.hsCode,
                    unit = item.unit,
                    quantity = 1.0,
                    rate = item.salePrice,
                    vatRate = if (isVatOrg && item.vatApplicable) 13.0 else 0.0,
                    isService = item.isService
                  )
                  showItemPicker = false
                },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    Text(if (item.isService) "Service" else "In stock: ${item.currentStock} ${item.unit}", style = MaterialTheme.typography.bodySmall)
                  }
                  Text(CurrencyUtils.formatNpr(item.salePrice), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                }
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
fun BillDetailScreen(
  bundle: OrgBundle,
  bill: BillEntity,
  lines: List<BillLineEntity>,
  payments: List<PaymentEntity>,
  onBack: () -> Unit,
  onPrint: (Boolean) -> Unit,
  onCancelBill: (String) -> Unit,
  onReceivePayment: (Double, Double, String, String, String) -> Unit,
  onCreateNote: (String) -> Unit
) {
  val org = bundle.organization
  val remainingDue = CurrencyUtils.round2(bill.totalAmount - bill.paidAmount)
  var showCancelDialog by remember { mutableStateOf(false) }
  var showPaymentDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
      Text("All bills", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
      if (bill.status == "ISSUED" && remainingDue > 0.01 && bill.billType != "CREDIT_NOTE") {
        StatusPill("${CurrencyUtils.formatNpr(remainingDue)} due", AmberContainer, AmberWarning)
      }
    }

    // Action Bar
    if (bill.status == "ISSUED") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        Button(onClick = { onPrint(false) }, modifier = Modifier.testTag("print_bill_btn")) {
          Icon(Icons.Filled.Print, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (bill.printCount == 0) "Print bill" else "Reprint (copy)")
        }
        OutlinedButton(onClick = { onPrint(true) }, modifier = Modifier.testTag("print_thermal_btn")) {
          Icon(Icons.Filled.Receipt, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("80mm Receipt")
        }
        if (remainingDue > 0.01 && bill.billType != "CREDIT_NOTE") {
          OutlinedButton(onClick = { showPaymentDialog = true }, modifier = Modifier.testTag("receive_payment_btn")) {
            Icon(Icons.Filled.Payments, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Receive payment")
          }
        }
        if (bill.billType !in listOf("CREDIT_NOTE", "DEBIT_NOTE")) {
          OutlinedButton(onClick = { onCreateNote("CREDIT_NOTE") }) { Text("Credit note") }
          OutlinedButton(onClick = { onCreateNote("DEBIT_NOTE") }) { Text("Debit note") }
        }
        OutlinedButton(
          onClick = { showCancelDialog = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
          modifier = Modifier.testTag("cancel_bill_btn")
        ) {
          Icon(Icons.Filled.Cancel, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Cancel")
        }
      }
    }

    if (bill.status == "CANCELLED") {
      Surface(color = CrimsonContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Cancelled on ${BikramSambat.formatDateTime(bill.cancelledAtMillis ?: 0L)} by ${bill.cancelledBy ?: "owner"}: ${bill.cancelledReason.orEmpty()}",
          color = CrimsonAccent,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(12.dp)
        )
      }
    }

    // Schedule 6 Invoice Sheet Preview
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Column(modifier = Modifier.weight(1f)) {
            Text(org?.businessName.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (!org?.address.isNullOrBlank()) Text(org?.address.orEmpty(), style = MaterialTheme.typography.bodySmall)
            if (!org?.phone.isNullOrBlank()) Text("Phone: ${org?.phone.orEmpty()}", style = MaterialTheme.typography.bodySmall)
            Text("${if (org?.isVatRegistered == true) "VAT No." else "PAN No."} ${org?.panVatNumber.orEmpty()}", style = MaterialTheme.typography.bodySmall)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(bill.billType.replace("_", " "), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("${bill.billNumber}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
            Text("FY ${bill.fiscalYear.replace("-", "/")}", style = MaterialTheme.typography.bodySmall)
          }
        }

        if (bill.printCount > 1) {
          Surface(color = CrimsonContainer, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              "Copy of Original – ${bill.printCount - 1}",
              color = CrimsonAccent,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(8.dp)
            )
          }
        }

        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Column(modifier = Modifier.weight(1f)) {
            Text("BILLED TO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(bill.buyerName, style = MaterialTheme.typography.titleSmall)
            if (bill.buyerPan.isNotBlank()) Text("PAN ${bill.buyerPan}", style = MaterialTheme.typography.bodySmall)
            if (bill.buyerAddress.isNotBlank()) Text(bill.buyerAddress, style = MaterialTheme.typography.bodySmall)
            if (!bill.originalBillNumber.isNullOrBlank()) Text("Against ${bill.originalBillNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("DATE: ${BikramSambat.parseIsoBs(bill.dateBs)?.toDisplayBs() ?: bill.dateBs}", style = MaterialTheme.typography.bodySmall)
            Text("AD ${bill.dateAd}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("PAYMENT: ${bill.paymentMethod}", style = MaterialTheme.typography.bodySmall)
            Text("ISSUED BY: ${bill.issuedBy}", style = MaterialTheme.typography.bodySmall)
            Text("PRINTED: ${bill.printCount} time(s)", style = MaterialTheme.typography.bodySmall)
          }
        }

        HorizontalDivider()
        lines.forEachIndexed { idx, line ->
          Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${idx + 1}. ${line.description}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "${line.quantity} ${line.unit} × ${CurrencyUtils.formatNpr(line.rate, false)} (VAT ${line.vatRate.toInt()}%)",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Text(CurrencyUtils.formatNpr(line.lineTotal, false), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
          }
        }

        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
          Column(modifier = Modifier.weight(1f)) {
            val qrPayload = "${org?.panVatNumber.orEmpty()}|${bill.billNumber}|${bill.dateBs}|${bill.taxableAmount}|${bill.vatAmount}|${bill.totalAmount}"
            QrCodePreview(payload = qrPayload, sizeDp = 84)
            Spacer(Modifier.height(6.dp))
            Text("In words: ${CurrencyUtils.amountInWords(bill.totalAmount)}", style = MaterialTheme.typography.bodySmall)
          }
          Column(modifier = Modifier.width(170.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SummaryLine("Subtotal", CurrencyUtils.formatNpr(bill.subtotal, false))
            if (bill.discountTotal > 0) SummaryLine("Discount", CurrencyUtils.formatNpr(bill.discountTotal, false))
            SummaryLine("Taxable", CurrencyUtils.formatNpr(bill.taxableAmount, false))
            SummaryLine("VAT 13%", CurrencyUtils.formatNpr(bill.vatAmount, false))
            HorizontalDivider()
            SummaryLine("Total", CurrencyUtils.formatNpr(bill.totalAmount))
          }
        }

        if (payments.isNotEmpty()) {
          HorizontalDivider()
          Text("PAYMENTS RECEIVED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          payments.forEach { p ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${p.dateBs} · ${p.method} ${if (p.reference.isNotBlank()) "· ${p.reference}" else ""}", style = MaterialTheme.typography.bodySmall)
              Text(CurrencyUtils.formatNpr(p.amount), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
            }
          }
        }

        HorizontalDivider()
        Text(
          text = when {
            org?.cbmsEnabled != true -> "IRD CBMS: Not enabled (enable in Settings -> IRD CBMS if required)."
            bill.cbmsSynced -> "IRD CBMS: Synced (${if (bill.cbmsRealTime) "real-time" else "batch"})."
            else -> "IRD CBMS: Queued — ${bill.cbmsStatusMessage.ifBlank { "waiting to sync" }}"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }

  if (showCancelDialog) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Cancel ${bill.billNumber}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("The bill number stays used and the bill stays on record as cancelled (IRD rule). Stock, sales, VAT and payments are reversed.", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason (mandatory) *") },
            modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCancelBill(reason)
            showCancelDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
          modifier = Modifier.testTag("confirm_cancel_bill_btn")
        ) { Text("Cancel bill") }
      },
      dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("Go back") } }
    )
  }

  if (showPaymentDialog) {
    var amountStr by remember { mutableStateOf(remainingDue.toString()) }
    var tdsStr by remember { mutableStateOf("0") }
    var dateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var method by remember { mutableStateOf("eSewa") }
    var reference by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showPaymentDialog = false },
      title = { Text("Receive payment") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = tdsStr, onValueChange = { tdsStr = it }, label = { Text("TDS deducted by customer (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Cash", "eSewa", "Khalti", "ConnectIPS", "Bank Transfer", "Cheque").forEach { m ->
              FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
            }
          }
          OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Reference (e.g. eSewa ID / Cheque No)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          onReceivePayment(amountStr.toDoubleOrNull() ?: 0.0, tdsStr.toDoubleOrNull() ?: 0.0, dateBs, method, reference)
          showPaymentDialog = false
        }) { Text("Save payment") }
      },
      dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") } }
    )
  }
}

@Composable
private fun SummaryLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Medium))
  }
}
