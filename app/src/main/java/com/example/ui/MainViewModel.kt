package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.BackupFileInfo
import com.example.data.local.BackupManager
import com.example.data.local.BankAccountEntity
import com.example.data.local.BillEntity
import com.example.data.local.BillLineEntity
import com.example.data.local.CashBankTxnEntity
import com.example.data.local.CbmsLogEntity
import com.example.data.local.DepreciationRunEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FixedAssetEntity
import com.example.data.local.ItemEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JournalLineEntity
import com.example.data.local.OrganizationEntity
import com.example.data.local.PartyEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PayrollRunEntity
import com.example.data.local.PosHoldEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.PurchaseEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.TaxDepositEntity
import com.example.data.remote.CbmsApiClient
import com.example.data.repository.BillLineDraft
import com.example.data.repository.BusinessRepository
import com.example.util.BikramSambat
import com.example.util.PrintAndExportUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppSection(val label: String) {
  POS("POS / Counter"),
  DASHBOARD("Dashboard"),
  SALES("Sales & Bills"),
  PURCHASES("Purchases"),
  PARTIES("Parties"),
  INVENTORY("Inventory"),
  CASH_BANK("Cash & Bank"),
  FIXED_ASSETS("Fixed Assets"),
  EXPENSES("Expenses"),
  PAYROLL("Payroll"),
  TAXES("Taxes"),
  REPORTS("Reports"),
  SETTINGS("Settings")
}

