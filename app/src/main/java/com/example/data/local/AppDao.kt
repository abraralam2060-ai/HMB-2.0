package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
  // Organizations
  @Query("SELECT * FROM organizations ORDER BY id ASC")
  fun observeOrganizations(): Flow<List<OrganizationEntity>>

  @Query("SELECT * FROM organizations WHERE id = :orgId")
  fun observeOrganization(orgId: Long): Flow<OrganizationEntity?>

  @Query("SELECT * FROM organizations WHERE id = :orgId")
  suspend fun getOrganizationById(orgId: Long): OrganizationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrganization(org: OrganizationEntity): Long

  @Update
  suspend fun updateOrganization(org: OrganizationEntity)

  // Parties
  @Query("SELECT * FROM parties WHERE organizationId = :orgId AND isRemoved = 0 ORDER BY name ASC")
  fun observeParties(orgId: Long): Flow<List<PartyEntity>>

  @Query("SELECT * FROM parties WHERE organizationId = :orgId ORDER BY name ASC")
  fun observeAllPartiesIncludingRemoved(orgId: Long): Flow<List<PartyEntity>>

  @Query("SELECT * FROM parties WHERE id = :partyId")
  suspend fun getPartyById(partyId: Long): PartyEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertParty(party: PartyEntity): Long

  @Update
  suspend fun updateParty(party: PartyEntity)

  @Query("UPDATE parties SET isRemoved = 1 WHERE id = :partyId")
  suspend fun softDeleteParty(partyId: Long)

  // Items
  @Query("SELECT * FROM items WHERE organizationId = :orgId AND isRemoved = 0 ORDER BY name ASC")
  fun observeItems(orgId: Long): Flow<List<ItemEntity>>

  @Query("SELECT * FROM items WHERE id = :itemId")
  suspend fun getItemById(itemId: Long): ItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: ItemEntity): Long

  @Update
  suspend fun updateItem(item: ItemEntity)

  @Query("UPDATE items SET currentStock = :newStock WHERE id = :itemId")
  suspend fun updateItemStock(itemId: Long, newStock: Double)

  @Query("UPDATE items SET isRemoved = 1 WHERE id = :itemId")
  suspend fun softDeleteItem(itemId: Long)

  // Stock Movements
  @Query("SELECT * FROM stock_movements WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeStockMovements(orgId: Long): Flow<List<StockMovementEntity>>

  @Query("SELECT * FROM stock_movements WHERE itemId = :itemId ORDER BY createdAtMillis DESC, id DESC")
  fun observeItemMovements(itemId: Long): Flow<List<StockMovementEntity>>

  @Insert
  suspend fun insertStockMovement(movement: StockMovementEntity): Long

  // Bills & Lines
  @Query("SELECT * FROM bills WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeBills(orgId: Long): Flow<List<BillEntity>>

  @Query("SELECT * FROM bills WHERE id = :billId")
  fun observeBill(billId: Long): Flow<BillEntity?>

  @Query("SELECT * FROM bills WHERE id = :billId")
  suspend fun getBillById(billId: Long): BillEntity?

  @Query("SELECT * FROM bills WHERE organizationId = :orgId AND billNumber = :billNumber LIMIT 1")
  suspend fun getBillByNumber(orgId: Long, billNumber: String): BillEntity?

  @Query("SELECT * FROM bills WHERE organizationId = :orgId AND status != 'DRAFT' AND cbmsSynced = 0")
  suspend fun getUnsyncedBills(orgId: Long): List<BillEntity>

  @Query("SELECT COUNT(*) FROM bills WHERE originalBillId = :billId AND status = 'ISSUED'")
  suspend fun countActiveNotesForBill(billId: Long): Int

  @Query(
    """
    SELECT billNumber FROM bills
    WHERE organizationId = :orgId AND fiscalYear = :fiscalYear
      AND status != 'DRAFT'
      AND billType IN ('TAX_INVOICE', 'ABBREVIATED_TAX_INVOICE', 'PAN_INVOICE')
    """
  )
  suspend fun getIssuedInvoiceNumbersForFiscalYear(orgId: Long, fiscalYear: String): List<String>

  @Query(
    """
    SELECT billNumber FROM bills
    WHERE organizationId = :orgId AND fiscalYear = :fiscalYear
      AND status != 'DRAFT'
      AND billType = :billType
    """
  )
  suspend fun getIssuedNoteNumbersForFiscalYear(orgId: Long, fiscalYear: String, billType: String): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBill(bill: BillEntity): Long

  @Update
  suspend fun updateBill(bill: BillEntity)

  @Query("DELETE FROM bills WHERE id = :billId AND status = 'DRAFT'")
  suspend fun deleteDraftBill(billId: Long)

  @Query("SELECT * FROM bill_lines WHERE organizationId = :orgId")
  fun observeAllBillLines(orgId: Long): Flow<List<BillLineEntity>>

  @Query("SELECT * FROM bill_lines WHERE billId = :billId ORDER BY id ASC")
  suspend fun getBillLines(billId: Long): List<BillLineEntity>

  @Query("SELECT * FROM bill_lines WHERE billId = :billId ORDER BY id ASC")
  fun observeBillLines(billId: Long): Flow<List<BillLineEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBillLines(lines: List<BillLineEntity>)

  @Query("DELETE FROM bill_lines WHERE billId = :billId")
  suspend fun deleteBillLines(billId: Long)

  // POS Holds
  @Query("SELECT * FROM pos_holds WHERE organizationId = :orgId ORDER BY createdAtMillis DESC")
  fun observePosHolds(orgId: Long): Flow<List<PosHoldEntity>>

  @Insert
  suspend fun insertPosHold(hold: PosHoldEntity): Long

  @Query("DELETE FROM pos_holds WHERE id = :holdId")
  suspend fun deletePosHold(holdId: Long)

  // Payments
  @Query("SELECT * FROM payments WHERE organizationId = :orgId AND isRemoved = 0 ORDER BY createdAtMillis DESC, id DESC")
  fun observePayments(orgId: Long): Flow<List<PaymentEntity>>

  @Insert
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Query("UPDATE payments SET isRemoved = 1 WHERE billId = :billId")
  suspend fun softDeletePaymentsForBill(billId: Long)

  @Query("UPDATE payments SET isRemoved = 1 WHERE purchaseId = :purchaseId")
  suspend fun softDeletePaymentsForPurchase(purchaseId: Long)

  // Purchases & Lines
  @Query("SELECT * FROM purchases WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observePurchases(orgId: Long): Flow<List<PurchaseEntity>>

  @Query("SELECT * FROM purchases WHERE id = :purchaseId")
  suspend fun getPurchaseById(purchaseId: Long): PurchaseEntity?

  @Query("SELECT * FROM purchase_lines WHERE purchaseId = :purchaseId ORDER BY id ASC")
  suspend fun getPurchaseLines(purchaseId: Long): List<PurchaseLineEntity>

  @Query("SELECT * FROM purchase_lines WHERE purchaseId = :purchaseId ORDER BY id ASC")
  fun observePurchaseLines(purchaseId: Long): Flow<List<PurchaseLineEntity>>

  @Insert
  suspend fun insertPurchase(purchase: PurchaseEntity): Long

  @Update
  suspend fun updatePurchase(purchase: PurchaseEntity)

  @Insert
  suspend fun insertPurchaseLines(lines: List<PurchaseLineEntity>)

  // Expenses
  @Query("SELECT * FROM expenses WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeExpenses(orgId: Long): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE id = :expenseId")
  suspend fun getExpenseById(expenseId: Long): ExpenseEntity?

  @Insert
  suspend fun insertExpense(expense: ExpenseEntity): Long

  @Update
  suspend fun updateExpense(expense: ExpenseEntity)

  // Payroll
  @Query("SELECT * FROM employees WHERE organizationId = :orgId ORDER BY name ASC")
  fun observeEmployees(orgId: Long): Flow<List<EmployeeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEmployee(employee: EmployeeEntity): Long

  @Update
  suspend fun updateEmployee(employee: EmployeeEntity)

  @Query("SELECT * FROM payroll_runs WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observePayrollRuns(orgId: Long): Flow<List<PayrollRunEntity>>

  @Insert
  suspend fun insertPayrollRun(run: PayrollRunEntity): Long

  // Tax Deposits
  @Query("SELECT * FROM tax_deposits WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeTaxDeposits(orgId: Long): Flow<List<TaxDepositEntity>>

  @Insert
  suspend fun insertTaxDeposit(deposit: TaxDepositEntity): Long

  // Accounts & Double-Entry Journals
  @Query("SELECT * FROM accounts WHERE organizationId = :orgId ORDER BY code ASC")
  fun observeAccounts(orgId: Long): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE organizationId = :orgId ORDER BY code ASC")
  suspend fun getAccounts(orgId: Long): List<AccountEntity>

  @Insert
  suspend fun insertAccounts(accounts: List<AccountEntity>)

  @Query("SELECT * FROM journal_entries WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeJournalEntries(orgId: Long): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_lines WHERE organizationId = :orgId ORDER BY id ASC")
  fun observeJournalLines(orgId: Long): Flow<List<JournalLineEntity>>

  @Insert
  suspend fun insertJournalEntry(entry: JournalEntryEntity): Long

  @Insert
  suspend fun insertJournalLines(lines: List<JournalLineEntity>)

  // Activity Log (Append-Only Audit Trail - never updated or deleted!)
  @Query("SELECT * FROM activity_logs WHERE organizationId = :orgId ORDER BY timestampMillis DESC, id DESC")
  fun observeActivityLogs(orgId: Long): Flow<List<ActivityLogEntity>>

  @Insert
  suspend fun insertActivityLog(log: ActivityLogEntity): Long

  // CBMS Logs
  @Query("SELECT * FROM cbms_logs WHERE organizationId = :orgId ORDER BY attemptedAtMillis DESC, id DESC")
  fun observeCbmsLogs(orgId: Long): Flow<List<CbmsLogEntity>>

  @Insert
  suspend fun insertCbmsLog(log: CbmsLogEntity): Long

  // Cash & Bank
  @Query("SELECT * FROM bank_accounts WHERE organizationId = :orgId AND isRemoved = 0 ORDER BY accountName ASC, id ASC")
  fun observeBankAccounts(orgId: Long): Flow<List<BankAccountEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBankAccount(account: BankAccountEntity): Long

  @Query("UPDATE bank_accounts SET isRemoved = 1 WHERE id = :accountId")
  suspend fun softDeleteBankAccount(accountId: Long)

  @Query("SELECT * FROM cash_bank_txns WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeCashBankTxns(orgId: Long): Flow<List<CashBankTxnEntity>>

  @Query("SELECT * FROM cash_bank_txns WHERE id = :txnId")
  suspend fun getCashBankTxnById(txnId: Long): CashBankTxnEntity?

  @Insert
  suspend fun insertCashBankTxn(txn: CashBankTxnEntity): Long

  @Update
  suspend fun updateCashBankTxn(txn: CashBankTxnEntity)

  // Fixed Assets & Depreciation
  @Query("SELECT * FROM fixed_assets WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeFixedAssets(orgId: Long): Flow<List<FixedAssetEntity>>

  @Query("SELECT * FROM fixed_assets WHERE id = :assetId")
  suspend fun getFixedAssetById(assetId: Long): FixedAssetEntity?

  @Insert
  suspend fun insertFixedAsset(asset: FixedAssetEntity): Long

  @Update
  suspend fun updateFixedAsset(asset: FixedAssetEntity)

  @Query("SELECT * FROM depreciation_runs WHERE organizationId = :orgId ORDER BY createdAtMillis DESC, id DESC")
  fun observeDepreciationRuns(orgId: Long): Flow<List<DepreciationRunEntity>>

  @Insert
  suspend fun insertDepreciationRun(run: DepreciationRunEntity): Long
}

