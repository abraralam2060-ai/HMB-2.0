package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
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
import com.example.data.local.PurchaseLineEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.TaxDepositEntity
import com.example.data.remote.CbmsApiClient
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.math.max

data class BillLineDraft(
  val itemId: Long? = null,
  val description: String,
  val hsCode: String = "",
  val unit: String = "Pcs",
  val quantity: Double = 1.0,
  val rate: Double = 0.0,
  val discountPercent: Double = 0.0,
  val vatRate: Double = 13.0,
  val isService: Boolean = false
) {
  val grossAmount: Double get() = CurrencyUtils.round2(quantity * rate)
  val discountAmount: Double get() = CurrencyUtils.round2(grossAmount * (discountPercent / 100.0))
  val taxableAmount: Double get() = CurrencyUtils.round2(max(0.0, grossAmount - discountAmount))
  val vatAmount: Double get() = CurrencyUtils.round2(taxableAmount * (vatRate / 100.0))
  val lineTotal: Double get() = CurrencyUtils.round2(taxableAmount + vatAmount)
}

class BusinessRepository(
  private val db: AppDatabase,
  private val prefs: PreferencesManager,
  private val cbmsClient: CbmsApiClient
) {
  private val dao = db.appDao()

  val organizationsFlow: Flow<List<OrganizationEntity>> = dao.observeOrganizations()
  val activeOrgIdFlow: Flow<Long?> = prefs.activeOrgIdFlow

  fun observeOrganization(orgId: Long) = dao.observeOrganization(orgId)
  fun observeParties(orgId: Long) = dao.observeParties(orgId)
  fun observeAllPartiesIncludingRemoved(orgId: Long) = dao.observeAllPartiesIncludingRemoved(orgId)
  fun observeItems(orgId: Long) = dao.observeItems(orgId)
  fun observeStockMovements(orgId: Long) = dao.observeStockMovements(orgId)
  fun observeItemMovements(itemId: Long) = dao.observeItemMovements(itemId)
  fun observeBills(orgId: Long) = dao.observeBills(orgId)
  fun observeBill(billId: Long) = dao.observeBill(billId)
  fun observeBillLines(billId: Long) = dao.observeBillLines(billId)
  fun observeAllBillLines(orgId: Long) = dao.observeAllBillLines(orgId)
  fun observePosHolds(orgId: Long) = dao.observePosHolds(orgId)
  fun observePayments(orgId: Long) = dao.observePayments(orgId)
  fun observePurchases(orgId: Long) = dao.observePurchases(orgId)
  fun observePurchaseLines(purchaseId: Long) = dao.observePurchaseLines(purchaseId)
  fun observeExpenses(orgId: Long) = dao.observeExpenses(orgId)
  fun observeEmployees(orgId: Long) = dao.observeEmployees(orgId)
  fun observePayrollRuns(orgId: Long) = dao.observePayrollRuns(orgId)
  fun observeTaxDeposits(orgId: Long) = dao.observeTaxDeposits(orgId)
  fun observeAccounts(orgId: Long) = dao.observeAccounts(orgId)
  fun observeJournalEntries(orgId: Long) = dao.observeJournalEntries(orgId)
  fun observeJournalLines(orgId: Long) = dao.observeJournalLines(orgId)
  fun observeActivityLogs(orgId: Long) = dao.observeActivityLogs(orgId)
  fun observeCbmsLogs(orgId: Long) = dao.observeCbmsLogs(orgId)
  fun observeBankAccounts(orgId: Long) = dao.observeBankAccounts(orgId)
  fun observeCashBankTxns(orgId: Long) = dao.observeCashBankTxns(orgId)
  fun observeFixedAssets(orgId: Long) = dao.observeFixedAssets(orgId)
  fun observeDepreciationRuns(orgId: Long) = dao.observeDepreciationRuns(orgId)

  suspend fun getBillLines(billId: Long) = dao.getBillLines(billId)
  suspend fun getPurchaseLines(purchaseId: Long) = dao.getPurchaseLines(purchaseId)

  suspend fun setActiveOrgId(orgId: Long?) = prefs.setActiveOrgId(orgId)
  suspend fun getOrCreateDeviceId(): String = prefs.getOrCreateDeviceId()

  suspend fun createOrganization(
    businessName: String,
    panVatNumber: String,
    phone: String,
    address: String,
    isVatRegistered: Boolean
  ): Result<Long> {
    val cleanPan = panVatNumber.trim()
    if (businessName.isBlank()) return Result.failure(IllegalArgumentException("Business name is required."))
    if (!cleanPan.matches(Regex("^\\d{9}$"))) {
      return Result.failure(IllegalArgumentException("PAN / VAT number must be exactly 9 digits."))
    }

    val orgId = db.withTransaction {
      val id = dao.insertOrganization(
        OrganizationEntity(
          businessName = businessName.trim(),
          panVatNumber = cleanPan,
          phone = phone.trim(),
          address = address.trim(),
          isVatRegistered = isVatRegistered
        )
      )
      val defaultAccounts = listOf(
        AccountEntity(organizationId = id, code = "1010", name = "Cash in Hand", type = "Asset"),
        AccountEntity(organizationId = id, code = "1020", name = "Bank Account", type = "Asset"),
        AccountEntity(organizationId = id, code = "1030", name = "Accounts Receivable", type = "Asset"),
        AccountEntity(organizationId = id, code = "1040", name = "Inventory / Stock", type = "Asset"),
        AccountEntity(organizationId = id, code = "1060", name = "VAT Receivable (Input VAT)", type = "Asset"),
        AccountEntity(organizationId = id, code = "1070", name = "Advance Tax / TDS Receivable", type = "Asset"),
        AccountEntity(organizationId = id, code = "1080", name = "Fixed Assets", type = "Asset"),
        AccountEntity(organizationId = id, code = "1085", name = "Accumulated Depreciation", type = "Asset"),
        AccountEntity(organizationId = id, code = "2010", name = "Accounts Payable", type = "Liability"),
        AccountEntity(organizationId = id, code = "2020", name = "VAT Payable", type = "Liability"),
        AccountEntity(organizationId = id, code = "2030", name = "TDS Payable", type = "Liability"),
        AccountEntity(organizationId = id, code = "2040", name = "SSF / Provident Fund Payable", type = "Liability"),
        AccountEntity(organizationId = id, code = "2050", name = "Loans & Deposits Payable", type = "Liability"),
        AccountEntity(organizationId = id, code = "3010", name = "Owner Capital", type = "Equity"),
        AccountEntity(organizationId = id, code = "4010", name = "Sales Revenue", type = "Revenue"),
        AccountEntity(organizationId = id, code = "4020", name = "Service Revenue", type = "Revenue"),
        AccountEntity(organizationId = id, code = "5010", name = "Cost of Goods Sold", type = "Expense"),
        AccountEntity(organizationId = id, code = "5030", name = "Operating & Rent Expense", type = "Expense"),
        AccountEntity(organizationId = id, code = "5040", name = "Salary & Payroll Expense", type = "Expense"),
        AccountEntity(organizationId = id, code = "5050", name = "Depreciation Expense", type = "Expense")
      )
      dao.insertAccounts(defaultAccounts)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = id,
          action = "CREATE",
          recordTitle = "Organization",
          details = "Created ${businessName.trim()} (PAN/VAT: $cleanPan, VAT=${if (isVatRegistered) "Yes" else "PAN-only"})"
        )
      )
      id
    }
    prefs.setActiveOrgId(orgId)
    return Result.success(orgId)
  }

  suspend fun updateOrganizationSettings(org: OrganizationEntity, detailsNote: String) {
    db.withTransaction {
      dao.updateOrganization(org)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = org.id,
          action = "SETTINGS",
          recordTitle = org.businessName,
          details = detailsNote
        )
      )
    }
  }

  suspend fun activateLicense(orgId: Long, key: String): Result<Unit> {
    val normalized = key.trim().uppercase()
    if (!normalized.matches(Regex("^(IRDB|HMB)-[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}$"))) {
      return Result.failure(IllegalArgumentException("Enter a valid key (e.g. IRDB-XXXX-XXXX-XXXX-XXXX)."))
    }
    val org = dao.getOrganizationById(orgId) ?: return Result.failure(IllegalStateException("Organization not found."))
    db.withTransaction {
      dao.updateOrganization(org.copy(licenseKey = normalized, isLicenseActivated = true))
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "SETTINGS",
          recordTitle = "License",
          details = "Activated license key ${normalized.take(9)}****"
        )
      )
    }
    return Result.success(Unit)
  }

  fun isTrialOrLicenseActive(org: OrganizationEntity): Boolean {
    if (org.isLicenseActivated) return true
    val elapsedDays = ((System.currentTimeMillis() - org.trialStartedAtMillis) / 86_400_000L).toInt()
    return elapsedDays < 30
  }

  fun trialDaysRemaining(org: OrganizationEntity): Int {
    val elapsedDays = ((System.currentTimeMillis() - org.trialStartedAtMillis) / 86_400_000L).toInt()
    return (30 - elapsedDays).coerceAtLeast(0)
  }

  // Parties
  suspend fun saveParty(
    orgId: Long,
    partyId: Long?,
    name: String,
    type: String,
    pan: String,
    phone: String,
    email: String,
    address: String,
    openingBalance: Double
  ): Result<Long> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Party name is required."))
    val cleanPan = pan.trim()
    if (cleanPan.isNotEmpty() && !cleanPan.matches(Regex("^\\d{9}$"))) {
      return Result.failure(IllegalArgumentException("PAN must be 9 digits if provided."))
    }
    val id = db.withTransaction {
      val existing = partyId?.let { dao.getPartyById(it) }
      val entity = if (existing != null) {
        existing.copy(
          name = name.trim(),
          type = type,
          pan = cleanPan,
          phone = phone.trim(),
          email = email.trim(),
          address = address.trim(),
          openingBalance = CurrencyUtils.round2(openingBalance)
        )
      } else {
        PartyEntity(
          organizationId = orgId,
          name = name.trim(),
          type = type,
          pan = cleanPan,
          phone = phone.trim(),
          email = email.trim(),
          address = address.trim(),
          openingBalance = CurrencyUtils.round2(openingBalance)
        )
      }
      val savedId = dao.insertParty(entity)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = if (existing == null) "CREATE" else "UPDATE",
          recordTitle = "Party #$savedId",
          details = "${entity.name} ($type)${if (cleanPan.isNotEmpty()) ", PAN: $cleanPan" else ""}"
        )
      )
      savedId
    }
    return Result.success(id)
  }

  suspend fun removeParty(orgId: Long, party: PartyEntity) {
    db.withTransaction {
      dao.softDeleteParty(party.id)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "REMOVE",
          recordTitle = "Party #${party.id}",
          details = "Hidden from active list (records preserved): ${party.name}"
        )
      )
    }
  }

  // Items & Inventory
  suspend fun saveItem(
    orgId: Long,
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
  ): Result<Long> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Item name is required."))
    val id = db.withTransaction {
      val existing = itemId?.let { dao.getItemById(it) }
      val savedId = if (existing != null) {
        dao.updateItem(
          existing.copy(
            name = name.trim(),
            sku = sku.trim(),
            hsCode = hsCode.trim(),
            unit = unit.trim().ifEmpty { if (isService) "Job" else "Pcs" },
            salePrice = CurrencyUtils.round2(salePrice),
            purchasePrice = CurrencyUtils.round2(purchasePrice),
            vatApplicable = vatApplicable,
            lowStockThreshold = lowStockThreshold,
            isService = isService
          )
        )
        existing.id
      } else {
        val stock = if (isService) 0.0 else max(0.0, openingStock)
        val insertedId = dao.insertItem(
          ItemEntity(
            organizationId = orgId,
            name = name.trim(),
            sku = sku.trim(),
            hsCode = hsCode.trim(),
            unit = unit.trim().ifEmpty { if (isService) "Job" else "Pcs" },
            salePrice = CurrencyUtils.round2(salePrice),
            purchasePrice = CurrencyUtils.round2(purchasePrice),
            vatApplicable = vatApplicable,
            openingStock = stock,
            currentStock = stock,
            lowStockThreshold = lowStockThreshold,
            isService = isService
          )
        )
        if (!isService && stock > 0.0) {
          val todayBs = BikramSambat.todayBs().toIsoBs()
          dao.insertStockMovement(
            StockMovementEntity(
              organizationId = orgId,
              itemId = insertedId,
              itemName = name.trim(),
              movementType = "OPENING",
              quantityDelta = stock,
              balanceAfter = stock,
              referenceNo = "OPENING",
              reason = "Opening stock",
              dateBs = todayBs
            )
          )
          val stockValue = CurrencyUtils.round2(stock * purchasePrice)
          if (stockValue > 0.0) {
            postJournal(
              orgId = orgId,
              dateBs = todayBs,
              refType = "ITEM",
              refId = insertedId,
              refNo = "OPENING",
              description = "Opening stock: ${name.trim()}",
              lines = listOf(
                Triple("1040", "Inventory / Stock", stockValue to 0.0),
                Triple("3010", "Owner Capital", 0.0 to stockValue)
              )
            )
          }
        }
        insertedId
      }
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = if (existing == null) "CREATE" else "UPDATE",
          recordTitle = "Item #$savedId",
          details = "${name.trim()}, price: ${CurrencyUtils.formatNpr(salePrice)}"
        )
      )
      savedId
    }
    return Result.success(id)
  }

  suspend fun adjustStock(
    orgId: Long,
    item: ItemEntity,
    quantityDelta: Double,
    reason: String
  ): Result<Unit> {
    if (item.isService) return Result.failure(IllegalArgumentException("Services do not track stock."))
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("A written reason is required for stock adjustments."))
    if (quantityDelta == 0.0) return Result.failure(IllegalArgumentException("Adjustment quantity cannot be zero."))
    val newStock = CurrencyUtils.round2(item.currentStock + quantityDelta)
    if (newStock < 0.0) return Result.failure(IllegalArgumentException("Stock cannot become negative."))

    db.withTransaction {
      val todayBs = BikramSambat.todayBs().toIsoBs()
      dao.updateItemStock(item.id, newStock)
      dao.insertStockMovement(
        StockMovementEntity(
          organizationId = orgId,
          itemId = item.id,
          itemName = item.name,
          movementType = "ADJUSTMENT",
          quantityDelta = quantityDelta,
          balanceAfter = newStock,
          referenceNo = "ADJ",
          reason = reason.trim(),
          dateBs = todayBs
        )
      )
      val value = CurrencyUtils.round2(kotlin.math.abs(quantityDelta) * item.purchasePrice)
      if (value > 0.0) {
        val journalLines = if (quantityDelta > 0) {
          listOf(
            Triple("1040", "Inventory / Stock", value to 0.0),
            Triple("5010", "Cost of Goods Sold", 0.0 to value)
          )
        } else {
          listOf(
            Triple("5010", "Cost of Goods Sold", value to 0.0),
            Triple("1040", "Inventory / Stock", 0.0 to value)
          )
        }
        postJournal(
          orgId = orgId,
          dateBs = todayBs,
          refType = "STOCK_ADJ",
          refId = item.id,
          refNo = "ADJ-${item.id}",
          description = "Stock adjustment (${item.name}): ${reason.trim()}",
          lines = journalLines
        )
      }
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "ADJUST",
          recordTitle = item.name,
          details = "delta: $quantityDelta ${item.unit}, new stock: $newStock, reason: ${reason.trim()}"
        )
      )
    }
    return Result.success(Unit)
  }

  // Bills: Save Draft or Issue
  suspend fun saveOrIssueBill(
    orgId: Long,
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
    tenderedAmount: Double = 0.0
  ): Result<BillEntity> {
    val org = dao.getOrganizationById(orgId) ?: return Result.failure(IllegalStateException("Organization not found."))
    if (issueNow && !isTrialOrLicenseActive(org)) {
      return Result.failure(IllegalStateException("30-day free trial ended. Activate a license in Settings -> License to issue new bills."))
    }
    if (lines.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one line item."))
    val validLines = lines.filter { it.description.isNotBlank() && it.quantity > 0.0 }
    if (validLines.isEmpty()) return Result.failure(IllegalArgumentException("Line items must have description and positive quantity."))

    val effectiveBillType = if (!org.isVatRegistered && billType in listOf("TAX_INVOICE", "ABBREVIATED_TAX_INVOICE")) {
      "PAN_INVOICE"
    } else {
      billType
    }

    val bsParsed = BikramSambat.parseIsoBs(dateBs)
      ?: return Result.failure(IllegalArgumentException("Invalid BS date format (use YYYY-MM-DD)."))
    val fiscalYear = bsParsed.fiscalYearCode()
    val dateAd = BikramSambat.bsToAdIso(dateBs)

    val subtotal = CurrencyUtils.round2(validLines.sumOf { it.grossAmount })
    val discountTotal = CurrencyUtils.round2(validLines.sumOf { it.discountAmount })
    val taxableAmount = CurrencyUtils.round2(validLines.filter { it.vatRate > 0.0 }.sumOf { it.taxableAmount })
    val nonTaxableAmount = CurrencyUtils.round2(validLines.filter { it.vatRate == 0.0 }.sumOf { it.taxableAmount })
    val vatAmount = if (org.isVatRegistered) CurrencyUtils.round2(validLines.sumOf { it.vatAmount }) else 0.0
    val totalAmount = CurrencyUtils.round2(taxableAmount + nonTaxableAmount + vatAmount)

    if (effectiveBillType == "ABBREVIATED_TAX_INVOICE" && totalAmount > 10_000.0) {
      return Result.failure(
        IllegalArgumentException("Abbreviated tax invoices cannot exceed Rs 10,000.00 (IRD rule). Switch to a full Tax Invoice.")
      )
    }

    val resolvedBuyerName = buyerName.trim().ifBlank {
      if (effectiveBillType == "ABBREVIATED_TAX_INVOICE") "Cash customer" else ""
    }
    if (resolvedBuyerName.isBlank()) {
      return Result.failure(IllegalArgumentException("Customer name is required."))
    }

    val cleanBuyerPan = buyerPan.trim()
    if (cleanBuyerPan.isNotEmpty() && !cleanBuyerPan.matches(Regex("^\\d{9}$"))) {
      return Result.failure(IllegalArgumentException("Customer PAN must be 9 digits if provided."))
    }

    val savedBill = db.withTransaction {
      val now = System.currentTimeMillis()
      val billNumber = if (!issueNow) {
        "DRAFT"
      } else {
        allocateNextBillNumber(orgId, fiscalYear, effectiveBillType)
      }

      val status = if (issueNow) "ISSUED" else "DRAFT"
      val isCredit = paymentMethod.equals("Credit", ignoreCase = true)
      val paidAmount = if (issueNow && !isCredit && effectiveBillType != "CREDIT_NOTE") totalAmount else 0.0

      val entity = BillEntity(
        id = existingDraftId ?: 0L,
        organizationId = orgId,
        fiscalYear = fiscalYear,
        billNumber = billNumber,
        billType = effectiveBillType,
        status = status,
        partyId = partyId,
        buyerName = resolvedBuyerName,
        buyerPan = cleanBuyerPan,
        buyerAddress = buyerAddress.trim(),
        dateBs = dateBs,
        dateAd = dateAd,
        paymentMethod = paymentMethod,
        subtotal = subtotal,
        discountTotal = discountTotal,
        taxableAmount = taxableAmount,
        nonTaxableAmount = nonTaxableAmount,
        vatAmount = vatAmount,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        tenderedAmount = tenderedAmount,
        notes = notes.trim(),
        originalBillId = originalBillId,
        originalBillNumber = originalBillNumber,
        printCount = 0,
        isActive = true,
        issuedBy = "owner",
        issuedAtMillis = if (issueNow) now else null,
        createdAtMillis = now
      )

      val billId = dao.insertBill(entity)
      dao.deleteBillLines(billId)
      val lineEntities = validLines.map { line ->
        val lineVatRate = if (org.isVatRegistered) line.vatRate else 0.0
        val lineVat = CurrencyUtils.round2(line.taxableAmount * (lineVatRate / 100.0))
        BillLineEntity(
          billId = billId,
          organizationId = orgId,
          itemId = line.itemId,
          description = line.description.trim(),
          hsCode = line.hsCode.trim(),
          unit = line.unit.trim().ifEmpty { "Pcs" },
          quantity = line.quantity,
          rate = CurrencyUtils.round2(line.rate),
          discountPercent = line.discountPercent,
          vatRate = lineVatRate,
          taxableAmount = line.taxableAmount,
          vatAmount = lineVat,
          lineTotal = CurrencyUtils.round2(line.taxableAmount + lineVat)
        )
      }
      dao.insertBillLines(lineEntities)

      if (!issueNow) {
        dao.insertActivityLog(
          ActivityLogEntity(
            organizationId = orgId,
            action = "DRAFT",
            recordTitle = "Bill #$billId",
            details = "Saved draft for $resolvedBuyerName, total: ${CurrencyUtils.formatNpr(totalAmount)}"
          )
        )
        return@withTransaction entity.copy(id = billId)
      }

      // Issue effects: Stock + Double-Entry Journal + Payment + Activity Log
      var cogsTotal = 0.0
      var serviceRevenue = 0.0
      var goodsRevenue = 0.0

      for (line in lineEntities) {
        val item = line.itemId?.let { dao.getItemById(it) }
        val isServiceLine = item?.isService == true
        if (isServiceLine) {
          serviceRevenue += line.taxableAmount
        } else {
          goodsRevenue += line.taxableAmount
        }
        if (item != null && !item.isService) {
          val qtyDelta = if (effectiveBillType == "CREDIT_NOTE") line.quantity else -line.quantity
          val newStock = CurrencyUtils.round2(item.currentStock + qtyDelta)
          dao.updateItemStock(item.id, newStock)
          dao.insertStockMovement(
            StockMovementEntity(
              organizationId = orgId,
              itemId = item.id,
              itemName = item.name,
              movementType = if (effectiveBillType == "CREDIT_NOTE") "CREDIT_NOTE" else "SALE",
              quantityDelta = qtyDelta,
              balanceAfter = newStock,
              referenceNo = billNumber,
              reason = if (effectiveBillType == "CREDIT_NOTE") "Sales return ($billNumber)" else "Issued bill ($billNumber)",
              dateBs = dateBs
            )
          )
          cogsTotal += CurrencyUtils.round2(line.quantity * item.purchasePrice)
        }
      }

      goodsRevenue = CurrencyUtils.round2(goodsRevenue)
      serviceRevenue = CurrencyUtils.round2(serviceRevenue)
      cogsTotal = CurrencyUtils.round2(cogsTotal)

      val settlementAccount = when {
        effectiveBillType == "CREDIT_NOTE" && isCredit -> "1030" to "Accounts Receivable"
        isCredit -> "1030" to "Accounts Receivable"
        paymentMethod.equals("Cash", ignoreCase = true) -> "1010" to "Cash in Hand"
        else -> "1020" to "Bank Account"
      }

      val journalLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      if (effectiveBillType == "CREDIT_NOTE") {
        if (goodsRevenue > 0.0) journalLines += Triple("4010", "Sales Revenue", goodsRevenue to 0.0)
        if (serviceRevenue > 0.0) journalLines += Triple("4020", "Service Revenue", serviceRevenue to 0.0)
        if (vatAmount > 0.0) journalLines += Triple("2020", "VAT Payable", vatAmount to 0.0)
        journalLines += Triple(settlementAccount.first, settlementAccount.second, 0.0 to totalAmount)
        if (cogsTotal > 0.0) {
          journalLines += Triple("1040", "Inventory / Stock", cogsTotal to 0.0)
          journalLines += Triple("5010", "Cost of Goods Sold", 0.0 to cogsTotal)
        }
      } else {
        journalLines += Triple(settlementAccount.first, settlementAccount.second, totalAmount to 0.0)
        if (goodsRevenue > 0.0) journalLines += Triple("4010", "Sales Revenue", 0.0 to goodsRevenue)
        if (serviceRevenue > 0.0) journalLines += Triple("4020", "Service Revenue", 0.0 to serviceRevenue)
        if (vatAmount > 0.0) journalLines += Triple("2020", "VAT Payable", 0.0 to vatAmount)
        if (cogsTotal > 0.0) {
          journalLines += Triple("5010", "Cost of Goods Sold", cogsTotal to 0.0)
          journalLines += Triple("1040", "Inventory / Stock", 0.0 to cogsTotal)
        }
      }

      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "BILL",
        refId = billId,
        refNo = billNumber,
        description = "$effectiveBillType $billNumber - $resolvedBuyerName",
        lines = journalLines
      )

      if (!isCredit && effectiveBillType != "CREDIT_NOTE") {
        dao.insertPayment(
          PaymentEntity(
            organizationId = orgId,
            direction = "RECEIVED",
            partyId = partyId,
            partyName = resolvedBuyerName,
            billId = billId,
            billNumber = billNumber,
            dateBs = dateBs,
            amount = totalAmount,
            method = paymentMethod,
            reference = "Immediate ($paymentMethod)"
          )
        )
      }

      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "ISSUE",
          recordTitle = "Bill #$billId",
          details = "invoice_number: $billNumber, customer: $resolvedBuyerName, total: ${CurrencyUtils.formatNpr(totalAmount)}"
        )
      )

      entity.copy(id = billId)
    }

    // Real-time CBMS submission outside DB transaction if enabled
    if (issueNow && org.cbmsEnabled) {
      attemptCbmsSubmission(org, savedBill, isCancellationReturn = (savedBill.billType == "CREDIT_NOTE"))
    }

    return Result.success(dao.getBillById(savedBill.id) ?: savedBill)
  }

  suspend fun discardDraft(orgId: Long, bill: BillEntity): Result<Unit> {
    if (bill.status != "DRAFT") return Result.failure(IllegalStateException("Issued bills cannot be deleted (IRD rule)."))
    db.withTransaction {
      dao.deleteBillLines(bill.id)
      dao.deleteDraftBill(bill.id)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "DISCARD_DRAFT",
          recordTitle = "Draft #${bill.id}",
          details = "Discarded draft for ${bill.buyerName}"
        )
      )
    }
    return Result.success(Unit)
  }

  suspend fun recordBillPrint(orgId: Long, billId: Long): Result<BillEntity> {
    val bill = dao.getBillById(billId) ?: return Result.failure(IllegalStateException("Bill not found."))
    if (bill.status != "ISSUED") {
      return Result.failure(IllegalStateException("Only issued bills can be printed. Drafts and cancelled bills cannot be printed."))
    }
    val updated = db.withTransaction {
      val now = System.currentTimeMillis()
      val newCount = bill.printCount + 1
      val next = bill.copy(
        printCount = newCount,
        firstPrintedAtMillis = bill.firstPrintedAtMillis ?: now,
        firstPrintedBy = bill.firstPrintedBy ?: "owner"
      )
      dao.updateBill(next)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "PRINT",
          recordTitle = bill.billNumber,
          details = "print_count: $newCount${if (newCount > 1) " (Copy of Original - ${newCount - 1})" else " (Original)"}"
        )
      )
      next
    }
    return Result.success(updated)
  }

  suspend fun cancelBill(orgId: Long, billId: Long, reason: String): Result<BillEntity> {
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("A cancellation reason is mandatory."))
    val bill = dao.getBillById(billId) ?: return Result.failure(IllegalStateException("Bill not found."))
    if (bill.status != "ISSUED") return Result.failure(IllegalStateException("Only issued bills can be cancelled."))

    val activeNotes = dao.countActiveNotesForBill(billId)
    if (activeNotes > 0) {
      return Result.failure(
        IllegalStateException("This bill has $activeNotes active credit/debit note(s). Cancel those notes first.")
      )
    }

    val org = dao.getOrganizationById(orgId) ?: return Result.failure(IllegalStateException("Organization not found."))

    val cancelled = db.withTransaction {
      val now = System.currentTimeMillis()
      val updated = bill.copy(
        status = "CANCELLED",
        isActive = false,
        cancelledReason = reason.trim(),
        cancelledBy = "owner",
        cancelledAtMillis = now,
        cbmsSynced = false
      )
      dao.updateBill(updated)
      dao.softDeletePaymentsForBill(bill.id)

      val lines = dao.getBillLines(bill.id)
      var cogsTotal = 0.0
      var goodsRevenue = 0.0
      var serviceRevenue = 0.0

      for (line in lines) {
        val item = line.itemId?.let { dao.getItemById(it) }
        if (item?.isService == true) serviceRevenue += line.taxableAmount else goodsRevenue += line.taxableAmount
        if (item != null && !item.isService) {
          val qtyDelta = if (bill.billType == "CREDIT_NOTE") -line.quantity else line.quantity
          val newStock = CurrencyUtils.round2(item.currentStock + qtyDelta)
          dao.updateItemStock(item.id, newStock)
          dao.insertStockMovement(
            StockMovementEntity(
              organizationId = orgId,
              itemId = item.id,
              itemName = item.name,
              movementType = "SALE_CANCEL",
              quantityDelta = qtyDelta,
              balanceAfter = newStock,
              referenceNo = bill.billNumber,
              reason = "Cancelled ${bill.billNumber}: ${reason.trim()}",
              dateBs = bill.dateBs
            )
          )
          cogsTotal += CurrencyUtils.round2(line.quantity * item.purchasePrice)
        }
      }

      goodsRevenue = CurrencyUtils.round2(goodsRevenue)
      serviceRevenue = CurrencyUtils.round2(serviceRevenue)
      cogsTotal = CurrencyUtils.round2(cogsTotal)

      // Reverse original journal impact
      val isCredit = bill.paymentMethod.equals("Credit", ignoreCase = true)
      val settlementAccount = when {
        isCredit -> "1030" to "Accounts Receivable"
        bill.paymentMethod.equals("Cash", ignoreCase = true) -> "1010" to "Cash in Hand"
        else -> "1020" to "Bank Account"
      }

      val revLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      if (bill.billType == "CREDIT_NOTE") {
        revLines += Triple(settlementAccount.first, settlementAccount.second, bill.totalAmount to 0.0)
        if (goodsRevenue > 0.0) revLines += Triple("4010", "Sales Revenue", 0.0 to goodsRevenue)
        if (serviceRevenue > 0.0) revLines += Triple("4020", "Service Revenue", 0.0 to serviceRevenue)
        if (bill.vatAmount > 0.0) revLines += Triple("2020", "VAT Payable", 0.0 to bill.vatAmount)
        if (cogsTotal > 0.0) {
          revLines += Triple("5010", "Cost of Goods Sold", cogsTotal to 0.0)
          revLines += Triple("1040", "Inventory / Stock", 0.0 to cogsTotal)
        }
      } else {
        if (goodsRevenue > 0.0) revLines += Triple("4010", "Sales Revenue", goodsRevenue to 0.0)
        if (serviceRevenue > 0.0) revLines += Triple("4020", "Service Revenue", serviceRevenue to 0.0)
        if (bill.vatAmount > 0.0) revLines += Triple("2020", "VAT Payable", bill.vatAmount to 0.0)
        revLines += Triple(settlementAccount.first, settlementAccount.second, 0.0 to bill.totalAmount)
        if (cogsTotal > 0.0) {
          revLines += Triple("1040", "Inventory / Stock", cogsTotal to 0.0)
          revLines += Triple("5010", "Cost of Goods Sold", 0.0 to cogsTotal)
        }
      }

      postJournal(
        orgId = orgId,
        dateBs = BikramSambat.todayBs().toIsoBs(),
        refType = "BILL_CANCEL",
        refId = bill.id,
        refNo = bill.billNumber,
        description = "Cancelled ${bill.billNumber}: ${reason.trim()}",
        lines = revLines
      )

      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CANCEL",
          recordTitle = bill.billNumber,
          details = "reason: ${reason.trim()}"
        )
      )
      updated
    }

    if (org.cbmsEnabled) {
      attemptCbmsSubmission(org, cancelled, isCancellationReturn = true)
    }

    return Result.success(dao.getBillById(billId) ?: cancelled)
  }

  // Receive Payment against credit bill
  suspend fun receiveBillPayment(
    orgId: Long,
    billId: Long,
    amount: Double,
    tdsDeducted: Double,
    dateBs: String,
    method: String,
    reference: String
  ): Result<Unit> {
    val bill = dao.getBillById(billId) ?: return Result.failure(IllegalStateException("Bill not found."))
    if (bill.status != "ISSUED") return Result.failure(IllegalStateException("Payments can only be received on issued bills."))
    if (amount <= 0.0 && tdsDeducted <= 0.0) return Result.failure(IllegalArgumentException("Enter a payment amount."))
    val remaining = CurrencyUtils.round2(bill.totalAmount - bill.paidAmount)
    val totalSettled = CurrencyUtils.round2(amount + tdsDeducted)
    if (totalSettled > remaining + 0.01) {
      return Result.failure(IllegalArgumentException("Payment exceeds remaining due (${CurrencyUtils.formatNpr(remaining)})."))
    }

    db.withTransaction {
      val paymentId = dao.insertPayment(
        PaymentEntity(
          organizationId = orgId,
          direction = "RECEIVED",
          partyId = bill.partyId,
          partyName = bill.buyerName,
          billId = bill.id,
          billNumber = bill.billNumber,
          dateBs = dateBs,
          amount = CurrencyUtils.round2(amount),
          tdsDeducted = CurrencyUtils.round2(tdsDeducted),
          method = method,
          reference = reference.trim()
        )
      )
      dao.updateBill(bill.copy(paidAmount = CurrencyUtils.round2(bill.paidAmount + totalSettled)))

      val cashAcc = if (method.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
      val lines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      if (amount > 0.0) lines += Triple(cashAcc.first, cashAcc.second, CurrencyUtils.round2(amount) to 0.0)
      if (tdsDeducted > 0.0) lines += Triple("1070", "Advance Tax / TDS Receivable", CurrencyUtils.round2(tdsDeducted) to 0.0)
      lines += Triple("1030", "Accounts Receivable", 0.0 to totalSettled)

      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "PAYMENT_RCV",
        refId = paymentId,
        refNo = bill.billNumber,
        description = "Payment received for ${bill.billNumber} ($method)",
        lines = lines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "PAYMENT",
          recordTitle = "Payment #$paymentId",
          details = "invoice: ${bill.billNumber}, amount: ${CurrencyUtils.formatNpr(amount)}, tds: ${CurrencyUtils.formatNpr(tdsDeducted)}, method: $method"
        )
      )
    }
    return Result.success(Unit)
  }

  // POS Holds
  suspend fun holdPosSale(orgId: Long, label: String, buyerPartyId: Long?, buyerName: String, buyerPan: String, linesJson: String) {
    dao.insertPosHold(
      PosHoldEntity(
        organizationId = orgId,
        label = label,
        buyerPartyId = buyerPartyId,
        buyerName = buyerName,
        buyerPan = buyerPan,
        linesJson = linesJson
      )
    )
  }

  suspend fun deletePosHold(holdId: Long) {
    dao.deletePosHold(holdId)
  }

  // Purchases
  suspend fun recordPurchase(
    orgId: Long,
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
  ): Result<Long> {
    if (supplierName.isBlank()) return Result.failure(IllegalArgumentException("Supplier name is required."))
    if (supplierBillNo.isBlank()) return Result.failure(IllegalArgumentException("Supplier bill number is required."))
    val validLines = lines.filter { it.description.isNotBlank() && it.quantity > 0.0 }
    if (validLines.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one purchase line."))

    val subtotal = CurrencyUtils.round2(validLines.sumOf { it.grossAmount })
    val discountTotal = CurrencyUtils.round2(validLines.sumOf { it.discountAmount })
    val taxableAmount = CurrencyUtils.round2(validLines.filter { it.vatRate > 0.0 }.sumOf { it.taxableAmount })
    val nonTaxableAmount = CurrencyUtils.round2(validLines.filter { it.vatRate == 0.0 }.sumOf { it.taxableAmount })
    val dutyTotal = CurrencyUtils.round2(if (isImport) customsDuty + exciseDuty else 0.0)
    val vatBase = CurrencyUtils.round2(taxableAmount + dutyTotal)
    val vatAmount = CurrencyUtils.round2(validLines.sumOf { it.vatAmount } + if (isImport && validLines.any { it.vatRate > 0.0 }) dutyTotal * 0.13 else 0.0)
    val totalAmount = CurrencyUtils.round2(taxableAmount + nonTaxableAmount + dutyTotal + vatAmount)
    val tdsAmount = CurrencyUtils.round2((taxableAmount + nonTaxableAmount) * (tdsRatePercent / 100.0))
    val dateAd = BikramSambat.bsToAdIso(dateBs)
    val isCredit = paymentMethod.equals("Credit", ignoreCase = true) || paymentMethod.contains("Not paid", ignoreCase = true)
    val netCashPayable = CurrencyUtils.round2(totalAmount - tdsAmount)

    val purchaseId = db.withTransaction {
      val id = dao.insertPurchase(
        PurchaseEntity(
          organizationId = orgId,
          supplierId = supplierId,
          supplierName = supplierName.trim(),
          supplierPan = supplierPan.trim(),
          supplierAddress = supplierAddress.trim(),
          supplierBillNo = supplierBillNo.trim(),
          dateBs = dateBs,
          dateAd = dateAd,
          paymentMethod = if (isCredit) "Credit" else paymentMethod,
          isImport = isImport,
          customsDeclarationNo = customsDeclarationNo.trim(),
          customsDuty = CurrencyUtils.round2(customsDuty),
          exciseDuty = CurrencyUtils.round2(exciseDuty),
          tdsCategory = tdsCategory,
          tdsAmount = tdsAmount,
          subtotal = subtotal,
          discountTotal = discountTotal,
          taxableAmount = vatBase,
          nonTaxableAmount = nonTaxableAmount,
          vatAmount = vatAmount,
          totalAmount = totalAmount,
          paidAmount = if (isCredit) 0.0 else netCashPayable,
          remarks = remarks.trim(),
          status = "ACTIVE"
        )
      )

      val pLines = validLines.map { line ->
        PurchaseLineEntity(
          purchaseId = id,
          organizationId = orgId,
          itemId = line.itemId,
          description = line.description.trim(),
          unit = line.unit.trim().ifEmpty { "Pcs" },
          quantity = line.quantity,
          rate = CurrencyUtils.round2(line.rate),
          discountPercent = line.discountPercent,
          vatRate = line.vatRate,
          taxableAmount = line.taxableAmount,
          vatAmount = line.vatAmount,
          lineTotal = line.lineTotal
        )
      }
      dao.insertPurchaseLines(pLines)

      for (line in pLines) {
        val item = line.itemId?.let { dao.getItemById(it) }
        if (item != null && !item.isService) {
          val newStock = CurrencyUtils.round2(item.currentStock + line.quantity)
          dao.updateItemStock(item.id, newStock)
          dao.insertStockMovement(
            StockMovementEntity(
              organizationId = orgId,
              itemId = item.id,
              itemName = item.name,
              movementType = "PURCHASE",
              quantityDelta = line.quantity,
              balanceAfter = newStock,
              referenceNo = supplierBillNo.trim(),
              reason = "Purchase from ${supplierName.trim()}",
              dateBs = dateBs
            )
          )
        }
      }

      val invAmount = CurrencyUtils.round2(taxableAmount + nonTaxableAmount + dutyTotal)
      val settlement = when {
        isCredit -> "2010" to "Accounts Payable"
        paymentMethod.equals("Cash", ignoreCase = true) -> "1010" to "Cash in Hand"
        else -> "1020" to "Bank Account"
      }

      val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      if (invAmount > 0.0) jLines += Triple("1040", "Inventory / Stock", invAmount to 0.0)
      if (vatAmount > 0.0) jLines += Triple("1060", "VAT Receivable (Input VAT)", vatAmount to 0.0)
      if (tdsAmount > 0.0) jLines += Triple("2030", "TDS Payable", 0.0 to tdsAmount)
      jLines += Triple(settlement.first, settlement.second, 0.0 to netCashPayable)

      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "PURCHASE",
        refId = id,
        refNo = supplierBillNo.trim(),
        description = "Purchase ${supplierBillNo.trim()} - ${supplierName.trim()}",
        lines = jLines
      )

      if (!isCredit) {
        dao.insertPayment(
          PaymentEntity(
            organizationId = orgId,
            direction = "PAID",
            partyId = supplierId,
            partyName = supplierName.trim(),
            purchaseId = id,
            billNumber = supplierBillNo.trim(),
            dateBs = dateBs,
            amount = netCashPayable,
            tdsDeducted = tdsAmount,
            method = paymentMethod,
            reference = "Paid on purchase"
          )
        )
      }

      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "PURCHASE",
          recordTitle = "Purchase #$id",
          details = "supplier: ${supplierName.trim()}, bill: ${supplierBillNo.trim()}, total: ${CurrencyUtils.formatNpr(totalAmount)}"
        )
      )
      id
    }
    return Result.success(purchaseId)
  }

  suspend fun paySupplierPurchase(
    orgId: Long,
    purchaseId: Long,
    amount: Double,
    dateBs: String,
    method: String,
    reference: String
  ): Result<Unit> {
    val purchase = dao.getPurchaseById(purchaseId) ?: return Result.failure(IllegalStateException("Purchase not found."))
    if (purchase.status != "ACTIVE") return Result.failure(IllegalStateException("Cancelled purchase cannot be paid."))
    val remaining = CurrencyUtils.round2((purchase.totalAmount - purchase.tdsAmount) - purchase.paidAmount)
    if (amount <= 0.0 || amount > remaining + 0.01) {
      return Result.failure(IllegalArgumentException("Enter amount up to ${CurrencyUtils.formatNpr(remaining)}."))
    }
    db.withTransaction {
      val paymentId = dao.insertPayment(
        PaymentEntity(
          organizationId = orgId,
          direction = "PAID",
          partyId = purchase.supplierId,
          partyName = purchase.supplierName,
          purchaseId = purchase.id,
          billNumber = purchase.supplierBillNo,
          dateBs = dateBs,
          amount = CurrencyUtils.round2(amount),
          method = method,
          reference = reference.trim()
        )
      )
      dao.updatePurchase(purchase.copy(paidAmount = CurrencyUtils.round2(purchase.paidAmount + amount)))
      val cashAcc = if (method.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "PAYMENT_PAID",
        refId = paymentId,
        refNo = purchase.supplierBillNo,
        description = "Payment to ${purchase.supplierName} (${purchase.supplierBillNo})",
        lines = listOf(
          Triple("2010", "Accounts Payable", CurrencyUtils.round2(amount) to 0.0),
          Triple(cashAcc.first, cashAcc.second, 0.0 to CurrencyUtils.round2(amount))
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "PAYMENT",
          recordTitle = "Supplier Payment #$paymentId",
          details = "supplier: ${purchase.supplierName}, bill: ${purchase.supplierBillNo}, amount: ${CurrencyUtils.formatNpr(amount)}"
        )
      )
    }
    return Result.success(Unit)
  }

  suspend fun cancelPurchase(orgId: Long, purchaseId: Long, reason: String): Result<Unit> {
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("Cancellation reason is mandatory."))
    val purchase = dao.getPurchaseById(purchaseId) ?: return Result.failure(IllegalStateException("Purchase not found."))
    if (purchase.status == "CANCELLED") return Result.failure(IllegalStateException("Already cancelled."))

    db.withTransaction {
      dao.updatePurchase(
        purchase.copy(
          status = "CANCELLED",
          cancelledReason = reason.trim(),
          cancelledBy = "owner",
          cancelledAtMillis = System.currentTimeMillis()
        )
      )
      dao.softDeletePaymentsForPurchase(purchase.id)
      val lines = dao.getPurchaseLines(purchase.id)
      for (line in lines) {
        val item = line.itemId?.let { dao.getItemById(it) }
        if (item != null && !item.isService) {
          val newStock = CurrencyUtils.round2(max(0.0, item.currentStock - line.quantity))
          dao.updateItemStock(item.id, newStock)
          dao.insertStockMovement(
            StockMovementEntity(
              organizationId = orgId,
              itemId = item.id,
              itemName = item.name,
              movementType = "PURCHASE_CANCEL",
              quantityDelta = -line.quantity,
              balanceAfter = newStock,
              referenceNo = purchase.supplierBillNo,
              reason = "Cancelled purchase ${purchase.supplierBillNo}: ${reason.trim()}",
              dateBs = purchase.dateBs
            )
          )
        }
      }

      val invAmount = CurrencyUtils.round2(purchase.totalAmount - purchase.vatAmount)
      val netCashPayable = CurrencyUtils.round2(purchase.totalAmount - purchase.tdsAmount)
      val isCredit = purchase.paymentMethod.equals("Credit", ignoreCase = true)
      val settlement = when {
        isCredit -> "2010" to "Accounts Payable"
        purchase.paymentMethod.equals("Cash", ignoreCase = true) -> "1010" to "Cash in Hand"
        else -> "1020" to "Bank Account"
      }
      val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      jLines += Triple(settlement.first, settlement.second, netCashPayable to 0.0)
      if (purchase.tdsAmount > 0.0) jLines += Triple("2030", "TDS Payable", purchase.tdsAmount to 0.0)
      if (invAmount > 0.0) jLines += Triple("1040", "Inventory / Stock", 0.0 to invAmount)
      if (purchase.vatAmount > 0.0) jLines += Triple("1060", "VAT Receivable (Input VAT)", 0.0 to purchase.vatAmount)

      postJournal(
        orgId = orgId,
        dateBs = BikramSambat.todayBs().toIsoBs(),
        refType = "PURCHASE_CANCEL",
        refId = purchase.id,
        refNo = purchase.supplierBillNo,
        description = "Cancelled purchase ${purchase.supplierBillNo}: ${reason.trim()}",
        lines = jLines
      )

      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CANCEL",
          recordTitle = "Purchase #${purchase.id}",
          details = "bill: ${purchase.supplierBillNo}, reason: ${reason.trim()}"
        )
      )
    }
    return Result.success(Unit)
  }

  // Expenses
  suspend fun recordExpense(
    orgId: Long,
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
  ): Result<Long> {
    if (paidTo.isBlank()) return Result.failure(IllegalArgumentException("Paid to is required."))
    if (amountBeforeVat <= 0.0) return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
    val base = CurrencyUtils.round2(amountBeforeVat)
    val vat = if (vatClaimable) CurrencyUtils.round2(base * 0.13) else 0.0
    val tds = CurrencyUtils.round2(base * (tdsRatePercent / 100.0))
    val total = CurrencyUtils.round2(base + vat)
    val netPaid = CurrencyUtils.round2(total - tds)

    val expId = db.withTransaction {
      val id = dao.insertExpense(
        ExpenseEntity(
          organizationId = orgId,
          dateBs = dateBs,
          category = category,
          paidTo = paidTo.trim(),
          supplierPan = supplierPan.trim(),
          supplierBillNo = supplierBillNo.trim(),
          paidBy = paidBy,
          amountBeforeVat = base,
          vatAmount = vat,
          tdsRate = tdsRatePercent,
          tdsAmount = tds,
          totalAmount = total,
          notes = notes.trim()
        )
      )
      val cashAcc = if (paidBy.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
      val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      jLines += Triple("5030", "Operating & Rent Expense", base to 0.0)
      if (vat > 0.0) jLines += Triple("1060", "VAT Receivable (Input VAT)", vat to 0.0)
      if (tds > 0.0) jLines += Triple("2030", "TDS Payable", 0.0 to tds)
      jLines += Triple(cashAcc.first, cashAcc.second, 0.0 to netPaid)

      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "EXPENSE",
        refId = id,
        refNo = "EXP-$id",
        description = "$category - ${paidTo.trim()}",
        lines = jLines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "EXPENSE",
          recordTitle = "Expense #$id",
          details = "category: $category, paid_to: ${paidTo.trim()}, amount: ${CurrencyUtils.formatNpr(total)}"
        )
      )
      id
    }
    return Result.success(expId)
  }

  suspend fun cancelExpense(orgId: Long, expenseId: Long, reason: String): Result<Unit> {
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("Reason is mandatory."))
    val exp = dao.getExpenseById(expenseId) ?: return Result.failure(IllegalStateException("Expense not found."))
    if (exp.status == "CANCELLED") return Result.failure(IllegalStateException("Already cancelled."))

    db.withTransaction {
      dao.updateExpense(exp.copy(status = "CANCELLED", cancelledReason = reason.trim()))
      val cashAcc = if (exp.paidBy.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
      val netPaid = CurrencyUtils.round2(exp.totalAmount - exp.tdsAmount)
      val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      jLines += Triple(cashAcc.first, cashAcc.second, netPaid to 0.0)
      if (exp.tdsAmount > 0.0) jLines += Triple("2030", "TDS Payable", exp.tdsAmount to 0.0)
      jLines += Triple("5030", "Operating & Rent Expense", 0.0 to exp.amountBeforeVat)
      if (exp.vatAmount > 0.0) jLines += Triple("1060", "VAT Receivable (Input VAT)", 0.0 to exp.vatAmount)

      postJournal(
        orgId = orgId,
        dateBs = BikramSambat.todayBs().toIsoBs(),
        refType = "EXPENSE_CANCEL",
        refId = exp.id,
        refNo = "EXP-${exp.id}",
        description = "Cancelled Expense #${exp.id}: ${reason.trim()}",
        lines = jLines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CANCEL",
          recordTitle = "Expense #${exp.id}",
          details = "reason: ${reason.trim()}"
        )
      )
    }
    return Result.success(Unit)
  }

  // Payroll (Nepal Salary Income Tax Slabs + SSF)
  suspend fun saveEmployee(
    orgId: Long,
    name: String,
    pan: String,
    designation: String,
    maritalStatus: String,
    basicSalary: Double,
    allowance: Double,
    ssfApplicable: Boolean
  ): Result<Long> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Employee name is required."))
    val id = db.withTransaction {
      val empId = dao.insertEmployee(
        EmployeeEntity(
          organizationId = orgId,
          name = name.trim(),
          pan = pan.trim(),
          designation = designation.trim(),
          maritalStatus = maritalStatus,
          monthlyBasicSalary = CurrencyUtils.round2(basicSalary),
          monthlyAllowance = CurrencyUtils.round2(allowance),
          ssfApplicable = ssfApplicable
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CREATE",
          recordTitle = "Employee #$empId",
          details = "${name.trim()} (${designation.trim()}), monthly: ${CurrencyUtils.formatNpr(basicSalary + allowance)}"
        )
      )
      empId
    }
    return Result.success(id)
  }

  fun calculateMonthlySalaryTax(employee: EmployeeEntity): Triple<Double, Double, Double> {
    val gross = employee.monthlyBasicSalary + employee.monthlyAllowance
    val ssfEmp = if (employee.ssfApplicable) CurrencyUtils.round2(employee.monthlyBasicSalary * 0.11) else 0.0
    val ssfEmpr = if (employee.ssfApplicable) CurrencyUtils.round2(employee.monthlyBasicSalary * 0.20) else 0.0
    val annualTaxable = max(0.0, (gross - ssfEmp) * 12.0)

    // Standard Nepal Income Tax Act 2058 Slabs (Single: 5L, Married: 6L)
    val slab1Limit = if (employee.maritalStatus == "MARRIED") 600_000.0 else 500_000.0
    var remaining = annualTaxable
    var annualSst = 0.0
    var annualIncomeTax = 0.0

    val s1 = minOf(remaining, slab1Limit)
    annualSst = if (employee.ssfApplicable) 0.0 else s1 * 0.01
    remaining -= s1

    if (remaining > 0) {
      val s2 = minOf(remaining, 200_000.0)
      annualIncomeTax += s2 * 0.10
      remaining -= s2
    }
    if (remaining > 0) {
      val s3 = minOf(remaining, 300_000.0)
      annualIncomeTax += s3 * 0.20
      remaining -= s3
    }
    if (remaining > 0) {
      val s4 = minOf(remaining, 1_000_000.0)
      annualIncomeTax += s4 * 0.30
      remaining -= s4
    }
    if (remaining > 0) {
      annualIncomeTax += remaining * 0.36
    }

    val monthlySst = CurrencyUtils.round2(annualSst / 12.0)
    val monthlyIncomeTax = CurrencyUtils.round2(annualIncomeTax / 12.0)
    return Triple(ssfEmp, ssfEmpr, CurrencyUtils.round2(monthlySst + monthlyIncomeTax))
  }

  suspend fun runMonthlyPayroll(
    orgId: Long,
    yearBs: Int,
    monthIndexBs: Int,
    paidBy: String
  ): Result<Int> {
    val employees = dao.observeEmployees(orgId).first().filter { it.isActive }
    if (employees.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one active employee first."))
    val monthLabel = "${BikramSambat.monthNames[monthIndexBs - 1]} $yearBs"
    val dateBs = "${yearBs}-${monthIndexBs.toString().padStart(2, '0')}-28"

    db.withTransaction {
      for (emp in employees) {
        val gross = CurrencyUtils.round2(emp.monthlyBasicSalary + emp.monthlyAllowance)
        val ssfEmp = if (emp.ssfApplicable) CurrencyUtils.round2(emp.monthlyBasicSalary * 0.11) else 0.0
        val ssfEmpr = if (emp.ssfApplicable) CurrencyUtils.round2(emp.monthlyBasicSalary * 0.20) else 0.0
        val (_, _, totalTds) = calculateMonthlySalaryTax(emp)
        val sstPart = if (emp.ssfApplicable) 0.0 else CurrencyUtils.round2(minOf(totalTds, (gross - ssfEmp) * 0.01))
        val incomeTaxPart = CurrencyUtils.round2(totalTds - sstPart)
        val netPay = CurrencyUtils.round2(gross - ssfEmp - totalTds)

        val runId = dao.insertPayrollRun(
          PayrollRunEntity(
            organizationId = orgId,
            employeeId = emp.id,
            employeeName = emp.name,
            monthBs = monthLabel,
            yearBs = yearBs,
            monthIndexBs = monthIndexBs,
            grossSalary = gross,
            ssfEmployee = ssfEmp,
            ssfEmployer = ssfEmpr,
            incomeTaxTds = incomeTaxPart,
            socialSecurityTax = sstPart,
            netPayable = netPay,
            paidBy = paidBy
          )
        )

        val cashAcc = if (paidBy.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
        jLines += Triple("5040", "Salary & Payroll Expense", CurrencyUtils.round2(gross + ssfEmpr) to 0.0)
        if (totalTds > 0.0) jLines += Triple("2030", "TDS Payable", 0.0 to totalTds)
        if (ssfEmp + ssfEmpr > 0.0) jLines += Triple("2040", "SSF / Provident Fund Payable", 0.0 to CurrencyUtils.round2(ssfEmp + ssfEmpr))
        jLines += Triple(cashAcc.first, cashAcc.second, 0.0 to netPay)

        postJournal(
          orgId = orgId,
          dateBs = dateBs,
          refType = "PAYROLL",
          refId = runId,
          refNo = "PAY-$monthLabel",
          description = "Payroll $monthLabel - ${emp.name}",
          lines = jLines
        )
      }
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "PAYROLL",
          recordTitle = "Payroll $monthLabel",
          details = "Processed salary for ${employees.size} employee(s)"
        )
      )
    }
    return Result.success(employees.size)
  }

  // Tax Deposits
  suspend fun recordTaxDeposit(
    orgId: Long,
    taxType: String, // VAT, TDS, ADVANCE_INCOME_TAX
    periodLabel: String,
    dateBs: String,
    amount: Double,
    voucherNo: String,
    paidBy: String
  ): Result<Unit> {
    if (amount <= 0.0) return Result.failure(IllegalArgumentException("Deposit amount must be positive."))
    db.withTransaction {
      val id = dao.insertTaxDeposit(
        TaxDepositEntity(
          organizationId = orgId,
          taxType = taxType,
          periodLabel = periodLabel,
          dateBs = dateBs,
          amount = CurrencyUtils.round2(amount),
          voucherNo = voucherNo.trim(),
          paidBy = paidBy
        )
      )
      val debitAcc = when (taxType) {
        "VAT" -> "2020" to "VAT Payable"
        "TDS" -> "2030" to "TDS Payable"
        else -> "1070" to "Advance Tax / TDS Receivable"
      }
      val cashAcc = if (paidBy.equals("Cash", ignoreCase = true)) "1010" to "Cash in Hand" else "1020" to "Bank Account"
      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "TAX_DEPOSIT",
        refId = id,
        refNo = voucherNo.ifBlank { "TAX-$id" },
        description = "$taxType deposit ($periodLabel)",
        lines = listOf(
          Triple(debitAcc.first, debitAcc.second, CurrencyUtils.round2(amount) to 0.0),
          Triple(cashAcc.first, cashAcc.second, 0.0 to CurrencyUtils.round2(amount))
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "TAX",
          recordTitle = "$taxType Deposit #$id",
          details = "period: $periodLabel, amount: ${CurrencyUtils.formatNpr(amount)}, voucher: ${voucherNo.ifBlank { "-" }}"
        )
      )
    }
    return Result.success(Unit)
  }

  suspend fun ensureExtendedAccounts(orgId: Long) {
    val existing = dao.getAccounts(orgId).map { it.code }.toSet()
    val missing = mutableListOf<AccountEntity>()
    if ("1080" !in existing) missing += AccountEntity(organizationId = orgId, code = "1080", name = "Fixed Assets", type = "Asset")
    if ("1085" !in existing) missing += AccountEntity(organizationId = orgId, code = "1085", name = "Accumulated Depreciation", type = "Asset")
    if ("2050" !in existing) missing += AccountEntity(organizationId = orgId, code = "2050", name = "Loans & Deposits Payable", type = "Liability")
    if ("5050" !in existing) missing += AccountEntity(organizationId = orgId, code = "5050", name = "Depreciation Expense", type = "Expense")
    if (missing.isNotEmpty()) {
      dao.insertAccounts(missing)
    }
  }

  // Cash & Bank Management
  suspend fun saveBankAccount(
    orgId: Long,
    accountName: String,
    accountType: String,
    bankName: String,
    accountNumber: String,
    openingBalance: Double
  ): Result<Long> {
    if (accountName.isBlank()) return Result.failure(IllegalArgumentException("Account label is required."))
    if (openingBalance < 0.0) return Result.failure(IllegalArgumentException("Opening balance cannot be negative."))
    val cleanOpening = CurrencyUtils.round2(openingBalance)
    val id = db.withTransaction {
      val accId = dao.insertBankAccount(
        BankAccountEntity(
          organizationId = orgId,
          accountName = accountName.trim(),
          accountType = accountType,
          bankName = bankName.trim(),
          accountNumber = accountNumber.trim(),
          openingBalance = cleanOpening
        )
      )
      if (cleanOpening > 0.0) {
        postJournal(
          orgId = orgId,
          dateBs = BikramSambat.todayBs().toIsoBs(),
          refType = "BANK_OPENING",
          refId = accId,
          refNo = "BANK-$accId",
          description = "Opening balance for ${accountName.trim()}",
          lines = listOf(
            Triple("1020", "Bank Account", cleanOpening to 0.0),
            Triple("3010", "Owner Capital", 0.0 to cleanOpening)
          )
        )
      }
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "BANK_ACCOUNT",
          recordTitle = accountName.trim(),
          details = "type: $accountType, opening: ${CurrencyUtils.formatNpr(cleanOpening)}"
        )
      )
      accId
    }
    return Result.success(id)
  }

  suspend fun removeBankAccount(orgId: Long, account: BankAccountEntity) {
    db.withTransaction {
      dao.softDeleteBankAccount(account.id)
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "REMOVE",
          recordTitle = account.accountName,
          details = "Archived bank/wallet account (ledger history preserved)"
        )
      )
    }
  }

  suspend fun updateBankAccountDetails(
    orgId: Long,
    account: BankAccountEntity,
    newName: String,
    newType: String,
    newBankName: String,
    newAccountNumber: String
  ): Result<Unit> {
    if (newName.isBlank()) return Result.failure(IllegalArgumentException("Account label is required."))
    db.withTransaction {
      dao.insertBankAccount(
        account.copy(
          accountName = newName.trim(),
          accountType = newType,
          bankName = newBankName.trim(),
          accountNumber = newAccountNumber.trim()
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "BANK_ACCOUNT",
          recordTitle = newName.trim(),
          details = "Updated account details ($newType)"
        )
      )
    }
    return Result.success(Unit)
  }

  suspend fun recordCashBankTxn(
    orgId: Long,
    dateBs: String,
    txnType: String,
    bankAccountId: Long?,
    bankLabel: String,
    counterpartyLabel: String,
    useCashInsteadOfBank: Boolean,
    amount: Double,
    reference: String,
    notes: String
  ): Result<Long> {
    if (amount <= 0.0) return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
    if (BikramSambat.parseIsoBs(dateBs) == null) {
      return Result.failure(IllegalArgumentException("Enter a valid Bikram Sambat date (YYYY-MM-DD)."))
    }
    val amt = CurrencyUtils.round2(amount)
    val resolvedBankLabel = bankLabel.ifBlank { "Bank Account (1020)" }

    val (fromLabel, toLabel, jLines) = when (txnType) {
      "DEPOSIT_TO_BANK" -> Triple(
        "Cash in Hand (1010)",
        resolvedBankLabel,
        listOf(
          Triple("1020", "Bank Account", amt to 0.0),
          Triple("1010", "Cash in Hand", 0.0 to amt)
        )
      )
      "WITHDRAW_TO_CASH" -> Triple(
        resolvedBankLabel,
        "Cash in Hand (1010)",
        listOf(
          Triple("1010", "Cash in Hand", amt to 0.0),
          Triple("1020", "Bank Account", 0.0 to amt)
        )
      )
      "CAPITAL_INFLOW" -> {
        val targetAcc = if (useCashInsteadOfBank) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        val targetLbl = if (useCashInsteadOfBank) "Cash in Hand (1010)" else resolvedBankLabel
        Triple(
          "Owner Capital (3010)",
          targetLbl,
          listOf(
            Triple(targetAcc.first, targetAcc.second, amt to 0.0),
            Triple("3010", "Owner Capital", 0.0 to amt)
          )
        )
      }
      "OWNER_DRAWING" -> {
        val srcAcc = if (useCashInsteadOfBank) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        val srcLbl = if (useCashInsteadOfBank) "Cash in Hand (1010)" else resolvedBankLabel
        Triple(
          srcLbl,
          "Owner Drawings (3010)",
          listOf(
            Triple("3010", "Owner Capital", amt to 0.0),
            Triple(srcAcc.first, srcAcc.second, 0.0 to amt)
          )
        )
      }
      "BANK_TRANSFER" -> Triple(
        resolvedBankLabel,
        counterpartyLabel.ifBlank { "Destination Bank / Wallet" },
        listOf(
          Triple("1020", "Bank Account", amt to 0.0),
          Triple("1020", "Bank Account", 0.0 to amt)
        )
      )
      "BANK_CHARGE" -> Triple(
        resolvedBankLabel,
        "Bank Charges / Operating Expense (5030)",
        listOf(
          Triple("5030", "Operating & Rent Expense", amt to 0.0),
          Triple("1020", "Bank Account", 0.0 to amt)
        )
      )
      "BANK_INTEREST" -> Triple(
        "Bank Interest / Other Income (4020)",
        resolvedBankLabel,
        listOf(
          Triple("1020", "Bank Account", amt to 0.0),
          Triple("4020", "Service Revenue", 0.0 to amt)
        )
      )
      "LOAN_IN" -> {
        val targetAcc = if (useCashInsteadOfBank) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        val targetLbl = if (useCashInsteadOfBank) "Cash in Hand (1010)" else resolvedBankLabel
        Triple(
          "Loan / Deposit Received (2050)",
          targetLbl,
          listOf(
            Triple(targetAcc.first, targetAcc.second, amt to 0.0),
            Triple("2050", "Loans & Deposits Payable", 0.0 to amt)
          )
        )
      }
      "LOAN_REPAID" -> {
        val srcAcc = if (useCashInsteadOfBank) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        val srcLbl = if (useCashInsteadOfBank) "Cash in Hand (1010)" else resolvedBankLabel
        Triple(
          srcLbl,
          "Loan / Deposit Repaid (2050)",
          listOf(
            Triple("2050", "Loans & Deposits Payable", amt to 0.0),
            Triple(srcAcc.first, srcAcc.second, 0.0 to amt)
          )
        )
      }
      else -> return Result.failure(IllegalArgumentException("Unsupported Cash & Bank transaction type."))
    }

    val txnId = db.withTransaction {
      ensureExtendedAccounts(orgId)
      val id = dao.insertCashBankTxn(
        CashBankTxnEntity(
          organizationId = orgId,
          dateBs = dateBs,
          txnType = txnType,
          fromAccountLabel = fromLabel,
          toAccountLabel = toLabel,
          bankAccountId = bankAccountId,
          amount = amt,
          reference = reference.trim(),
          notes = notes.trim()
        )
      )
      postJournal(
        orgId = orgId,
        dateBs = dateBs,
        refType = "CASH_BANK",
        refId = id,
        refNo = "CB-$id",
        description = "$txnType: $fromLabel -> $toLabel${if (reference.isNotBlank()) " (${reference.trim()})" else ""}",
        lines = jLines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CASH_BANK",
          recordTitle = "CB-$id · $txnType",
          details = "$fromLabel -> $toLabel, amount: ${CurrencyUtils.formatNpr(amt)}"
        )
      )
      id
    }
    return Result.success(txnId)
  }

  suspend fun cancelCashBankTxn(orgId: Long, txnId: Long, reason: String): Result<Unit> {
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("Reason is mandatory."))
    val txn = dao.getCashBankTxnById(txnId) ?: return Result.failure(IllegalStateException("Entry not found."))
    if (txn.status == "CANCELLED") return Result.failure(IllegalStateException("Entry already cancelled."))

    val amt = txn.amount
    val revLines = when (txn.txnType) {
      "DEPOSIT_TO_BANK" -> listOf(Triple("1010", "Cash in Hand", amt to 0.0), Triple("1020", "Bank Account", 0.0 to amt))
      "WITHDRAW_TO_CASH" -> listOf(Triple("1020", "Bank Account", amt to 0.0), Triple("1010", "Cash in Hand", 0.0 to amt))
      "CAPITAL_INFLOW" -> {
        val isCash = txn.toAccountLabel.contains("1010")
        val targetAcc = if (isCash) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        listOf(Triple("3010", "Owner Capital", amt to 0.0), Triple(targetAcc.first, targetAcc.second, 0.0 to amt))
      }
      "OWNER_DRAWING" -> {
        val isCash = txn.fromAccountLabel.contains("1010")
        val srcAcc = if (isCash) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        listOf(Triple(srcAcc.first, srcAcc.second, amt to 0.0), Triple("3010", "Owner Capital", 0.0 to amt))
      }
      "BANK_TRANSFER" -> listOf(Triple("1020", "Bank Account", amt to 0.0), Triple("1020", "Bank Account", 0.0 to amt))
      "BANK_CHARGE" -> listOf(Triple("1020", "Bank Account", amt to 0.0), Triple("5030", "Operating & Rent Expense", 0.0 to amt))
      "BANK_INTEREST" -> listOf(Triple("4020", "Service Revenue", amt to 0.0), Triple("1020", "Bank Account", 0.0 to amt))
      "LOAN_IN" -> {
        val isCash = txn.toAccountLabel.contains("1010")
        val targetAcc = if (isCash) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        listOf(Triple("2050", "Loans & Deposits Payable", amt to 0.0), Triple(targetAcc.first, targetAcc.second, 0.0 to amt))
      }
      "LOAN_REPAID" -> {
        val isCash = txn.fromAccountLabel.contains("1010")
        val srcAcc = if (isCash) "1010" to "Cash in Hand" else "1020" to "Bank Account"
        listOf(Triple(srcAcc.first, srcAcc.second, amt to 0.0), Triple("2050", "Loans & Deposits Payable", 0.0 to amt))
      }
      else -> emptyList()
    }

    db.withTransaction {
      dao.updateCashBankTxn(txn.copy(status = "CANCELLED", cancelledReason = reason.trim()))
      postJournal(
        orgId = orgId,
        dateBs = BikramSambat.todayBs().toIsoBs(),
        refType = "CASH_BANK_CANCEL",
        refId = txn.id,
        refNo = "CB-${txn.id}",
        description = "Reversed CB-${txn.id}: ${reason.trim()}",
        lines = revLines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "CANCEL",
          recordTitle = "CB-${txn.id}",
          details = "reason: ${reason.trim()}"
        )
      )
    }
    return Result.success(Unit)
  }

  // Fixed Assets & Nepal Income Tax Act 2058 Schedule 2 Depreciation
  suspend fun addFixedAsset(
    orgId: Long,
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
  ): Result<Long> {
    if (name.isBlank()) return Result.failure(IllegalArgumentException("Asset name is required."))
    if (cost <= 0.0) return Result.failure(IllegalArgumentException("Asset cost must be greater than zero."))
    if (salvageValue < 0.0 || salvageValue >= cost) {
      return Result.failure(IllegalArgumentException("Salvage value must be >= 0 and less than cost."))
    }
    if (depreciationRate <= 0.0 || depreciationRate > 100.0) {
      return Result.failure(IllegalArgumentException("Depreciation rate must be between 0 and 100%."))
    }
    if (BikramSambat.parseIsoBs(purchaseDateBs) == null) {
      return Result.failure(IllegalArgumentException("Enter a valid Bikram Sambat date (YYYY-MM-DD)."))
    }

    val cleanCost = CurrencyUtils.round2(cost)
    val cleanSalvage = CurrencyUtils.round2(salvageValue)

    val id = db.withTransaction {
      ensureExtendedAccounts(orgId)
      val existingCount = dao.observeFixedAssets(orgId).first().size
      val resolvedCode = assetCode.trim().ifBlank { "FA-${(existingCount + 1).toString().padStart(3, '0')}" }
      val newId = dao.insertFixedAsset(
        FixedAssetEntity(
          organizationId = orgId,
          assetCode = resolvedCode,
          name = name.trim(),
          taxBlock = taxBlock,
          depreciationRate = CurrencyUtils.round2(depreciationRate),
          purchaseDateBs = purchaseDateBs,
          cost = cleanCost,
          salvageValue = cleanSalvage,
          vendorName = vendorName.trim(),
          billNo = billNo.trim(),
          paymentMethod = paymentMethod,
          notes = notes.trim()
        )
      )
      val creditAcc = when (paymentMethod) {
        "Cash" -> "1010" to "Cash in Hand"
        "Credit / Payable" -> "2010" to "Accounts Payable"
        "Owner Capital" -> "3010" to "Owner Capital"
        else -> "1020" to "Bank Account"
      }
      postJournal(
        orgId = orgId,
        dateBs = purchaseDateBs,
        refType = "FIXED_ASSET",
        refId = newId,
        refNo = resolvedCode,
        description = "Acquired fixed asset: ${name.trim()} ($taxBlock @ $depreciationRate%)",
        lines = listOf(
          Triple("1080", "Fixed Assets", cleanCost to 0.0),
          Triple(creditAcc.first, creditAcc.second, 0.0 to cleanCost)
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "FIXED_ASSET",
          recordTitle = "$resolvedCode · ${name.trim()}",
          details = "cost: ${CurrencyUtils.formatNpr(cleanCost)}, block: $taxBlock ($depreciationRate%), paid via $paymentMethod"
        )
      )
      newId
    }
    return Result.success(id)
  }

  suspend fun runFixedAssetDepreciation(
    orgId: Long,
    assetId: Long?,
    periodLabel: String,
    dateBs: String
  ): Result<Int> {
    if (periodLabel.isBlank()) return Result.failure(IllegalArgumentException("Period / Fiscal year label is required."))
    if (BikramSambat.parseIsoBs(dateBs) == null) {
      return Result.failure(IllegalArgumentException("Enter a valid Bikram Sambat date (YYYY-MM-DD)."))
    }
    val count = db.withTransaction {
      ensureExtendedAccounts(orgId)
      val targets = if (assetId != null) {
        listOfNotNull(dao.getFixedAssetById(assetId)).filter { it.status == "ACTIVE" }
      } else {
        dao.observeFixedAssets(orgId).first().filter { it.status == "ACTIVE" }
      }
      var processed = 0
      for (asset in targets) {
        val openingWdv = CurrencyUtils.round2((asset.cost - asset.accumulatedDepreciation).coerceAtLeast(0.0))
        val depreciableRemaining = CurrencyUtils.round2((openingWdv - asset.salvageValue).coerceAtLeast(0.0))
        if (depreciableRemaining <= 0.0) continue
        val rawDep = CurrencyUtils.round2(openingWdv * (asset.depreciationRate / 100.0))
        val depAmount = CurrencyUtils.round2(minOf(rawDep, depreciableRemaining))
        if (depAmount <= 0.0) continue
        val closingWdv = CurrencyUtils.round2(openingWdv - depAmount)
        val newAccDep = CurrencyUtils.round2(asset.accumulatedDepreciation + depAmount)
        dao.updateFixedAsset(asset.copy(accumulatedDepreciation = newAccDep))
        val runId = dao.insertDepreciationRun(
          DepreciationRunEntity(
            organizationId = orgId,
            assetId = asset.id,
            assetName = "${asset.assetCode} · ${asset.name}",
            taxBlock = asset.taxBlock,
            periodLabel = periodLabel.trim(),
            dateBs = dateBs,
            openingWdv = openingWdv,
            depreciationAmount = depAmount,
            closingWdv = closingWdv
          )
        )
        postJournal(
          orgId = orgId,
          dateBs = dateBs,
          refType = "DEPRECIATION",
          refId = runId,
          refNo = "DEP-${asset.assetCode}",
          description = "Depreciation ($periodLabel): ${asset.name} @ ${asset.depreciationRate}%",
          lines = listOf(
            Triple("5050", "Depreciation Expense", depAmount to 0.0),
            Triple("1085", "Accumulated Depreciation", 0.0 to depAmount)
          )
        )
        processed++
      }
      if (processed > 0) {
        dao.insertActivityLog(
          ActivityLogEntity(
            organizationId = orgId,
            action = "DEPRECIATION",
            recordTitle = "Depreciation ($periodLabel)",
            details = "Posted depreciation for $processed asset(s) on $dateBs"
          )
        )
      }
      processed
    }
    return if (count == 0) {
      Result.failure(IllegalStateException("No active assets with remaining depreciable value."))
    } else {
      Result.success(count)
    }
  }

  suspend fun disposeFixedAsset(
    orgId: Long,
    assetId: Long,
    disposalDateBs: String,
    disposalAmount: Double,
    settlementMethod: String,
    reason: String
  ): Result<Unit> {
    if (reason.isBlank()) return Result.failure(IllegalArgumentException("Disposal reason is mandatory."))
    if (disposalAmount < 0.0) return Result.failure(IllegalArgumentException("Disposal proceeds cannot be negative."))
    if (BikramSambat.parseIsoBs(disposalDateBs) == null) {
      return Result.failure(IllegalArgumentException("Enter a valid Bikram Sambat date (YYYY-MM-DD)."))
    }
    val asset = dao.getFixedAssetById(assetId) ?: return Result.failure(IllegalStateException("Fixed asset not found."))
    if (asset.status == "DISPOSED") return Result.failure(IllegalStateException("Asset already disposed."))

    val proceeds = CurrencyUtils.round2(disposalAmount)
    val wdv = CurrencyUtils.round2((asset.cost - asset.accumulatedDepreciation).coerceAtLeast(0.0))
    val gainOrLoss = CurrencyUtils.round2(proceeds - wdv)

    db.withTransaction {
      ensureExtendedAccounts(orgId)
      dao.updateFixedAsset(
        asset.copy(
          status = "DISPOSED",
          disposalDateBs = disposalDateBs,
          disposalAmount = proceeds,
          disposalReason = reason.trim()
        )
      )
      val jLines = mutableListOf<Triple<String, String, Pair<Double, Double>>>()
      if (proceeds > 0.0) {
        val drAcc = when (settlementMethod) {
          "Cash" -> "1010" to "Cash in Hand"
          "Receivable" -> "1030" to "Accounts Receivable"
          else -> "1020" to "Bank Account"
        }
        jLines += Triple(drAcc.first, drAcc.second, proceeds to 0.0)
      }
      if (asset.accumulatedDepreciation > 0.0) {
        jLines += Triple("1085", "Accumulated Depreciation", asset.accumulatedDepreciation to 0.0)
      }
      if (gainOrLoss < 0.0) {
        jLines += Triple("5030", "Operating & Rent Expense", CurrencyUtils.round2(-gainOrLoss) to 0.0)
      } else if (gainOrLoss > 0.0) {
        jLines += Triple("4020", "Service Revenue", 0.0 to gainOrLoss)
      }
      jLines += Triple("1080", "Fixed Assets", 0.0 to asset.cost)

      postJournal(
        orgId = orgId,
        dateBs = disposalDateBs,
        refType = "ASSET_DISPOSAL",
        refId = asset.id,
        refNo = "DISP-${asset.assetCode}",
        description = "Disposed ${asset.name}: proceeds ${CurrencyUtils.formatNpr(proceeds, false)}, reason: ${reason.trim()}",
        lines = jLines
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = orgId,
          action = "ASSET_DISPOSAL",
          recordTitle = "${asset.assetCode} · ${asset.name}",
          details = "proceeds: ${CurrencyUtils.formatNpr(proceeds)}, WDV: ${CurrencyUtils.formatNpr(wdv)}, reason: ${reason.trim()}"
        )
      )
    }
    return Result.success(Unit)
  }

  // CBMS Sync
  suspend fun syncPendingCbms(orgId: Long): Result<String> {
    val org = dao.getOrganizationById(orgId) ?: return Result.failure(IllegalStateException("Organization not found."))
    if (!org.cbmsEnabled) return Result.failure(IllegalStateException("IRD CBMS is not enabled in Settings."))
    val pending = dao.getUnsyncedBills(orgId)
    if (pending.isEmpty()) return Result.success("All issued bills are already synced with IRD CBMS.")
    var successCount = 0
    var failCount = 0
    for (bill in pending) {
      val ok = attemptCbmsSubmission(
        org = org,
        bill = bill,
        isCancellationReturn = (bill.status == "CANCELLED" || bill.billType == "CREDIT_NOTE")
      )
      if (ok) successCount++ else failCount++
    }
    return Result.success("CBMS Sync: $successCount succeeded, $failCount queued/failed.")
  }

  private suspend fun attemptCbmsSubmission(
    org: OrganizationEntity,
    bill: BillEntity,
    isCancellationReturn: Boolean
  ): Boolean {
    val result = cbmsClient.submitBill(org, bill, isCancellationReturn)
    db.withTransaction {
      dao.updateBill(
        bill.copy(
          cbmsSynced = result.success,
          cbmsRealTime = result.success,
          cbmsStatusMessage = result.message
        )
      )
      dao.insertCbmsLog(
        CbmsLogEntity(
          organizationId = org.id,
          billId = bill.id,
          billNumber = bill.billNumber,
          submissionType = if (isCancellationReturn) "BILL_RETURN" else "BILL",
          status = if (result.success) "SYNCED" else if (result.httpCode == null) "QUEUED" else "FAILED",
          isRealTime = result.success,
          httpCode = result.httpCode,
          responseMessage = result.message
        )
      )
      dao.insertActivityLog(
        ActivityLogEntity(
          organizationId = org.id,
          action = "CBMS_SYNC",
          recordTitle = bill.billNumber,
          details = if (result.success) "Synced to IRD CBMS" else result.message
        )
      )
    }
    return result.success
  }

  suspend fun logBackupAction(orgId: Long, action: String, details: String) {
    dao.insertActivityLog(
      ActivityLogEntity(
        organizationId = orgId,
        action = action,
        recordTitle = "Database Backup",
        details = details
      )
    )
  }

  private suspend fun allocateNextBillNumber(orgId: Long, fiscalYear: String, billType: String): String {
    return when (billType) {
      "CREDIT_NOTE" -> {
        val existing = dao.getIssuedNoteNumbersForFiscalYear(orgId, fiscalYear, "CREDIT_NOTE")
        val maxSeq = existing.mapNotNull { it.substringAfterLast("-").toIntOrNull() }.maxOrNull() ?: 0
        "CN-$fiscalYear-${(maxSeq + 1).toString().padStart(6, '0')}"
      }
      "DEBIT_NOTE" -> {
        val existing = dao.getIssuedNoteNumbersForFiscalYear(orgId, fiscalYear, "DEBIT_NOTE")
        val maxSeq = existing.mapNotNull { it.substringAfterLast("-").toIntOrNull() }.maxOrNull() ?: 0
        "DN-$fiscalYear-${(maxSeq + 1).toString().padStart(6, '0')}"
      }
      else -> {
        val existing = dao.getIssuedInvoiceNumbersForFiscalYear(orgId, fiscalYear)
        val maxSeq = existing.mapNotNull { it.substringAfterLast("-").toIntOrNull() }.maxOrNull() ?: 0
        "$fiscalYear-${(maxSeq + 1).toString().padStart(6, '0')}"
      }
    }
  }

  private suspend fun postJournal(
    orgId: Long,
    dateBs: String,
    refType: String,
    refId: Long,
    refNo: String,
    description: String,
    lines: List<Triple<String, String, Pair<Double, Double>>>
  ) {
    if (lines.isEmpty()) return
    val entryId = dao.insertJournalEntry(
      JournalEntryEntity(
        organizationId = orgId,
        dateBs = dateBs,
        referenceType = refType,
        referenceId = refId,
        referenceNo = refNo,
        description = description
      )
    )
    dao.insertJournalLines(
      lines.map { (code, name, dc) ->
        JournalLineEntity(
          journalEntryId = entryId,
          organizationId = orgId,
          accountCode = code,
          accountName = name,
          debit = CurrencyUtils.round2(dc.first),
          credit = CurrencyUtils.round2(dc.second)
        )
      }
    )
  }
}
