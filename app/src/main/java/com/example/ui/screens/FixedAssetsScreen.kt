package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.FixedAssetEntity
import com.example.ui.OrgBundle
import com.example.ui.components.BsDateInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils

private data class TaxBlockInfo(
  val code: String,
  val shortName: String,
  val poolTitle: String,
  val defaultRate: Double,
  val description: String
)

private val nepalTaxBlocks = listOf(
  TaxBlockInfo("BLOCK_A_5", "Block A (5%)", "Pool A — Buildings & Structures (5%)", 5.0, "Permanent structures & civil works"),
  TaxBlockInfo("BLOCK_B_25", "Block B (25%)", "Pool B — Computers & Office Equipment (25%)", 25.0, "Computers, data systems, furniture & fixtures"),
  TaxBlockInfo("BLOCK_C_20", "Block C (20%)", "Pool C — Vehicles & Transport (20%)", 20.0, "Automobiles, buses, minibuses & delivery vans"),
  TaxBlockInfo("BLOCK_D_15", "Block D (15%)", "Pool D — Plant & Machinery (15%)", 15.0, "Machinery, industrial equipment & other tangible assets"),
  TaxBlockInfo("BLOCK_E_INTANGIBLE", "Block E (Intangible)", "Pool E — Intangible Assets", 10.0, "Software, patents & licenses (useful-life basis)")
)

private fun taxBlockLabel(code: String): String =
  nepalTaxBlocks.find { it.code == code }?.shortName ?: code

