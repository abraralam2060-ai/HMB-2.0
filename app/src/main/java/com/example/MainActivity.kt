package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppSection
import com.example.ui.MainViewModel
import com.example.ui.components.AppSidebarContent
import com.example.ui.components.NepaliFlagRibbonBar
import com.example.ui.screens.CashAndBankScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FixedAssetsScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.NewOrganizationScreen
import com.example.ui.screens.OrganizationSwitcherScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.PayrollScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesAndBillsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaxesScreen
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.HandleMyBusinessTheme
import com.example.util.BikramSambat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      HandleMyBusinessTheme {
        HandleMyBusinessApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandleMyBusinessApp(vm: MainViewModel = viewModel()) {
  val organizations by vm.organizations.collectAsStateWithLifecycle()
  val activeOrgId by vm.activeOrgId.collectAsStateWithLifecycle()
  val bundle by vm.bundle.collectAsStateWithLifecycle()
  val currentSection by vm.currentSection.collectAsStateWithLifecycle()
  val showCreateOrg by vm.showCreateOrgScreen.collectAsStateWithLifecycle()
  val deviceId by vm.deviceId.collectAsStateWithLifecycle()
  val backups by vm.backups.collectAsStateWithLifecycle()
  val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
  val selectedBillId by vm.selectedBillIdForDetail.collectAsStateWithLifecycle()
  val editingDraftId by vm.editingDraftBillId.collectAsStateWithLifecycle()
  val showNewBillEditor by vm.showNewBillEditor.collectAsStateWithLifecycle()
  val noteCreationContext by vm.noteCreationContext.collectAsStateWithLifecycle()
  val selectedPartyId by vm.selectedPartyIdForStatement.collectAsStateWithLifecycle()
  val showNewPurchase by vm.showNewPurchaseEditor.collectAsStateWithLifecycle()
  val selectedPurchaseId by vm.selectedPurchaseId.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      vm.clearSnackbar()
    }
  }

  // If no org exists yet or user clicked + New organization
  when {
    organizations.isEmpty() || showCreateOrg -> {
      if (showCreateOrg && organizations.isNotEmpty()) {
        BackHandler { vm.openNewOrganizationForm(false) }
      }
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
          NewOrganizationScreen(
            canGoBack = organizations.isNotEmpty(),
            onBack = { vm.openNewOrganizationForm(false) },
            onCreateOrganization = { name, pan, phone, addr, isVat ->
              vm.createOrganization(name, pan, phone, addr, isVat)
            }
          )
        }
      }
    }

    activeOrgId == null -> {
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
          OrganizationSwitcherScreen(
            organizations = organizations,
            onSelectOrganization = { vm.switchOrganization(it) },
            onNewOrganization = { vm.openNewOrganizationForm(true) }
          )
        }
      }
    }

    else -> {
      val org = bundle.organization
      val trialDaysLeft = org?.let { vm.repository.trialDaysRemaining(it) } ?: 30
      val unsyncedCount = remember(bundle.bills) {
        bundle.bills.count { it.status != "DRAFT" && !it.cbmsSynced }
      }

      if (currentSection != AppSection.DASHBOARD && !showNewBillEditor && selectedBillId == null && selectedPartyId == null && !showNewPurchase && selectedPurchaseId == null) {
        BackHandler { vm.navigateTo(AppSection.DASHBOARD) }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
          Column(modifier = contentModifier.fillMaxSize()) {
            if (!isWide) NepaliFlagRibbonBar()

            if (org != null && !org.isLicenseActivated) {
              Surface(
                color = AmberContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { vm.navigateTo(AppSection.SETTINGS) }
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = if (trialDaysLeft > 0) "Free trial: $trialDaysLeft days left." else "Trial ended (read-only mode).",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarning,
                    modifier = Modifier.weight(1f)
                  )
                  Text(
                    text = "Activate",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (currentSection) {
                AppSection.POS -> PosScreen(
                  bundle = bundle,
                  onChargeBill = { billType, partyId, bName, bPan, bAddr, payMethod, lines, tendered ->
                    vm.saveOrIssueBill(
                      existingDraftId = null,
                      issueNow = true,
                      billType = billType,
                      partyId = partyId,
                      buyerName = bName,
                      buyerPan = bPan,
                      buyerAddress = bAddr,
                      dateBs = BikramSambat.todayBs().toIsoBs(),
                      paymentMethod = payMethod,
                      lines = lines,
                      notes = "",
                      tenderedAmount = tendered
                    ) { issued ->
                      vm.printBill(issued.id, thermal80mm = true)
                    }
                  },
                  onHoldSale = { label, bId, bName, bPan, linesJson ->
                    vm.holdPosSale(label, bId, bName, bPan, linesJson)
                  },
                  onRecallHold = { hold -> vm.deletePosHold(hold.id) }
                )

                AppSection.DASHBOARD -> DashboardScreen(
                  bundle = bundle,
                  onNewBill = { vm.openNewBillEditor() },
                  onNewPurchase = { vm.openNewPurchaseEditor(true) },
                  onOpenBill = { id ->
                    vm.navigateTo(AppSection.SALES)
                    vm.openBillDetail(id)
                  },
                  onViewAllBills = { vm.navigateTo(AppSection.SALES) },
                  onViewInventory = { vm.navigateTo(AppSection.INVENTORY) },
                  onViewReports = { vm.navigateTo(AppSection.REPORTS) },
                  onOpenCashBank = { vm.navigateTo(AppSection.CASH_BANK) },
                  onOpenFixedAssets = { vm.navigateTo(AppSection.FIXED_ASSETS) }
                )

                AppSection.SALES -> SalesAndBillsScreen(
                  bundle = bundle,
                  showNewBillEditor = showNewBillEditor,
                  editingDraftBillId = editingDraftId,
                  noteCreationContext = noteCreationContext,
                  selectedBillIdForDetail = selectedBillId,
                  onOpenNewBill = { vm.openNewBillEditor() },
                  onOpenDraftEditor = { id -> vm.openNewBillEditor(id) },
                  onCloseEditor = { vm.closeBillEditor() },
                  onOpenBillDetail = { id -> vm.openBillDetail(id) },
                  onSaveOrIssueBill = { draftId, issueNow, type, partyId, bName, bPan, bAddr, dateBs, payMethod, lines, notes, origId, origNo ->
                    vm.saveOrIssueBill(
                      existingDraftId = draftId,
                      issueNow = issueNow,
                      billType = type,
                      partyId = partyId,
                      buyerName = bName,
                      buyerPan = bPan,
                      buyerAddress = bAddr,
                      dateBs = dateBs,
                      paymentMethod = payMethod,
                      lines = lines,
                      notes = notes,
                      originalBillId = origId,
                      originalBillNumber = origNo
                    )
                  },
                  onDiscardDraft = { vm.discardDraft(it) },
                  onPrintBill = { id, thermal -> vm.printBill(id, thermal) },
                  onCancelBill = { id, reason -> vm.cancelBill(id, reason) },
                  onReceivePayment = { id, amt, tds, dateBs, method, ref ->
                    vm.receiveBillPayment(id, amt, tds, dateBs, method, ref)
                  },
                  onOpenCreditOrDebitNote = { id, type -> vm.openCreditOrDebitNote(id, type) }
                )

                AppSection.PURCHASES -> PurchasesScreen(
                  bundle = bundle,
                  showNewPurchase = showNewPurchase,
                  selectedPurchaseId = selectedPurchaseId,
                  observePurchaseLines = { id -> vm.repository.observePurchaseLines(id) },
                  onOpenNewPurchase = { vm.openNewPurchaseEditor(it) },
                  onOpenPurchaseDetail = { vm.openPurchaseDetail(it) },
                  onRecordPurchase = { sId, sName, sPan, sAddr, sBillNo, dateBs, payMethod, isImport, cDecl, cDuty, eDuty, tdsCat, tdsRate, lines, remarks ->
                    vm.recordPurchase(sId, sName, sPan, sAddr, sBillNo, dateBs, payMethod, isImport, cDecl, cDuty, eDuty, tdsCat, tdsRate, lines, remarks)
                  },
                  onPaySupplier = { id, amt, dateBs, method, ref -> vm.paySupplierPurchase(id, amt, dateBs, method, ref) },
                  onCancelPurchase = { id, reason -> vm.cancelPurchase(id, reason) }
                )

                AppSection.PARTIES -> PartiesScreen(
                  bundle = bundle,
                  selectedPartyId = selectedPartyId,
                  onOpenPartyStatement = { vm.openPartyStatement(it) },
                  onSaveParty = { id, name, type, pan, phone, email, addr, opening ->
                    vm.saveParty(id, name, type, pan, phone, email, addr, opening)
                  },
                  onRemoveParty = { vm.removeParty(it) },
                  onNewBillForParty = { vm.openNewBillEditor() },
                  onShowMessage = { vm.showMessage(it) }
                )

                AppSection.INVENTORY -> InventoryScreen(
                  bundle = bundle,
                  onSaveItem = { id, name, sku, hs, unit, sale, buy, vat, openStock, lowThresh, isService ->
                    vm.saveItem(id, name, sku, hs, unit, sale, buy, vat, openStock, lowThresh, isService)
                  },
                  onAdjustStock = { item, delta, reason -> vm.adjustStock(item, delta, reason) }
                )

                AppSection.CASH_BANK -> CashAndBankScreen(
                  bundle = bundle,
                  onSaveBankAccount = { name, type, bank, accNo, opening ->
                    vm.saveBankAccount(name, type, bank, accNo, opening)
                  },
                  onUpdateBankAccount = { acc, name, type, bank, accNo ->
                    vm.updateBankAccount(acc, name, type, bank, accNo)
                  },
                  onRemoveBankAccount = { vm.removeBankAccount(it) },
                  onRecordTxn = { dateBs, txnType, bankId, bankLabel, counterparty, useCash, amount, ref, notes ->
                    vm.recordCashBankTxn(dateBs, txnType, bankId, bankLabel, counterparty, useCash, amount, ref, notes)
                  },
                  onCancelTxn = { id, reason -> vm.cancelCashBankTxn(id, reason) }
                )

                AppSection.FIXED_ASSETS -> FixedAssetsScreen(
                  bundle = bundle,
                  onAddFixedAsset = { code, name, block, rate, dateBs, cost, salvage, vendor, billNo, method, notes ->
                    vm.addFixedAsset(code, name, block, rate, dateBs, cost, salvage, vendor, billNo, method, notes)
                  },
                  onRunDepreciation = { assetId, period, dateBs ->
                    vm.runDepreciation(assetId, period, dateBs)
                  },
                  onDisposeFixedAsset = { assetId, dateBs, amount, method, reason ->
                    vm.disposeFixedAsset(assetId, dateBs, amount, method, reason)
                  }
                )

                AppSection.EXPENSES -> ExpensesScreen(
                  bundle = bundle,
                  onAddExpense = { dateBs, cat, paidTo, pan, billNo, paidBy, amt, vat, tds, notes ->
                    vm.recordExpense(dateBs, cat, paidTo, pan, billNo, paidBy, amt, vat, tds, notes)
                  },
                  onCancelExpense = { id, reason -> vm.cancelExpense(id, reason) }
                )

                AppSection.PAYROLL -> PayrollScreen(
                  bundle = bundle,
                  onSaveEmployee = { name, pan, desig, marital, basic, allow, ssf ->
                    vm.saveEmployee(name, pan, desig, marital, basic, allow, ssf)
                  },
                  onRunPayroll = { y, m, paidBy -> vm.runPayroll(y, m, paidBy) }
                )

                AppSection.TAXES -> TaxesScreen(
                  bundle = bundle,
                  onRecordDeposit = { type, period, dateBs, amt, voucher, paidBy ->
                    vm.recordTaxDeposit(type, period, dateBs, amt, voucher, paidBy)
                  }
                )

                AppSection.REPORTS -> ReportsScreen(
                  bundle = bundle,
                  onShowMessage = { vm.showMessage(it) }
                )

                AppSection.SETTINGS -> SettingsScreen(
                  bundle = bundle,
                  deviceId = deviceId,
                  backups = backups,
                  trialDaysLeft = trialDaysLeft,
                  onUpdateOrganization = { updated, note -> vm.updateOrganization(updated, note) },
                  onSyncCbmsNow = { vm.syncCbmsNow() },
                  onCreateManualBackup = { vm.createManualBackup() },
                  onExportBackup = { info, uri -> vm.exportBackupToUri(info, uri) },
                  onRestoreBackupFile = { info -> vm.restoreBackupFromFile(info) },
                  onRestoreBackupUri = { uri -> vm.restoreBackupFromUri(uri) },
                  onActivateLicense = { key -> vm.activateLicense(key) }
                )
              }
            }
          }
        }

        if (isWide) {
          Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              AppSidebarContent(
                organization = org,
                currentSection = currentSection,
                unsyncedCbmsCount = unsyncedCount,
                onSelectSection = { vm.navigateTo(it) },
                onSwitchOrganization = { vm.switchOrganization(null) },
                modifier = Modifier.width(248.dp).fillMaxHeight()
              )
              mainContent(Modifier.weight(1f))
            }
          }
        } else {
          ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
              ModalDrawerSheet(drawerContainerColor = Color.Transparent) {
                AppSidebarContent(
                  organization = org,
                  currentSection = currentSection,
                  unsyncedCbmsCount = unsyncedCount,
                  onSelectSection = { section ->
                    vm.navigateTo(section)
                    scope.launch { drawerState.close() }
                  },
                  onSwitchOrganization = {
                    scope.launch { drawerState.close() }
                    vm.switchOrganization(null)
                  },
                  modifier = Modifier.width(276.dp).fillMaxHeight()
                )
              }
            }
          ) {
            Scaffold(
              snackbarHost = { SnackbarHost(snackbarHostState) },
              topBar = {
                TopAppBar(
                  title = {
                    Column {
                      Text(
                        text = currentSection.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      if (org != null) {
                        Text(
                          text = "${org.businessName} · ${if (org.isVatRegistered) "VAT" else "PAN"} ${org.panVatNumber}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  },
                  navigationIcon = {
                    IconButton(
                      onClick = { scope.launch { drawerState.open() } },
                      modifier = Modifier.testTag("menu_drawer_btn")
                    ) {
                      Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                    }
                  },
                  colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
              },
              bottomBar = {
                Column {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                  ) {
                    val quickTabs = listOf(
                      Triple(AppSection.POS, "POS", Icons.Filled.PointOfSale),
                      Triple(AppSection.DASHBOARD, "Home", Icons.Filled.Dashboard),
                      Triple(AppSection.SALES, "Bills", Icons.AutoMirrored.Filled.ReceiptLong),
                      Triple(AppSection.PARTIES, "Parties", Icons.Filled.Groups),
                      Triple(AppSection.REPORTS, "Reports", Icons.Filled.Assessment)
                    )
                    quickTabs.forEach { (section, label, icon) ->
                      NavigationBarItem(
                        selected = currentSection == section,
                        onClick = { vm.navigateTo(section) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                      )
                    }
                  }
                }
              }
            ) { innerPadding ->
              mainContent(Modifier.padding(innerPadding))
            }
          }
        }
      }
    }
  }
}
