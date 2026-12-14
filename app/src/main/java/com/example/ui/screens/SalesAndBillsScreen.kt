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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BillEntity
import com.example.data.repository.BillLineDraft
import com.example.ui.OrgBundle
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MonoFontFamily
import com.example.util.CurrencyUtils

@Composable
fun SalesAndBillsScreen(
  bundle: OrgBundle,
  showNewBillEditor: Boolean,
  editingDraftBillId: Long?,
  noteCreationContext: Pair<Long, String>?,
  selectedBillIdForDetail: Long?,
  onOpenNewBill: () -> Unit,
  onOpenDraftEditor: (Long) -> Unit,
  onCloseEditor: () -> Unit,
  onOpenBillDetail: (Long?) -> Unit,
  onSaveOrIssueBill: (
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
  onDiscardDraft: (BillEntity) -> Unit,
  onPrintBill: (Long, Boolean) -> Unit,
  onCancelBill: (Long, String) -> Unit,
  onReceivePayment: (Long, Double, Double, String, String, String) -> Unit,
  onOpenCreditOrDebitNote: (Long, String) -> Unit
) {
  when {
    showNewBillEditor -> {
      BackHandler { onCloseEditor() }
      val draftBill = editingDraftBillId?.let { id -> bundle.bills.find { it.id == id } }
      val draftLines = editingDraftBillId?.let { id -> bundle.billLines.filter { it.billId == id } } ?: emptyList()
      val originalBill = noteCreationContext?.first?.let { id -> bundle.bills.find { it.id == id } }
      val originalLines = noteCreationContext?.first?.let { id -> bundle.billLines.filter { it.billId == id } } ?: emptyList()

      BillEditorScreen(
        bundle = bundle,
        draftBill = draftBill,
        draftLines = draftLines,
        noteType = noteCreationContext?.second,
        originalBill = originalBill,
        originalLines = originalLines,
        onBack = onCloseEditor,
        onSaveOrIssue = onSaveOrIssueBill,
        onDiscardDraft = onDiscardDraft
      )
    }

    selectedBillIdForDetail != null -> {
      val bill = bundle.bills.find { it.id == selectedBillIdForDetail }
      if (bill != null) {
        BackHandler { onOpenBillDetail(null) }
        BillDetailScreen(
          bundle = bundle,
          bill = bill,
          lines = bundle.billLines.filter { it.billId == bill.id },
          payments = bundle.payments.filter { it.billId == bill.id },
          onBack = { onOpenBillDetail(null) },
          onPrint = { thermal -> onPrintBill(bill.id, thermal) },
          onCancelBill = { reason -> onCancelBill(bill.id, reason) },
          onReceivePayment = { amount, tds, dateBs, method, ref ->
            onReceivePayment(bill.id, amount, tds, dateBs, method, ref)
          },
          onCreateNote = { type -> onOpenCreditOrDebitNote(bill.id, type) }
        )
      }
    }

    else -> {
      var search by remember { mutableStateOf("") }
      var typeFilter by remember { mutableStateOf("ALL") }
      var statusFilter by remember { mutableStateOf("ALL") }

      val filtered = remember(bundle.bills, search, typeFilter, statusFilter) {
        val q = search.trim().lowercase()
        bundle.bills.filter { b ->
          val mSearch = q.isEmpty() || b.billNumber.lowercase().contains(q) || b.buyerName.lowercase().contains(q) || b.buyerPan.contains(q)
          val mType = typeFilter == "ALL" || b.billType == typeFilter
          val mStatus = when (statusFilter) {
            "ALL" -> true
            "DUE" -> b.status == "ISSUED" && (b.totalAmount - b.paidAmount > 0.01)
            else -> b.status == statusFilter
          }
          mSearch && mType && mStatus
        }
      }

      Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text("Sales & Bills", style = MaterialTheme.typography.headlineSmall)
            Text("${bundle.bills.size} bill(s) recorded", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Button(
            onClick = onOpenNewBill,
            modifier = Modifier.testTag("sales_new_bill_btn"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("New bill")
          }
        }

        OutlinedTextField(
          value = search,
          onValueChange = { search = it },
          placeholder = { Text("Search bill number, customer or PAN...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          listOf(
            "ALL" to "All types",
            "TAX_INVOICE" to "Tax Invoice",
            "ABBREVIATED_TAX_INVOICE" to "Abbreviated",
            "PAN_INVOICE" to "PAN Bill",
            "CREDIT_NOTE" to "Credit Note",
            "DEBIT_NOTE" to "Debit Note"
          ).forEach { (k, lbl) ->
            FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(lbl) })
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          listOf(
            "ALL" to "Any status",
            "ISSUED" to "Issued",
            "DUE" to "Due",
            "DRAFT" to "Draft",
            "CANCELLED" to "Cancelled"
          ).forEach { (k, lbl) ->
            FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
          }
        }

        if (filtered.isEmpty()) {
          EmptyStateCard(
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            title = "No matching bills",
            description = "Tap + New bill to create a draft or issue a sequential IRD-compliant invoice."
          )
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { bill ->
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    if (bill.status == "DRAFT") onOpenDraftEditor(bill.id) else onOpenBillDetail(bill.id)
                  }
                  .testTag("bill_row_${bill.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (bill.status == "DRAFT") "Draft #${bill.id}" else bill.billNumber,
                      style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    )
                    Text(
                      text = "${bill.billType.replace("_", " ")} · ${bill.dateBs}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                      text = "${bill.buyerName}${if (bill.buyerPan.isNotBlank()) " · PAN ${bill.buyerPan}" else ""}",
                      style = MaterialTheme.typography.bodyMedium
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    val displayTotal = if (bill.billType == "CREDIT_NOTE") -bill.totalAmount else bill.totalAmount
                    Text(
                      CurrencyUtils.formatNpr(displayTotal, false),
                      style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(4.dp))
                    BillStatusBadge(bill.status, bill.totalAmount, bill.paidAmount)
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