@Composable
fun FixedAssetsScreen(
  bundle: OrgBundle,
  onAddFixedAsset: (String, String, String, Double, String, Double, Double, String, String, String, String) -> Unit,
  onRunDepreciation: (Long?, String, String) -> Unit,
  onDisposeFixedAsset: (Long, String, Double, String, String) -> Unit
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var statusFilter by remember { mutableStateOf("IN_USE") }
  var filterMenuExpanded by remember { mutableStateOf(false) }
  var showAddAsset by remember { mutableStateOf(false) }
  var depTargetAssetId by remember { mutableStateOf<Long?>(null) }
  var showRunDepDialog by remember { mutableStateOf(false) }
  var disposeTargetAsset by remember { mutableStateOf<FixedAssetEntity?>(null) }

  val activeAssets = remember(bundle.fixedAssets) {
    bundle.fixedAssets.filter { it.status == "ACTIVE" }
  }
  val filteredAssets = remember(bundle.fixedAssets, statusFilter) {
    when (statusFilter) {
      "IN_USE" -> bundle.fixedAssets.filter { it.status == "ACTIVE" }
      "DISPOSED" -> bundle.fixedAssets.filter { it.status == "DISPOSED" }
      else -> bundle.fixedAssets
    }
  }
  val filterLabel = when (statusFilter) {
    "IN_USE" -> "In use"
    "DISPOSED" -> "Disposed"
    else -> "All assets"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Title Header matching screenshot
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text("Fixed assets", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      Text(
        "Furniture, computers, vehicles, machinery and buildings, with their depreciation",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    // Tabs matching screenshot with Crimson underline bar
    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = MaterialTheme.colorScheme.background,
      contentColor = CobaltPrimary,
      indicator = { tabPositions ->
        if (selectedTab < tabPositions.size) {
          Box(
            Modifier
              .tabIndicatorOffset(tabPositions[selectedTab])
              .height(2.5.dp)
              .background(CrimsonAccent)
          )
        }
      }
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Register", fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal) }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Depreciation (books)", fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal) }
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = { Text("Tax depreciation (Annex 5)", fontWeight = if (selectedTab == 2) FontWeight.SemiBold else FontWeight.Normal) }
      )
    }

    when (selectedTab) {
      0 -> {
        // Filter dropdown + Primary "+ Add asset" button row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box {
            OutlinedButton(
              onClick = { filterMenuExpanded = true },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("fixed_assets_filter_btn")
            ) {
              Text(filterLabel, color = MaterialTheme.colorScheme.onSurface)
              Spacer(Modifier.width(18.dp))
              Icon(Icons.Filled.ArrowDropDown, contentDescription = "Filter assets", tint = MaterialTheme.colorScheme.onSurface)
            }
            DropdownMenu(
              expanded = filterMenuExpanded,
              onDismissRequest = { filterMenuExpanded = false }
            ) {
              DropdownMenuItem(text = { Text("In use") }, onClick = { statusFilter = "IN_USE"; filterMenuExpanded = false })
              DropdownMenuItem(text = { Text("Disposed") }, onClick = { statusFilter = "DISPOSED"; filterMenuExpanded = false })
              DropdownMenuItem(text = { Text("All assets") }, onClick = { statusFilter = "ALL"; filterMenuExpanded = false })
            }
          }

          Button(
            onClick = { showAddAsset = true },
            modifier = Modifier.testTag("add_fixed_asset_btn"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Add asset")
          }
        }

        if (filteredAssets.isEmpty()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(14.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = if (statusFilter == "DISPOSED") "No disposed assets." else "No fixed assets yet.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
              )
              Text(
                text = "Add what the business owns: from a capital purchase bill, or something you had before using the app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
              if (statusFilter != "DISPOSED") {
                Spacer(Modifier.height(6.dp))
                Button(
                  onClick = { showAddAsset = true },
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null)
                  Spacer(Modifier.width(4.dp))
                  Text("Add asset")
                }
              }
            }
          }
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(filteredAssets, key = { it.id }) { asset ->
              val wdv = CurrencyUtils.round2((asset.cost - asset.accumulatedDepreciation).coerceAtLeast(0.0))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp)
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${asset.assetCode} · ${asset.name}", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                          text = if (asset.status == "ACTIVE") "In use" else "Disposed",
                          backgroundColor = if (asset.status == "ACTIVE") EmeraldContainer else CrimsonContainer,
                          contentColor = if (asset.status == "ACTIVE") EmeraldSuccess else CrimsonAccent
                        )
                      }
                      Text(
                        "${taxBlockLabel(asset.taxBlock)} (${asset.depreciationRate}%) · Acquired ${asset.purchaseDateBs} via ${asset.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        "WDV ${CurrencyUtils.formatNpr(if (asset.status == "DISPOSED") 0.0 else wdv, false)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = CobaltPrimary
                      )
                      Text(
                        "Cost ${CurrencyUtils.formatNpr(asset.cost, false)} · Dep ${CurrencyUtils.formatNpr(asset.accumulatedDepreciation, false)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  if (asset.status == "ACTIVE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      TextButton(onClick = {
                        depTargetAssetId = asset.id
                        showRunDepDialog = true
                      }) {
                        Text("Run Depreciation")
                      }
                      TextButton(onClick = { disposeTargetAsset = asset }) {
                        Text("Dispose Asset", color = CrimsonAccent)
                      }
                    }
                  } else if (asset.disposalReason.isNotBlank()) {
                    Text(
                      "Disposed ${asset.disposalDateBs.orEmpty()} for ${CurrencyUtils.formatNpr(asset.disposalAmount)} · ${asset.disposalReason}",
                      style = MaterialTheme.typography.bodySmall,
                      color = CrimsonAccent
                    )
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          val totalCost = CurrencyUtils.round2(activeAssets.sumOf { it.cost })
          val totalAccDep = CurrencyUtils.round2(activeAssets.sumOf { it.accumulatedDepreciation })
          Text(
            "Book WDV: ${CurrencyUtils.formatNpr((totalCost - totalAccDep).coerceAtLeast(0.0))} (${activeAssets.size} in use)",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
          )
          Button(
            onClick = {
              depTargetAssetId = null
              showRunDepDialog = true
            },
            enabled = activeAssets.isNotEmpty(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("run_all_depreciation_btn")
          ) {
            Icon(Icons.Filled.Calculate, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Run depreciation")
          }
        }

        if (bundle.depreciationRuns.isEmpty()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(14.dp)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text("No book depreciation posted yet.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text(
                "Run depreciation to post Dr 5050 Depreciation Expense and Cr 1085 Accumulated Depreciation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
              )
            }
          }
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(bundle.depreciationRuns, key = { it.id }) { run ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(run.assetName, style = MaterialTheme.typography.titleSmall)
                    Text(
                      "${run.periodLabel} · ${run.dateBs} · Open WDV ${CurrencyUtils.formatNpr(run.openingWdv, false)} -> Close WDV ${CurrencyUtils.formatNpr(run.closingWdv, false)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Text(
                    CurrencyUtils.formatNpr(run.depreciationAmount),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = AmberWarning
                  )
                }
              }
            }
          }
        }
      }

      else -> {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
          item {
            Text(
              "Income Tax Act 2058 (Schedule 2 / Annex 5) Diminishing Balance Pools",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          items(nepalTaxBlocks, key = { it.code }) { block ->
            val poolAssets = bundle.fixedAssets.filter { it.taxBlock == block.code }
            val inUsePool = poolAssets.filter { it.status == "ACTIVE" }
            val poolCost = CurrencyUtils.round2(inUsePool.sumOf { it.cost })
            val poolAccDep = CurrencyUtils.round2(inUsePool.sumOf { it.accumulatedDepreciation })
            val poolDisposals = CurrencyUtils.round2(poolAssets.filter { it.status == "DISPOSED" }.sumOf { it.disposalAmount })
            val depBase = CurrencyUtils.round2((poolCost - poolAccDep).coerceAtLeast(0.0))
            val estTaxDep = CurrencyUtils.round2(depBase * (block.defaultRate / 100.0))

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = RoundedCornerShape(12.dp)
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(block.poolTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(block.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  StatusPill("${inUsePool.size} in use", AmberContainer, AmberWarning)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Depreciation base (WDV)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(CurrencyUtils.formatNpr(depBase), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Est. annual tax dep. (${block.defaultRate}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(CurrencyUtils.formatNpr(estTaxDep), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = CobaltPrimary)
                }
                if (poolDisposals > 0.0) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Disposals proceeds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(CurrencyUtils.formatNpr(poolDisposals), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddAsset) {
    var assetCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var taxBlock by remember { mutableStateOf("BLOCK_B_25") }
    var rateStr by remember { mutableStateOf("25") }
    var purchaseDateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var costStr by remember { mutableStateOf("") }
    var salvageStr by remember { mutableStateOf("0") }
    var vendorName by remember { mutableStateOf("") }
    var billNo by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Bank Transfer") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddAsset = false },
      title = { Text("Add fixed asset") },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = assetCode,
              onValueChange = { assetCode = it },
              label = { Text("Code (auto if blank)") },
              singleLine = true,
              modifier = Modifier.weight(0.75f)
            )
            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Asset name *") },
              singleLine = true,
              modifier = Modifier
                .weight(1.25f)
                .testTag("fixed_asset_name_input")
            )
          }
          Text("Nepal Schedule 2 / Annex 5 Tax Block", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            nepalTaxBlocks.forEach { block ->
              FilterChip(
                selected = taxBlock == block.code,
                onClick = {
                  taxBlock = block.code
                  rateStr = block.defaultRate.toInt().toString()
                },
                label = { Text(block.shortName) }
              )
            }
          }
          BsDateInputField(
            value = purchaseDateBs,
            onValueChange = { purchaseDateBs = it },
            label = "Purchase date (BS YYYY-MM-DD)",
            modifier = Modifier.fillMaxWidth()
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = costStr,
              onValueChange = { costStr = it },
              label = { Text("Cost (Rs) *") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("fixed_asset_cost_input")
            )
            OutlinedTextField(
              value = rateStr,
              onValueChange = { rateStr = it },
              label = { Text("Dep. Rate %") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(0.75f)
            )
          }
          OutlinedTextField(
            value = salvageStr,
            onValueChange = { salvageStr = it },
            label = { Text("Salvage value (Rs)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Text("Payment / Opening Equity Source", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Bank Transfer", "Cash", "Credit / Payable", "Owner Capital").forEach { m ->
              FilterChip(selected = paymentMethod == m, onClick = { paymentMethod = m }, label = { Text(m) })
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = vendorName, onValueChange = { vendorName = it }, label = { Text("Vendor") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = billNo, onValueChange = { billNo = it }, label = { Text("Bill No") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Serial No") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddFixedAsset(
              assetCode,
              name,
              taxBlock,
              rateStr.toDoubleOrNull() ?: 25.0,
              purchaseDateBs,
              costStr.toDoubleOrNull() ?: 0.0,
              salvageStr.toDoubleOrNull() ?: 0.0,
              vendorName,
              billNo,
              paymentMethod,
              notes
            )
            showAddAsset = false
          },
          modifier = Modifier.testTag("save_fixed_asset_btn")
        ) { Text("Save Asset") }
      },
      dismissButton = { TextButton(onClick = { showAddAsset = false }) { Text("Cancel") } }
    )
  }

  if (showRunDepDialog) {
    val today = remember { BikramSambat.todayBs() }
    var periodLabel by remember { mutableStateOf("FY ${today.fiscalYearDisplay()}") }
    var dateBs by remember { mutableStateOf(today.toIsoBs()) }
    val targetName = depTargetAssetId?.let { id -> bundle.fixedAssets.find { it.id == id }?.name } ?: "all ${activeAssets.size} active asset(s)"

    AlertDialog(
      onDismissRequest = { showRunDepDialog = false },
      title = { Text("Run depreciation") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Posts Schedule 2 diminishing-balance depreciation (Dr 5050 / Cr 1085) for $targetName.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          OutlinedTextField(
            value = periodLabel,
            onValueChange = { periodLabel = it },
            label = { Text("Period / Fiscal year label *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRunDepreciation(depTargetAssetId, periodLabel, dateBs)
            showRunDepDialog = false
          },
          modifier = Modifier.testTag("confirm_run_depreciation_btn")
        ) { Text("Post Depreciation") }
      },
      dismissButton = { TextButton(onClick = { showRunDepDialog = false }) { Text("Cancel") } }
    )
  }

  disposeTargetAsset?.let { asset ->
    var disposalDateBs by remember { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var proceedsStr by remember { mutableStateOf("0") }
    var settlementMethod by remember { mutableStateOf("Bank Transfer") }
    var reason by remember { mutableStateOf("") }
    val wdv = CurrencyUtils.round2((asset.cost - asset.accumulatedDepreciation).coerceAtLeast(0.0))

    AlertDialog(
      onDismissRequest = { disposeTargetAsset = null },
      title = { Text("Dispose ${asset.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
          Text("Current WDV: ${CurrencyUtils.formatNpr(wdv)}", style = MaterialTheme.typography.labelLarge)
          BsDateInputField(value = disposalDateBs, onValueChange = { disposalDateBs = it }, label = "Disposal date (BS)", modifier = Modifier.fillMaxWidth())
          OutlinedTextField(
            value = proceedsStr,
            onValueChange = { proceedsStr = it },
            label = { Text("Sale / scrap proceeds (Rs)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Bank Transfer", "Cash", "Receivable").forEach { m ->
              FilterChip(selected = settlementMethod == m, onClick = { settlementMethod = m }, label = { Text(m) })
            }
          }
          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Disposal reason (mandatory) *") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onDisposeFixedAsset(
              asset.id,
              disposalDateBs,
              proceedsStr.toDoubleOrNull() ?: 0.0,
              settlementMethod,
              reason
            )
            disposeTargetAsset = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
        ) { Text("Confirm Disposal") }
      },
      dismissButton = { TextButton(onClick = { disposeTargetAsset = null }) { Text("Cancel") } }
    )
  }
}
