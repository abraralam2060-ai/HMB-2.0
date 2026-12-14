package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PartyEntity
import com.example.ui.OrgBundle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltOnLight
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.CurrencyUtils
import com.example.util.PrintAndExportUtils

private data class StatementRow(
  val dateBs: String,
  val particulars: String,
  val debit: Double,
  val credit: Double,
  val balance: Double
)

@Composable
fun PartiesScreen(
  bundle: OrgBundle,
  selectedPartyId: Long?,
  onOpenPartyStatement: (Long?) -> Unit,
  onSaveParty: (Long?, String, String, String, String, String, String, Double) -> Unit,
  onRemoveParty: (PartyEntity) -> Unit,
  onNewBillForParty: () -> Unit,
  onShowMessage: (String) -> Unit
) {
  var showEditDialog by remember { mutableStateOf<PartyEntity?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }

  if (selectedPartyId != null) {
    val party = bundle.allParties.find { it.id == selectedPartyId }
    if (party != null) {
      BackHandler { onOpenPartyStatement(null) }
      PartyStatementScreen(
        bundle = bundle,
        party = party,
        onBack = { onOpenPartyStatement(null) },
        onEdit = { showEditDialog = party },
        onRemove = { onRemoveParty(party) },
        onNewBill = onNewBillForParty,
        onShowMessage = onShowMessage
      )
    }
  } else {
    var search by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("ALL") }

    val filtered = remember(bundle.parties, search, filterType) {
      val q = search.trim().lowercase()
      bundle.parties.filter { p ->
        val matchesType = filterType == "ALL" || p.type == filterType || p.type == "BOTH"
        val matchesQuery = q.isEmpty() || p.name.lowercase().contains(q) || p.pan.contains(q) || p.phone.contains(q)
        matchesType && matchesQuery
      }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
          Text("Parties", style = MaterialTheme.typography.headlineSmall)
          Text("Customers you sell to and suppliers you buy from", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("add_party_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Add party")
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = search,
          onValueChange = { search = it },
          placeholder = { Text("Search name, PAN or phone...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "All parties", "CUSTOMER" to "Customers", "SUPPLIER" to "Suppliers").forEach { (key, label) ->
          FilterChip(selected = filterType == key, onClick = { filterType = key }, label = { Text(label) })
        }
      }

      if (filtered.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Filled.Groups,
          title = "No parties yet",
          description = "Add customers and suppliers with their 9-digit PAN to track balances and IRD sales/purchase books."
        )
      } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(filtered, key = { it.id }) { party ->
            val netBalance = computePartyBalance(bundle, party)
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenPartyStatement(party.id) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(12.dp)
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(party.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    buildString {
                      append(party.type.lowercase().replaceFirstChar { it.uppercase() })
                      if (party.pan.isNotBlank()) append(" · PAN ${party.pan}")
                      if (party.phone.isNotBlank()) append(" · ${party.phone}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    CurrencyUtils.formatNpr(kotlin.math.abs(netBalance), false),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                  )
                  Spacer(Modifier.height(2.dp))
                  when {
                    netBalance > 0.01 -> StatusPill("owes you", EmeraldContainer, EmeraldSuccess)
                    netBalance < -0.01 -> StatusPill("you owe", CrimsonContainer, CrimsonAccent)
                    else -> StatusPill("settled", CobaltLight, CobaltOnLight)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog || showEditDialog != null) {
    PartyEditorDialog(
      existing = showEditDialog,
      onDismiss = {
        showAddDialog = false
        showEditDialog = null
      },
      onSave = { name, type, pan, phone, email, address, opening ->
        onSaveParty(showEditDialog?.id, name, type, pan, phone, email, address, opening)
        showAddDialog = false
        showEditDialog = null
      }
    )
  }
}

private fun computePartyBalance(bundle: OrgBundle, party: PartyEntity): Double {
  var bal = party.openingBalance
  bundle.bills.filter { it.partyId == party.id && it.status == "ISSUED" }.forEach { b ->
    if (b.billType == "CREDIT_NOTE") bal -= b.totalAmount else bal += b.totalAmount
  }
  bundle.payments.filter { it.partyId == party.id && it.direction == "RECEIVED" }.forEach { p ->
    bal -= (p.amount + p.tdsDeducted)
  }
  bundle.purchases.filter { it.supplierId == party.id && it.status == "ACTIVE" }.forEach { pur ->
    bal -= (pur.totalAmount - pur.tdsAmount)
  }
  bundle.payments.filter { it.partyId == party.id && it.direction == "PAID" }.forEach { p ->
    bal += p.amount
  }
  return CurrencyUtils.round2(bal)
}

@Composable
private fun PartyStatementScreen(
  bundle: OrgBundle,
  party: PartyEntity,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onRemove: () -> Unit,
  onNewBill: () -> Unit,
  onShowMessage: (String) -> Unit
) {
  val context = LocalContext.current
  val rows = remember(bundle, party) {
    val entries = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
    bundle.bills.filter { it.partyId == party.id && it.status == "ISSUED" }.forEach { b ->
      if (b.billType == "CREDIT_NOTE") {
        entries += Triple(b.dateBs, "Credit Note ${b.billNumber}", 0.0 to b.totalAmount)
      } else {
        entries += Triple(b.dateBs, "${b.billType.replace("_", " ")} ${b.billNumber}", b.totalAmount to 0.0)
      }
    }
    bundle.payments.filter { it.partyId == party.id && it.direction == "RECEIVED" }.forEach { p ->
      entries += Triple(p.dateBs, "Payment received (${p.method}) - ${p.billNumber}", 0.0 to (p.amount + p.tdsDeducted))
    }
    bundle.purchases.filter { it.supplierId == party.id && it.status == "ACTIVE" }.forEach { pur ->
      entries += Triple(pur.dateBs, "Purchase bill ${pur.supplierBillNo}", 0.0 to (pur.totalAmount - pur.tdsAmount))
    }
    bundle.payments.filter { it.partyId == party.id && it.direction == "PAID" }.forEach { p ->
      entries += Triple(p.dateBs, "Payment paid (${p.method}) - ${p.billNumber}", p.amount to 0.0)
    }
    var running = party.openingBalance
    val sorted = entries.sortedBy { it.first }
    val out = mutableListOf(StatementRow("-", "Opening balance", if (running > 0) running else 0.0, if (running < 0) -running else 0.0, running))
    sorted.forEach { (d, desc, dc) ->
      running = CurrencyUtils.round2(running + dc.first - dc.second)
      out += StatementRow(d, desc, dc.first, dc.second, running)
    }
    out
  }
  val finalBalance = rows.lastOrNull()?.balance ?: party.openingBalance

  val exportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri: Uri? ->
    if (uri != null) {
      val headers = listOf("Date (BS)", "Particulars", "Debit", "Credit", "Balance")
      val data = rows.map {
        listOf(
          it.dateBs,
          it.particulars,
          CurrencyUtils.formatNpr(it.debit, false),
          CurrencyUtils.formatNpr(it.credit, false),
          CurrencyUtils.formatNpr(it.balance, false)
        )
      }
      val ok = PrintAndExportUtils.exportCsvToUri(context, uri, headers, data)
      onShowMessage(if (ok) "Statement exported as CSV." else "Export failed.")
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(party.name, style = MaterialTheme.typography.headlineSmall)
        Text(
          "PAN ${party.pan.ifBlank { "-" }} · ${party.phone.ifBlank { "-" }} · ${party.address.ifBlank { "-" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      OutlinedButton(onClick = onNewBill) { Text("+ Bill") }
      Spacer(Modifier.width(6.dp))
      IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit party") }
      IconButton(onClick = onRemove) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove party", tint = CrimsonAccent) }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
          CurrencyUtils.formatNpr(kotlin.math.abs(finalBalance)),
          style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
          color = if (finalBalance >= 0) EmeraldSuccess else CrimsonAccent
        )
        Text(
          when {
            finalBalance > 0.01 -> "${party.name} owes you"
            finalBalance < -0.01 -> "You owe ${party.name}"
            else -> "Account settled"
          },
          style = MaterialTheme.typography.bodySmall
        )
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Statement", style = MaterialTheme.typography.titleMedium)
          Row {
            TextButton(onClick = {
              val org = bundle.organization ?: return@TextButton
              val html = PrintAndExportUtils.buildReportHtml(
                org = org,
                reportTitle = "Statement — ${party.name}",
                subtitle = "PAN: ${party.pan.ifBlank { "-" }}",
                headers = listOf("Date (BS)", "Particulars", "Debit", "Credit", "Balance"),
                rows = rows.map {
                  listOf(it.dateBs, it.particulars, CurrencyUtils.formatNpr(it.debit, false), CurrencyUtils.formatNpr(it.credit, false), CurrencyUtils.formatNpr(it.balance, false))
                }
              )
              PrintAndExportUtils.printHtml(context, "Statement_${party.name}", html)
            }) {
              Icon(Icons.Filled.Print, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("Print")
            }
            TextButton(onClick = { exportLauncher.launch("statement_${party.name.replace(" ", "_")}.csv") }) {
              Icon(Icons.Filled.Download, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("Excel")
            }
          }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
        rows.forEach { r ->
          Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1.4f)) {
              Text(r.particulars, style = MaterialTheme.typography.bodyMedium)
              Text(r.dateBs, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
              if (r.debit > 0) Text("Dr ${CurrencyUtils.formatNpr(r.debit, false)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
              if (r.credit > 0) Text("Cr ${CurrencyUtils.formatNpr(r.credit, false)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
              Text("Bal ${CurrencyUtils.formatNpr(r.balance, false)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }
    }
  }
}

@Composable
private fun PartyEditorDialog(
  existing: PartyEntity?,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, String, String, Double) -> Unit
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var type by remember { mutableStateOf(existing?.type ?: "CUSTOMER") }
  var pan by remember { mutableStateOf(existing?.pan ?: "") }
  var phone by remember { mutableStateOf(existing?.phone ?: "") }
  var email by remember { mutableStateOf(existing?.email ?: "") }
  var address by remember { mutableStateOf(existing?.address ?: "") }
  var openingStr by remember { mutableStateOf(if (existing != null && existing.openingBalance != 0.0) existing.openingBalance.toString() else "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add party" else "Edit party") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("party_name_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("CUSTOMER" to "Customer", "SUPPLIER" to "Supplier", "BOTH" to "Both").forEach { (k, lbl) ->
            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(lbl) })
          }
        }
        OutlinedTextField(
          value = pan,
          onValueChange = { pan = it.filter { c -> c.isDigit() }.take(9) },
          label = { Text("PAN (9 digits)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("party_pan_input")
        )
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = openingStr,
          onValueChange = { openingStr = it },
          label = { Text("Opening balance (+ they owe / - you owe)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(name, type, pan, phone, email, address, openingStr.toDoubleOrNull() ?: 0.0) }, modifier = Modifier.testTag("save_party_btn")) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
