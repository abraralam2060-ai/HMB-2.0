package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ItemEntity
import com.example.data.local.PartyEntity
import com.example.data.local.PosHoldEntity
import com.example.data.repository.BillLineDraft
import com.example.ui.OrgBundle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltOnLight
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
  bundle: OrgBundle,
  onChargeBill: (
    billType: String,
    partyId: Long?,
    buyerName: String,
    buyerPan: String,
    buyerAddress: String,
    paymentMethod: String,
    lines: List<BillLineDraft>,
    tenderedAmount: Double
  ) -> Unit,
  onHoldSale: (label: String, buyerPartyId: Long?, buyerName: String, buyerPan: String, linesJson: String) -> Unit,
  onRecallHold: (PosHoldEntity) -> Unit
) {
  val isVatOrg = bundle.organization?.isVatRegistered ?: true
  var searchQuery by remember { mutableStateOf("") }
  val cartLines = remember { mutableStateListOf<BillLineDraft>() }
  var selectedParty by remember { mutableStateOf<PartyEntity?>(null) }
  var customBuyerName by remember { mutableStateOf("") }
  var customBuyerPan by remember { mutableStateOf("") }
  var paymentMethod by remember { mutableStateOf("Cash") }
  var cashReceivedText by remember { mutableStateOf("") }

  var showBuyerDialog by remember { mutableStateOf(false) }
  var showHeldDialog by remember { mutableStateOf(false) }

  val filteredItems = remember(bundle.items, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) bundle.items
    else bundle.items.filter {
      it.name.lowercase().contains(q) || it.sku.lowercase().contains(q) || it.hsCode.lowercase().contains(q)
    }
  }

  val taxableTotal = cartLines.filter { it.vatRate > 0.0 }.sumOf { it.taxableAmount }
  val nonTaxableTotal = cartLines.filter { it.vatRate == 0.0 }.sumOf { it.taxableAmount }
  val vatTotal = if (isVatOrg) CurrencyUtils.round2(cartLines.sumOf { it.vatAmount }) else 0.0
  val grandTotal = CurrencyUtils.round2(taxableTotal + nonTaxableTotal + vatTotal)
  val tendered = cashReceivedText.toDoubleOrNull() ?: 0.0
  val changeAmount = if (paymentMethod == "Cash" && tendered >= grandTotal && grandTotal > 0) {
    CurrencyUtils.round2(tendered - grandTotal)
  } else 0.0

  val resolvedBuyerName = selectedParty?.name ?: customBuyerName.ifBlank { "Cash customer" }
  val resolvedBuyerPan = selectedParty?.pan ?: customBuyerPan
  val resolvedBuyerAddress = selectedParty?.address ?: ""

  val effectiveBillType = when {
    !isVatOrg -> "PAN_INVOICE"
    grandTotal > 10_000.0 || resolvedBuyerPan.isNotBlank() -> "TAX_INVOICE"
    else -> "ABBREVIATED_TAX_INVOICE"
  }

  fun addItemToCart(item: ItemEntity) {
    val vatRate = if (isVatOrg && item.vatApplicable) 13.0 else 0.0
    val existingIdx = cartLines.indexOfFirst { it.itemId == item.id }
    if (existingIdx >= 0) {
      val current = cartLines[existingIdx]
      cartLines[existingIdx] = current.copy(quantity = current.quantity + 1.0)
    } else {
      cartLines += BillLineDraft(
        itemId = item.id,
        description = item.name,
        hsCode = item.hsCode,
        unit = item.unit,
        quantity = 1.0,
        rate = item.salePrice,
        discountPercent = 0.0,
        vatRate = vatRate,
        isService = item.isService
      )
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(12.dp)) {
    val wide = maxWidth > 760.dp

    if (wide) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        PosCatalogPane(
          searchQuery = searchQuery,
          onSearchChange = { searchQuery = it },
          heldCount = bundle.posHolds.size,
          onOpenHeld = { showHeldDialog = true },
          items = filteredItems,
          isVatOrg = isVatOrg,
          onItemClick = ::addItemToCart,
          modifier = Modifier.weight(1.4f).fillMaxSize()
        )
        PosCartPane(
          cartLines = cartLines,
          effectiveBillType = effectiveBillType,
          buyerName = resolvedBuyerName,
          buyerPan = resolvedBuyerPan,
          taxableTotal = taxableTotal,
          vatTotal = vatTotal,
          grandTotal = grandTotal,
          isVatOrg = isVatOrg,
          paymentMethod = paymentMethod,
          cashReceivedText = cashReceivedText,
          changeAmount = changeAmount,
          onOpenBuyer = { showBuyerDialog = true },
          onPaymentMethodChange = { paymentMethod = it },
          onCashReceivedChange = { cashReceivedText = it },
          onUpdateQty = { idx, delta ->
            val cur = cartLines[idx]
            val nextQty = cur.quantity + delta
            if (nextQty <= 0.0) cartLines.removeAt(idx) else cartLines[idx] = cur.copy(quantity = nextQty)
          },
          onHold = {
            if (cartLines.isNotEmpty()) {
              val arr = JSONArray()
              cartLines.forEach { l ->
                arr.put(JSONObject().apply {
                  put("itemId", l.itemId ?: -1L)
                  put("description", l.description)
                  put("hsCode", l.hsCode)
                  put("unit", l.unit)
                  put("quantity", l.quantity)
                  put("rate", l.rate)
                  put("vatRate", l.vatRate)
                  put("isService", l.isService)
                })
              }
              onHoldSale(
                "${resolvedBuyerName} · ${CurrencyUtils.formatNpr(grandTotal)}",
                selectedParty?.id,
                resolvedBuyerName,
                resolvedBuyerPan,
                arr.toString()
              )
              cartLines.clear()
              selectedParty = null
              customBuyerName = ""
              customBuyerPan = ""
              cashReceivedText = ""
            }
          },
          onCharge = {
            if (cartLines.isNotEmpty()) {
              onChargeBill(
                effectiveBillType,
                selectedParty?.id,
                resolvedBuyerName,
                resolvedBuyerPan,
                resolvedBuyerAddress,
                paymentMethod,
                cartLines.toList(),
                tendered
              )
              cartLines.clear()
              selectedParty = null
              customBuyerName = ""
              customBuyerPan = ""
              cashReceivedText = ""
            }
          },
          modifier = Modifier.weight(1f).fillMaxSize()
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        PosCatalogPane(
          searchQuery = searchQuery,
          onSearchChange = { searchQuery = it },
          heldCount = bundle.posHolds.size,
          onOpenHeld = { showHeldDialog = true },
          items = filteredItems,
          isVatOrg = isVatOrg,
          onItemClick = ::addItemToCart,
          modifier = Modifier.weight(1f).fillMaxWidth()
        )
        PosCartPane(
          cartLines = cartLines,
          effectiveBillType = effectiveBillType,
          buyerName = resolvedBuyerName,
          buyerPan = resolvedBuyerPan,
          taxableTotal = taxableTotal,
          vatTotal = vatTotal,
          grandTotal = grandTotal,
          isVatOrg = isVatOrg,
          paymentMethod = paymentMethod,
          cashReceivedText = cashReceivedText,
          changeAmount = changeAmount,
          onOpenBuyer = { showBuyerDialog = true },
          onPaymentMethodChange = { paymentMethod = it },
          onCashReceivedChange = { cashReceivedText = it },
          onUpdateQty = { idx, delta ->
            val cur = cartLines[idx]
            val nextQty = cur.quantity + delta
            if (nextQty <= 0.0) cartLines.removeAt(idx) else cartLines[idx] = cur.copy(quantity = nextQty)
          },
          onHold = {
            if (cartLines.isNotEmpty()) {
              val arr = JSONArray()
              cartLines.forEach { l ->
                arr.put(JSONObject().apply {
                  put("itemId", l.itemId ?: -1L)
                  put("description", l.description)
                  put("hsCode", l.hsCode)
                  put("unit", l.unit)
                  put("quantity", l.quantity)
                  put("rate", l.rate)
                  put("vatRate", l.vatRate)
                  put("isService", l.isService)
                })
              }
              onHoldSale(
                "${resolvedBuyerName} · ${CurrencyUtils.formatNpr(grandTotal)}",
                selectedParty?.id,
                resolvedBuyerName,
                resolvedBuyerPan,
                arr.toString()
              )
              cartLines.clear()
              selectedParty = null
              customBuyerName = ""
              customBuyerPan = ""
              cashReceivedText = ""
            }
          },
          onCharge = {
            if (cartLines.isNotEmpty()) {
              onChargeBill(
                effectiveBillType,
                selectedParty?.id,
                resolvedBuyerName,
                resolvedBuyerPan,
                resolvedBuyerAddress,
                paymentMethod,
                cartLines.toList(),
                tendered
              )
              cartLines.clear()
              selectedParty = null
              customBuyerName = ""
              customBuyerPan = ""
              cashReceivedText = ""
            }
          },
          modifier = Modifier.weight(1.1f).fillMaxWidth()
        )
      }
    }
  }

  if (showBuyerDialog) {
    AlertDialog(
      onDismissRequest = { showBuyerDialog = false },
      title = { Text("Add buyer (optional)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          if (bundle.parties.isNotEmpty()) {
            Text("Pick saved customer:", style = MaterialTheme.typography.labelMedium)
            bundle.parties.filter { it.type != "SUPPLIER" }.take(6).forEach { party ->
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    selectedParty = party
                    customBuyerName = party.name
                    customBuyerPan = party.pan
                    showBuyerDialog = false
                  },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(party.name, style = MaterialTheme.typography.titleSmall)
                  if (party.pan.isNotBlank()) {
                    Text("PAN ${party.pan}", style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
            HorizontalDivider()
          }
          OutlinedTextField(
            value = customBuyerName,
            onValueChange = {
              selectedParty = null
              customBuyerName = it
            },
            label = { Text("Buyer name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = customBuyerPan,
            onValueChange = { input ->
              selectedParty = null
              customBuyerPan = input.filter { it.isDigit() }.take(9)
            },
            label = { Text("Buyer PAN (9 digits)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(onClick = { showBuyerDialog = false }) { Text("Apply") }
      },
      dismissButton = {
        TextButton(onClick = {
          selectedParty = null
          customBuyerName = ""
          customBuyerPan = ""
          showBuyerDialog = false
        }) { Text("Reset") }
      }
    )
  }

  if (showHeldDialog) {
    AlertDialog(
      onDismissRequest = { showHeldDialog = false },
      title = { Text("Held sales (${bundle.posHolds.size})") },
      text = {
        if (bundle.posHolds.isEmpty()) {
          Text("No held sales right now.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
            bundle.posHolds.forEach { hold ->
              Card(
                modifier = Modifier.fillMaxWidth().clickable {
                  val arr = JSONArray(hold.linesJson)
                  cartLines.clear()
                  for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val itemId = obj.optLong("itemId", -1L).takeIf { it > 0L }
                    cartLines += BillLineDraft(
                      itemId = itemId,
                      description = obj.getString("description"),
                      hsCode = obj.optString("hsCode"),
                      unit = obj.optString("unit", "Pcs"),
                      quantity = obj.getDouble("quantity"),
                      rate = obj.getDouble("rate"),
                      vatRate = obj.getDouble("vatRate"),
                      isService = obj.optBoolean("isService", false)
                    )
                  }
                  customBuyerName = hold.buyerName
                  customBuyerPan = hold.buyerPan
                  onRecallHold(hold)
                  showHeldDialog = false
                }
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(hold.label, style = MaterialTheme.typography.titleSmall)
                  Text(BikramSambat.formatDateTime(hold.createdAtMillis), style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showHeldDialog = false }) { Text("Close") } }
    )
  }
}

@Composable
private fun PosCatalogPane(
  searchQuery: String,
  onSearchChange: (String) -> Unit,
  heldCount: Int,
  onOpenHeld: () -> Unit,
  items: List<ItemEntity>,
  isVatOrg: Boolean,
  onItemClick: (ItemEntity) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search item or scan barcode...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("pos_search_input")
      )
      OutlinedButton(
        onClick = onOpenHeld,
        modifier = Modifier.height(54.dp).testTag("pos_held_btn"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Filled.PauseCircleOutline, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text("Held ($heldCount)")
      }
    }

    if (items.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Filled.PointOfSale,
        title = "No items in inventory",
        description = "Add items in Inventory first to tap-to-bill on the POS counter."
      )
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(items, key = { it.id }) { item ->
          val priceWithVat = if (isVatOrg && item.vatApplicable) {
            CurrencyUtils.round2(item.salePrice * 1.13)
          } else {
            item.salePrice
          }
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onItemClick(item) }
              .testTag("pos_item_${item.id}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = CurrencyUtils.formatNpr(priceWithVat),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = if (item.isService) "Service · ${item.sku.ifBlank { item.unit }}"
                else "${item.currentStock.toInt()} ${item.unit} left${if (item.sku.isNotBlank()) " · ${item.sku}" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PosCartPane(
  cartLines: List<BillLineDraft>,
  effectiveBillType: String,
  buyerName: String,
  buyerPan: String,
  taxableTotal: Double,
  vatTotal: Double,
  grandTotal: Double,
  isVatOrg: Boolean,
  paymentMethod: String,
  cashReceivedText: String,
  changeAmount: Double,
  onOpenBuyer: () -> Unit,
  onPaymentMethodChange: (String) -> Unit,
  onCashReceivedChange: (String) -> Unit,
  onUpdateQty: (Int, Double) -> Unit,
  onHold: () -> Unit,
  onCharge: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text("Current sale", style = MaterialTheme.typography.titleMedium)
          val typeLabel = when (effectiveBillType) {
            "ABBREVIATED_TAX_INVOICE" -> "Abbreviated tax invoice"
            "PAN_INVOICE" -> "PAN Invoice (No VAT)"
            else -> "Tax invoice"
          }
          StatusPill(
            text = typeLabel,
            backgroundColor = if (effectiveBillType == "TAX_INVOICE") CobaltLight else AmberContainer,
            contentColor = if (effectiveBillType == "TAX_INVOICE") CobaltOnLight else AmberWarning
          )
        }
        TextButton(onClick = onOpenBuyer, modifier = Modifier.testTag("pos_add_buyer_btn")) {
          Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (buyerName == "Cash customer") "Add buyer" else buyerName, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      if (buyerPan.isNotBlank()) {
        Text("Buyer PAN: $buyerPan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        if (cartLines.isEmpty()) {
          Text(
            "Tap an item tile or search by SKU to start a sale.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          cartLines.forEachIndexed { idx, line ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(line.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  "${CurrencyUtils.formatNpr(line.rate, false)} × ${line.quantity.toInt()} = ${CurrencyUtils.formatNpr(line.lineTotal, false)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              IconButton(onClick = { onUpdateQty(idx, -1.0) }) {
                Icon(if (line.quantity <= 1.0) Icons.Filled.DeleteOutline else Icons.Filled.Remove, contentDescription = "Decrease quantity")
              }
              Text(line.quantity.toInt().toString(), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
              IconButton(onClick = { onUpdateQty(idx, 1.0) }) {
                Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
              }
            }
          }
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      if (isVatOrg) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Taxable", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(CurrencyUtils.formatNpr(taxableTotal, false), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("VAT 13%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(CurrencyUtils.formatNpr(vatTotal, false), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          CurrencyUtils.formatNpr(grandTotal),
          style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary
        )
      }

      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("Cash", "eSewa", "Khalti", "Card / Bank", "Credit").forEach { method ->
          FilterChip(
            selected = paymentMethod == method,
            onClick = { onPaymentMethodChange(method) },
            label = { Text(method, maxLines = 1) },
            modifier = Modifier.weight(1f)
          )
        }
      }

      if (paymentMethod == "Cash") {
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        ) {
          OutlinedTextField(
            value = cashReceivedText,
            onValueChange = onCashReceivedChange,
            label = { Text("Cash received") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          Column(horizontalAlignment = Alignment.End) {
            Text("Change", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              CurrencyUtils.formatNpr(max(0.0, changeAmount)),
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = onHold,
          enabled = cartLines.isNotEmpty(),
          modifier = Modifier.height(48.dp).testTag("pos_hold_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Hold")
        }
        Button(
          onClick = onCharge,
          enabled = cartLines.isNotEmpty(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("pos_charge_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Charge ${CurrencyUtils.formatNpr(grandTotal)}")
        }
      }
    }
  }
}