data class OrgBundle(
  val organization: OrganizationEntity? = null,
  val parties: List<PartyEntity> = emptyList(),
  val allParties: List<PartyEntity> = emptyList(),
  val items: List<ItemEntity> = emptyList(),
  val stockMovements: List<StockMovementEntity> = emptyList(),
  val bills: List<BillEntity> = emptyList(),
  val billLines: List<BillLineEntity> = emptyList(),
  val posHolds: List<PosHoldEntity> = emptyList(),
  val payments: List<PaymentEntity> = emptyList(),
  val purchases: List<PurchaseEntity> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val employees: List<EmployeeEntity> = emptyList(),
  val payrollRuns: List<PayrollRunEntity> = emptyList(),
  val taxDeposits: List<TaxDepositEntity> = emptyList(),
  val accounts: List<AccountEntity> = emptyList(),
  val journalEntries: List<JournalEntryEntity> = emptyList(),
  val journalLines: List<JournalLineEntity> = emptyList(),
  val activityLogs: List<ActivityLogEntity> = emptyList(),
  val cbmsLogs: List<CbmsLogEntity> = emptyList(),
  val bankAccounts: List<BankAccountEntity> = emptyList(),
  val cashBankTxns: List<CashBankTxnEntity> = emptyList(),
  val fixedAssets: List<FixedAssetEntity> = emptyList(),
  val depreciationRuns: List<DepreciationRunEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val prefs = PreferencesManager(application)
  private val cbmsClient = CbmsApiClient()
  val repository = BusinessRepository(db, prefs, cbmsClient)
  val backupManager = BackupManager(application)

  val organizations: StateFlow<List<OrganizationEntity>> = repository.organizationsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeOrgId: StateFlow<Long?> = repository.activeOrgIdFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val bundle: StateFlow<OrgBundle> = activeOrgId.flatMapLatest { orgId ->
    if (orgId == null) {
      flowOf(OrgBundle())
    } else {
      val flowA = combine(
        repository.observeOrganization(orgId),
        repository.observeParties(orgId),
        repository.observeAllPartiesIncludingRemoved(orgId),
        repository.observeItems(orgId),
        repository.observeStockMovements(orgId)
      ) { org, parties, allParties, items, movements ->
        OrgBundle(
          organization = org,
          parties = parties,
          allParties = allParties,
          items = items,
          stockMovements = movements
        )
      }
      val flowB = combine(
        repository.observeBills(orgId),
        repository.observeAllBillLines(orgId),
        repository.observePosHolds(orgId),
        repository.observePayments(orgId),
        repository.observePurchases(orgId)
      ) { bills, billLines, holds, payments, purchases ->
        listOf(bills, billLines, holds, payments, purchases)
      }
      val flowC = combine(
        repository.observeExpenses(orgId),
        repository.observeEmployees(orgId),
        repository.observePayrollRuns(orgId),
        repository.observeTaxDeposits(orgId),
        repository.observeAccounts(orgId)
      ) { expenses, employees, payroll, taxDeposits, accounts ->
        listOf(expenses, employees, payroll, taxDeposits, accounts)
      }
      val flowD = combine(
        repository.observeJournalEntries(orgId),
        repository.observeJournalLines(orgId),
        repository.observeActivityLogs(orgId),
        repository.observeCbmsLogs(orgId)
      ) { jEntries, jLines, logs, cbmsLogs ->
        listOf(jEntries, jLines, logs, cbmsLogs)
      }
      val flowE = combine(
        repository.observeBankAccounts(orgId),
        repository.observeCashBankTxns(orgId),
        repository.observeFixedAssets(orgId),
        repository.observeDepreciationRuns(orgId)
      ) { banks, cbTxns, assets, depRuns ->
        listOf(banks, cbTxns, assets, depRuns)
      }
      combine(flowA, flowB, flowC, flowD, flowE) { a, b, c, d, e ->
        @Suppress("UNCHECKED_CAST")
        a.copy(
          bills = b[0] as List<BillEntity>,
          billLines = b[1] as List<BillLineEntity>,
          posHolds = b[2] as List<PosHoldEntity>,
          payments = b[3] as List<PaymentEntity>,
          purchases = b[4] as List<PurchaseEntity>,
          expenses = c[0] as List<ExpenseEntity>,
          employees = c[1] as List<EmployeeEntity>,
          payrollRuns = c[2] as List<PayrollRunEntity>,
          taxDeposits = c[3] as List<TaxDepositEntity>,
          accounts = c[4] as List<AccountEntity>,
          journalEntries = d[0] as List<JournalEntryEntity>,
          journalLines = d[1] as List<JournalLineEntity>,
          activityLogs = d[2] as List<ActivityLogEntity>,
          cbmsLogs = d[3] as List<CbmsLogEntity>,
          bankAccounts = e[0] as List<BankAccountEntity>,
          cashBankTxns = e[1] as List<CashBankTxnEntity>,
          fixedAssets = e[2] as List<FixedAssetEntity>,
          depreciationRuns = e[3] as List<DepreciationRunEntity>
        )
      }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OrgBundle())

  private val _currentSection = MutableStateFlow(AppSection.DASHBOARD)
  val currentSection: StateFlow<AppSection> = _currentSection.asStateFlow()

  private val _showCreateOrgScreen = MutableStateFlow(false)
  val showCreateOrgScreen: StateFlow<Boolean> = _showCreateOrgScreen.asStateFlow()

  private val _deviceId = MutableStateFlow("")
  val deviceId: StateFlow<String> = _deviceId.asStateFlow()

  private val _backups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
  val backups: StateFlow<List<BackupFileInfo>> = _backups.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _selectedBillIdForDetail = MutableStateFlow<Long?>(null)
  val selectedBillIdForDetail: StateFlow<Long?> = _selectedBillIdForDetail.asStateFlow()

  private val _editingDraftBillId = MutableStateFlow<Long?>(null)
  val editingDraftBillId: StateFlow<Long?> = _editingDraftBillId.asStateFlow()

  private val _showNewBillEditor = MutableStateFlow(false)
  val showNewBillEditor: StateFlow<Boolean> = _showNewBillEditor.asStateFlow()

  private val _noteCreationContext = MutableStateFlow<Pair<Long, String>?>(null) // originalBillId, CREDIT_NOTE or DEBIT_NOTE
  val noteCreationContext: StateFlow<Pair<Long, String>?> = _noteCreationContext.asStateFlow()

  private val _selectedPartyIdForStatement = MutableStateFlow<Long?>(null)
  val selectedPartyIdForStatement: StateFlow<Long?> = _selectedPartyIdForStatement.asStateFlow()

  private val _showNewPurchaseEditor = MutableStateFlow(false)
  val showNewPurchaseEditor: StateFlow<Boolean> = _showNewPurchaseEditor.asStateFlow()

  private val _selectedPurchaseId = MutableStateFlow<Long?>(null)
  val selectedPurchaseId: StateFlow<Long?> = _selectedPurchaseId.asStateFlow()

  init {
    viewModelScope.launch {
      _deviceId.value = repository.getOrCreateDeviceId()
      runDailyAutoBackupIfNeeded()
      refreshBackups()
    }
  }

  private suspend fun runDailyAutoBackupIfNeeded() {
    val today = BikramSambat.todayBs().toIsoBs()
    val last = prefs.getLastAutoBackupDate()
    if (last != today) {
      val created = backupManager.createBackup("daily")
      if (created != null) {
        prefs.setLastAutoBackupDate(today)
      }
    }
  }

  fun refreshBackups() {
    _backups.value = backupManager.listBackups()
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  fun navigateTo(section: AppSection) {
    _currentSection.value = section
    _selectedBillIdForDetail.value = null
    _showNewBillEditor.value = false
    _editingDraftBillId.value = null
    _noteCreationContext.value = null
    _selectedPartyIdForStatement.value = null
    _showNewPurchaseEditor.value = false
    _selectedPurchaseId.value = null
  }

  fun openNewOrganizationForm(show: Boolean) {
    _showCreateOrgScreen.value = show
  }

  fun switchOrganization(orgId: Long?) {
    viewModelScope.launch {
      repository.setActiveOrgId(orgId)
      _showCreateOrgScreen.value = false
      navigateTo(AppSection.DASHBOARD)
    }
  }

  fun createOrganization(
    businessName: String,
    panVatNumber: String,
    phone: String,
    address: String,
    isVatRegistered: Boolean
  ) {
    viewModelScope.launch {
      val result = repository.createOrganization(businessName, panVatNumber, phone, address, isVatRegistered)
      result.onSuccess {
        _showCreateOrgScreen.value = false
        _currentSection.value = AppSection.DASHBOARD
        showMessage("Organization created: $businessName")
      }.onFailure {
        showMessage(it.message ?: "Failed to create organization.")
      }
    }
  }

  fun updateOrganization(org: OrganizationEntity, note: String) {
    viewModelScope.launch {
      repository.updateOrganizationSettings(org, note)
      showMessage("Settings saved.")
    }
  }

  fun activateLicense(key: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.activateLicense(orgId, key)
        .onSuccess { showMessage("License activated successfully.") }
        .onFailure { showMessage(it.message ?: "Invalid license key.") }
    }
  }

  // Bills Navigation & Actions
  fun openBillDetail(billId: Long?) {
    _selectedBillIdForDetail.value = billId
  }

  fun openNewBillEditor(draftId: Long? = null) {
    _editingDraftBillId.value = draftId
    _noteCreationContext.value = null
    _showNewBillEditor.value = true
    _currentSection.value = AppSection.SALES
  }

  fun openCreditOrDebitNote(originalBillId: Long, noteType: String) {
    _noteCreationContext.value = originalBillId to noteType
    _editingDraftBillId.value = null
    _showNewBillEditor.value = true
    _selectedBillIdForDetail.value = null
    _currentSection.value = AppSection.SALES
  }

  fun closeBillEditor() {
    _showNewBillEditor.value = false
    _editingDraftBillId.value = null
    _noteCreationContext.value = null
  }

  fun saveOrIssueBill(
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
    originalBillId: Long? = null,
    originalBillNumber: String? = null,
    tenderedAmount: Double = 0.0,
    onIssued: (BillEntity) -> Unit = {}
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.saveOrIssueBill(
        orgId = orgId,
        existingDraftId = existingDraftId,
        issueNow = issueNow,
        billType = billType,
        partyId = partyId,
        buyerName = buyerName,
        buyerPan = buyerPan,
        buyerAddress = buyerAddress,
        dateBs = dateBs,
        paymentMethod = paymentMethod,
        lines = lines,
        notes = notes,
        originalBillId = originalBillId,
        originalBillNumber = originalBillNumber,
        tenderedAmount = tenderedAmount
      ).onSuccess { saved ->
        _showNewBillEditor.value = false
        _editingDraftBillId.value = null
        _noteCreationContext.value = null
        if (issueNow) {
          _selectedBillIdForDetail.value = saved.id
          showMessage("Issued ${saved.billNumber}")
        } else {
          showMessage("Draft saved.")
        }
        onIssued(saved)
      }.onFailure {
        showMessage(it.message ?: "Unable to save bill.")
      }
    }
  }

  fun discardDraft(bill: BillEntity) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.discardDraft(orgId, bill)
        .onSuccess {
          _selectedBillIdForDetail.value = null
          showMessage("Draft discarded.")
        }
        .onFailure { showMessage(it.message ?: "Cannot discard.") }
    }
  }

  fun printBill(billId: Long, thermal80mm: Boolean = false) {
    val orgId = activeOrgId.value ?: return
    val org = bundle.value.organization ?: return
    viewModelScope.launch {
      repository.recordBillPrint(orgId, billId)
        .onSuccess { updatedBill ->
          val lines = repository.getBillLines(billId)
          val html = if (thermal80mm) {
            PrintAndExportUtils.buildThermalReceiptHtml(org, updatedBill, lines)
          } else {
            PrintAndExportUtils.buildA4InvoiceHtml(org, updatedBill, lines)
          }
          PrintAndExportUtils.printHtml(
            context = getApplication(),
            jobName = "Invoice_${updatedBill.billNumber}",
            html = html
          )
        }
        .onFailure { showMessage(it.message ?: "Cannot print bill.") }
    }
  }

  fun cancelBill(billId: Long, reason: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.cancelBill(orgId, billId, reason)
        .onSuccess { showMessage("Bill ${it.billNumber} cancelled and reversed.") }
        .onFailure { showMessage(it.message ?: "Cannot cancel bill.") }
    }
  }

  fun receiveBillPayment(
    billId: Long,
    amount: Double,
    tdsDeducted: Double,
    dateBs: String,
    method: String,
    reference: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.receiveBillPayment(orgId, billId, amount, tdsDeducted, dateBs, method, reference)
        .onSuccess { showMessage("Payment recorded.") }
        .onFailure { showMessage(it.message ?: "Payment failed.") }
    }
  }

  // Parties
  fun openPartyStatement(partyId: Long?) {
    _selectedPartyIdForStatement.value = partyId
  }

  fun saveParty(
    partyId: Long?,
    name: String,
    type: String,
    pan: String,
    phone: String,
    email: String,
    address: String,
    openingBalance: Double
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.saveParty(orgId, partyId, name, type, pan, phone, email, address, openingBalance)
        .onSuccess { showMessage("Party saved.") }
        .onFailure { showMessage(it.message ?: "Failed to save party.") }
    }
  }

  fun removeParty(party: PartyEntity) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.removeParty(orgId, party)
      _selectedPartyIdForStatement.value = null
      showMessage("Party removed from active list (records preserved).")
    }
  }

  // Items & Inventory
  fun saveItem(
    itemId: Long?,
    name: String,
    sku: String,
    hsCode: String,
    unit: String,
    salePrice: Double,
    purchasePrice: Double,
    vatApplicable: Boolean,
    openingStock: Double,
    lowStockThreshold: Double,
    isService: Boolean
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.saveItem(
        orgId, itemId, name, sku, hsCode, unit, salePrice, purchasePrice, vatApplicable, openingStock, lowStockThreshold, isService
      )
        .onSuccess { showMessage("Item saved.") }
        .onFailure { showMessage(it.message ?: "Failed to save item.") }
    }
  }

  fun adjustStock(item: ItemEntity, delta: Double, reason: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.adjustStock(orgId, item, delta, reason)
        .onSuccess { showMessage("Stock adjusted.") }
        .onFailure { showMessage(it.message ?: "Adjustment failed.") }
    }
  }

  // POS Holds
  fun holdPosSale(label: String, buyerPartyId: Long?, buyerName: String, buyerPan: String, linesJson: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.holdPosSale(orgId, label, buyerPartyId, buyerName, buyerPan, linesJson)
      showMessage("Sale parked on hold.")
    }
  }

  fun deletePosHold(holdId: Long) {
    viewModelScope.launch { repository.deletePosHold(holdId) }
  }

  // Purchases
  fun openNewPurchaseEditor(open: Boolean) {
    _showNewPurchaseEditor.value = open
    if (open) _currentSection.value = AppSection.PURCHASES
  }

  fun openPurchaseDetail(purchaseId: Long?) {
    _selectedPurchaseId.value = purchaseId
  }

  fun recordPurchase(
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
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.recordPurchase(
        orgId, supplierId, supplierName, supplierPan, supplierAddress, supplierBillNo,
        dateBs, paymentMethod, isImport, customsDeclarationNo, customsDuty, exciseDuty,
        tdsCategory, tdsRatePercent, lines, remarks
      ).onSuccess {
        _showNewPurchaseEditor.value = false
        showMessage("Purchase recorded.")
      }.onFailure {
        showMessage(it.message ?: "Failed to record purchase.")
      }
    }
  }

  fun paySupplierPurchase(purchaseId: Long, amount: Double, dateBs: String, method: String, reference: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.paySupplierPurchase(orgId, purchaseId, amount, dateBs, method, reference)
        .onSuccess { showMessage("Supplier payment recorded.") }
        .onFailure { showMessage(it.message ?: "Payment failed.") }
    }
  }

  fun cancelPurchase(purchaseId: Long, reason: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.cancelPurchase(orgId, purchaseId, reason)
        .onSuccess { showMessage("Purchase cancelled.") }
        .onFailure { showMessage(it.message ?: "Cannot cancel purchase.") }
    }
  }

  // Expenses
  fun recordExpense(
    dateBs: String,
    category: String,
    paidTo: String,
    supplierPan: String,
    supplierBillNo: String,
    paidBy: String,
    amountBeforeVat: Double,
    vatClaimable: Boolean,
    tdsRatePercent: Double,
    notes: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.recordExpense(
        orgId, dateBs, category, paidTo, supplierPan, supplierBillNo, paidBy, amountBeforeVat, vatClaimable, tdsRatePercent, notes
      ).onSuccess { showMessage("Expense saved.") }
        .onFailure { showMessage(it.message ?: "Failed to save expense.") }
    }
  }

  fun cancelExpense(expenseId: Long, reason: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.cancelExpense(orgId, expenseId, reason)
        .onSuccess { showMessage("Expense cancelled.") }
        .onFailure { showMessage(it.message ?: "Cannot cancel expense.") }
    }
  }

  // Payroll
  fun saveEmployee(
    name: String,
    pan: String,
    designation: String,
    maritalStatus: String,
    basicSalary: Double,
    allowance: Double,
    ssfApplicable: Boolean
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.saveEmployee(orgId, name, pan, designation, maritalStatus, basicSalary, allowance, ssfApplicable)
        .onSuccess { showMessage("Employee added.") }
        .onFailure { showMessage(it.message ?: "Failed to add employee.") }
    }
  }

  fun runPayroll(yearBs: Int, monthIndexBs: Int, paidBy: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.runMonthlyPayroll(orgId, yearBs, monthIndexBs, paidBy)
        .onSuccess { count -> showMessage("Processed salary for $count employee(s).") }
        .onFailure { showMessage(it.message ?: "Payroll run failed.") }
    }
  }

  // Taxes
  fun recordTaxDeposit(
    taxType: String,
    periodLabel: String,
    dateBs: String,
    amount: Double,
    voucherNo: String,
    paidBy: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.recordTaxDeposit(orgId, taxType, periodLabel, dateBs, amount, voucherNo, paidBy)
        .onSuccess { showMessage("$taxType deposit recorded.") }
        .onFailure { showMessage(it.message ?: "Failed to record deposit.") }
    }
  }

  // Cash & Bank
  fun saveBankAccount(
    accountName: String,
    accountType: String,
    bankName: String,
    accountNumber: String,
    openingBalance: Double
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.saveBankAccount(orgId, accountName, accountType, bankName, accountNumber, openingBalance)
        .onSuccess { showMessage("Bank / wallet account added.") }
        .onFailure { showMessage(it.message ?: "Failed to add account.") }
    }
  }

  fun removeBankAccount(account: BankAccountEntity) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.removeBankAccount(orgId, account)
      showMessage("Account archived.")
    }
  }

  fun updateBankAccount(
    account: BankAccountEntity,
    newName: String,
    newType: String,
    newBankName: String,
    newAccountNumber: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.updateBankAccountDetails(orgId, account, newName, newType, newBankName, newAccountNumber)
        .onSuccess { showMessage("Account updated.") }
        .onFailure { showMessage(it.message ?: "Failed to update account.") }
    }
  }

  fun recordCashBankTxn(
    dateBs: String,
    txnType: String,
    bankAccountId: Long?,
    bankLabel: String,
    counterpartyLabel: String,
    useCashInsteadOfBank: Boolean,
    amount: Double,
    reference: String,
    notes: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.recordCashBankTxn(
        orgId, dateBs, txnType, bankAccountId, bankLabel, counterpartyLabel, useCashInsteadOfBank, amount, reference, notes
      )
        .onSuccess { showMessage("Cash & Bank entry recorded.") }
        .onFailure { showMessage(it.message ?: "Failed to record entry.") }
    }
  }

  fun cancelCashBankTxn(txnId: Long, reason: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.cancelCashBankTxn(orgId, txnId, reason)
        .onSuccess { showMessage("Cash & Bank entry reversed.") }
        .onFailure { showMessage(it.message ?: "Cannot reverse entry.") }
    }
  }

  // Fixed Assets
  fun addFixedAsset(
    assetCode: String,
    name: String,
    taxBlock: String,
    depreciationRate: Double,
    purchaseDateBs: String,
    cost: Double,
    salvageValue: Double,
    vendorName: String,
    billNo: String,
    paymentMethod: String,
    notes: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.addFixedAsset(
        orgId, assetCode, name, taxBlock, depreciationRate, purchaseDateBs, cost, salvageValue, vendorName, billNo, paymentMethod, notes
      )
        .onSuccess { showMessage("Fixed asset capitalized.") }
        .onFailure { showMessage(it.message ?: "Failed to save fixed asset.") }
    }
  }

  fun runDepreciation(assetId: Long?, periodLabel: String, dateBs: String) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.runFixedAssetDepreciation(orgId, assetId, periodLabel, dateBs)
        .onSuccess { count -> showMessage("Depreciation posted for $count asset(s).") }
        .onFailure { showMessage(it.message ?: "Depreciation failed.") }
    }
  }

  fun disposeFixedAsset(
    assetId: Long,
    disposalDateBs: String,
    disposalAmount: Double,
    settlementMethod: String,
    reason: String
  ) {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.disposeFixedAsset(orgId, assetId, disposalDateBs, disposalAmount, settlementMethod, reason)
        .onSuccess { showMessage("Asset disposed and gain/loss posted.") }
        .onFailure { showMessage(it.message ?: "Disposal failed.") }
    }
  }

  // CBMS & Backups
  fun syncCbmsNow() {
    val orgId = activeOrgId.value ?: return
    viewModelScope.launch {
      repository.syncPendingCbms(orgId)
        .onSuccess { showMessage(it) }
        .onFailure { showMessage(it.message ?: "CBMS sync failed.") }
    }
  }

  fun createManualBackup() {
    val orgId = activeOrgId.value
    viewModelScope.launch {
      val info = backupManager.createBackup("manual")
      refreshBackups()
      if (info != null) {
        if (orgId != null) repository.logBackupAction(orgId, "BACKUP", "Manual backup: ${info.fileName}")
        showMessage("Backup saved: ${info.fileName}")
      } else {
        showMessage("Database not initialized yet.")
      }
    }
  }

  fun exportBackupToUri(info: BackupFileInfo?, uri: Uri) {
    val orgId = activeOrgId.value
    viewModelScope.launch {
      val ok = if (info != null) {
        backupManager.exportBackupToUri(info.file, uri)
      } else {
        backupManager.exportCurrentDatabaseToUri(uri)
      }
      if (ok) {
        if (orgId != null) repository.logBackupAction(orgId, "BACKUP", "Exported SQLite backup file")
        showMessage("Backup exported successfully.")
      } else {
        showMessage("Failed to export backup.")
      }
    }
  }

  fun restoreBackupFromFile(info: BackupFileInfo) {
    val orgId = activeOrgId.value
    viewModelScope.launch {
      backupManager.restoreFromFile(info.file)
        .onSuccess {
          refreshBackups()
          if (orgId != null) repository.logBackupAction(orgId, "RESTORE", "Restored from ${info.fileName}")
          showMessage("Database restored from ${info.fileName}.")
        }
        .onFailure { showMessage(it.message ?: "Restore failed.") }
    }
  }

  fun restoreBackupFromUri(uri: Uri) {
    val orgId = activeOrgId.value
    viewModelScope.launch {
      backupManager.restoreFromUri(uri)
        .onSuccess {
          refreshBackups()
          if (orgId != null) repository.logBackupAction(orgId, "RESTORE", "Restored from external SQLite file")
          showMessage("Database restored from selected file.")
        }
        .onFailure { showMessage(it.message ?: "Invalid backup file.") }
    }
  }
}
