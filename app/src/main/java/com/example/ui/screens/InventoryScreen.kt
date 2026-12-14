package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ItemEntity
import com.example.ui.OrgBundle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltOnLight
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.CurrencyUtils

@Composable
fun InventoryScreen(
  bundle: OrgBundle,
  onSaveItem: (Long?, String, String, String, String, Double, Double, Boolean, Double, Double, Boolean) -> Unit,
  onAdjustStock: (ItemEntity, Double, String) -> Unit
) {
  var search by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf("ALL") }
  var showAddDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<ItemEntity?>(null) }
  var adjustingItem by remember { mutableStateOf<ItemEntity?>(null) }
  var historyItem by remember { mutableStateOf<ItemEntity?>(null) }

  val stockValue = remember(bundle.items) {
    bundle.items.filter { !it.isService }.sumOf { it.currentStock * it.purchasePrice }
  }

  val filtered = remember(bundle.items, search, filter) {
    val q = search.trim().lowercase()
    bundle.items.filter { item ->
      val mSearch = q.isEmpty() || item.name.lowercase().contains(q) || item.sku.lowercase().contains(q) || item.hsCode.lowercase().contains(q)
      val mFilter = when (filter) {
        "LOW" -> !item.isService && item.currentStock <= item.lowStockThreshold
        "SERVICE" -> item.isService
        else -> true
      }
      mSearch && mFilter
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Inventory", style = MaterialTheme.typography.headlineSmall)
        Text(
          "${bundle.items.size} item(s) · stock value ${CurrencyUtils.formatNpr(stockValue)} (at purchase price)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Button(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_item_btn"), shape = RoundedCornerShape(10.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text("Add item")
      }
    }

    OutlinedTextField(
      value = search,
      onValueChange = { search = it },
      placeholder = { Text("Search name, SKU/barcode or HS code...") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("ALL" to "All items", "LOW" to "Low stock", "SERVICE" to "Services").forEach { (k, lbl) ->
        FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
      }
    }

    if (filtered.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Filled.Inventory2,
        title = "No items found",
        description = "Add products or services with sale price, purchase price, VAT (13% or exempt) and opening stock."
      )
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(filtered, key = { it.id }) { item ->
          val isLow = !item.isService && item.currentStock <= item.lowStockThreshold
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    buildString {
                      if (item.sku.isNotBlank()) append("${item.sku} · ")
                      append(item.unit)
                      if (item.hsCode.isNotBlank()) append(" · HS ${item.hsCode}")
                      append(if (item.vatApplicable) " · VAT 13%" else " · Exempt")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (item.isService) {
                  StatusPill("Service", CobaltLight, CobaltOnLight)
                } else if (isLow) {
                  StatusPill("Low: ${item.currentStock.toInt()} ${item.unit}", AmberContainer, AmberWarning)
                } else {
                  Text(
                    "${item.currentStock.toInt()} ${item.unit}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                  )
                }
              }

              Spacer(Modifier.height(8.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                  "Sale: ${CurrencyUtils.formatNpr(item.salePrice, false)} · Buy: ${CurrencyUtils.formatNpr(item.purchasePrice, false)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                )
                Row {
                  if (!item.isService) {
                    IconButton(onClick = { historyItem = item }) {
                      Icon(Icons.Filled.History, contentDescription = "Stock history")
                    }
                    IconButton(onClick = { adjustingItem = item }) {
                      Icon(Icons.Filled.Tune, contentDescription = "Adjust stock")
                    }
                  }
                  IconButton(onClick = { editingItem = item }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit item")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog || editingItem != null) {
    ItemEditorDialog(
      existing = editingItem,
      onDismiss = {
        showAddDialog = false
        editingItem = null
      },
      onSave = { name, sku, hs, unit, sale, buy, vat, openStock, lowThresh, isService ->
        onSaveItem(editingItem?.id, name, sku, hs, unit, sale, buy, vat, openStock, lowThresh, isService)
        showAddDialog = false
        editingItem = null
      }
    )
  }

  adjustingItem?.let { item ->
    var deltaStr by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { adjustingItem = null },
      title = { Text("Adjust stock — ${item.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Current stock: ${item.currentStock} ${item.unit}. Use positive (+) to add or negative (-) to deduct.", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = deltaStr,
            onValueChange = { deltaStr = it },
            label = { Text("Quantity change (+/-)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Written reason (mandatory) *") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          onAdjustStock(item, deltaStr.toDoubleOrNull() ?: 0.0, reason)
          adjustingItem = null
        }) { Text("Save adjustment") }
      },
      dismissButton = { TextButton(onClick = { adjustingItem = null }) { Text("Cancel") } }
    )
  }

  historyItem?.let { item ->
    val movements = remember(bundle.stockMovements, item.id) {
      bundle.stockMovements.filter { it.itemId == item.id }
    }
    AlertDialog(
      onDismissRequest = { historyItem = null },
      title = { Text("Stock history — ${item.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          if (movements.isEmpty()) {
            Text("No movements recorded yet.")
          } else {
            movements.forEach { m ->
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${m.movementType} · ${m.referenceNo}", style = MaterialTheme.typography.labelMedium)
                  Text("${m.dateBs} · ${m.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    "${if (m.quantityDelta > 0) "+" else ""}${m.quantityDelta}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = if (m.quantityDelta >= 0) EmeraldSuccess else CrimsonAccent
                  )
                  Text("Bal ${m.balanceAfter}", style = MaterialTheme.typography.bodySmall)
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { historyItem = null }) { Text("Close") } }
    )
  }
}

@Composable
private fun ItemEditorDialog(
  existing: ItemEntity?,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, Double, Double, Boolean, Double, Double, Boolean) -> Unit
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var sku by remember { mutableStateOf(existing?.sku ?: "") }
  var hsCode by remember { mutableStateOf(existing?.hsCode ?: "") }
  var unit by remember { mutableStateOf(existing?.unit ?: "Pcs") }
  var salePrice by remember { mutableStateOf(existing?.salePrice?.toString() ?: "") }
  var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.toString() ?: "") }
  var vatApplicable by remember { mutableStateOf(existing?.vatApplicable ?: true) }
  var openingStock by remember { mutableStateOf(existing?.openingStock?.toString() ?: "0") }
  var lowThreshold by remember { mutableStateOf(existing?.lowStockThreshold?.toString() ?: "5") }
  var isService by remember { mutableStateOf(existing?.isService ?: false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add item" else "Edit item") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("item_name_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU / Barcode") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = hsCode, onValueChange = { hsCode = it }, label = { Text("HS code") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = salePrice, onValueChange = { salePrice = it }, label = { Text("Sale price *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f).testTag("item_sale_price_input"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("Purchase price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          if (existing == null && !isService) {
            OutlinedTextField(value = openingStock, onValueChange = { openingStock = it }, label = { Text("Opening stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          }
        }
        if (!isService) {
          OutlinedTextField(value = lowThreshold, onValueChange = { lowThreshold = it }, label = { Text("Low-stock alert threshold") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = vatApplicable, onCheckedChange = { vatApplicable = it })
          Text("VAT 13% (untick for VAT Exempt)")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isService, onCheckedChange = { isService = it })
          Text("Service (no stock tracking)")
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          name, sku, hsCode, unit,
          salePrice.toDoubleOrNull() ?: 0.0,
          purchasePrice.toDoubleOrNull() ?: 0.0,
          vatApplicable,
          openingStock.toDoubleOrNull() ?: 0.0,
          lowThreshold.toDoubleOrNull() ?: 5.0,
          isService
        )
      }, modifier = Modifier.testTag("save_item_btn")) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
