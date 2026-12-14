package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "organizations")
data class OrganizationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val businessName: String,
  val businessNameNepali: String = "",
  val panVatNumber: String,
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val isVatRegistered: Boolean = true,
  val incomeTaxRate: Double = 25.0,
  val invoiceLayoutStyle: String = "Classic Grid",
  val invoiceMainColorHex: String = "#1E3A5F",
  val invoiceAccentColorHex: String = "#64748B",
  val invoiceFooterNote: String = "Thank you for your business.",
  val cbmsEnabled: Boolean = false,
  val cbmsUsername: String = "",
  val cbmsPassword: String = "",
  val cbmsServerUrl: String = "https://cbapi.ird.gov.np",
  val trialStartedAtMillis: Long = System.currentTimeMillis(),
  val licenseKey: String = "",
  val isLicenseActivated: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "parties",
  indices = [Index("organizationId")]
)
data class PartyEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val name: String,
  val type: String, // CUSTOMER, SUPPLIER, BOTH
  val pan: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val openingBalance: Double = 0.0,
  val isRemoved: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "items",
  indices = [Index("organizationId")]
)
data class ItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val name: String,
  val sku: String = "",
  val hsCode: String = "",
  val unit: String = "Pcs",
  val salePrice: Double,
  val purchasePrice: Double = 0.0,
  val vatApplicable: Boolean = true,
  val openingStock: Double = 0.0,
  val currentStock: Double = 0.0,
  val lowStockThreshold: Double = 5.0,
  val isService: Boolean = false,
  val isRemoved: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "stock_movements",
  indices = [Index("organizationId"), Index("itemId")]
)
data class StockMovementEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val itemId: Long,
  val itemName: String,
  val movementType: String, // OPENING, SALE, SALE_CANCEL, CREDIT_NOTE, PURCHASE, PURCHASE_CANCEL, ADJUSTMENT
  val quantityDelta: Double,
  val balanceAfter: Double,
  val referenceNo: String = "",
  val reason: String = "",
  val dateBs: String,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "bills",
  indices = [Index("organizationId"), Index("fiscalYear")]
)
data class BillEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val fiscalYear: String,
  val billNumber: String,
  val billType: String, // TAX_INVOICE, ABBREVIATED_TAX_INVOICE, PAN_INVOICE, CREDIT_NOTE, DEBIT_NOTE
  val status: String, // DRAFT, ISSUED, CANCELLED
  val partyId: Long? = null,
  val buyerName: String,
  val buyerPan: String = "",
  val buyerAddress: String = "",
  val dateBs: String,
  val dateAd: String,
  val paymentMethod: String = "Cash",
  val subtotal: Double = 0.0,
  val discountTotal: Double = 0.0,
  val taxableAmount: Double = 0.0,
  val nonTaxableAmount: Double = 0.0,
  val exportSalesAmount: Double = 0.0,
  val vatAmount: Double = 0.0,
  val totalAmount: Double = 0.0,
  val paidAmount: Double = 0.0,
  val tenderedAmount: Double = 0.0,
  val notes: String = "",
  val originalBillId: Long? = null,
  val originalBillNumber: String? = null,
  val printCount: Int = 0,
  val firstPrintedAtMillis: Long? = null,
  val firstPrintedBy: String? = null,
  val isActive: Boolean = true,
  val cancelledReason: String? = null,
  val cancelledBy: String? = null,
  val cancelledAtMillis: Long? = null,
  val cbmsSynced: Boolean = false,
  val cbmsRealTime: Boolean = false,
  val cbmsStatusMessage: String = "",
  val issuedBy: String = "owner",
  val issuedAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "bill_lines",
  indices = [Index("billId"), Index("organizationId")]
)
data class BillLineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val billId: Long,
  val organizationId: Long,
  val itemId: Long? = null,
  val description: String,
  val hsCode: String = "",
  val unit: String = "Pcs",
  val quantity: Double,
  val rate: Double,
  val discountPercent: Double = 0.0,
  val vatRate: Double = 13.0,
  val taxableAmount: Double,
  val vatAmount: Double,
  val lineTotal: Double
)

@Entity(
  tableName = "pos_holds",
  indices = [Index("organizationId")]
)
data class PosHoldEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val label: String,
  val buyerPartyId: Long? = null,
  val buyerName: String = "Cash customer",
  val buyerPan: String = "",
  val linesJson: String,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "payments",
  indices = [Index("organizationId"), Index("partyId"), Index("billId"), Index("purchaseId")]
)
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val direction: String, // RECEIVED, PAID
  val partyId: Long? = null,
  val partyName: String,
  val billId: Long? = null,
  val purchaseId: Long? = null,
  val billNumber: String = "",
  val dateBs: String,
  val amount: Double,
  val tdsDeducted: Double = 0.0,
  val method: String = "Cash",
  val reference: String = "",
  val isRemoved: Boolean = false,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "purchases",
  indices = [Index("organizationId")]
)
data class PurchaseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val supplierId: Long? = null,
  val supplierName: String,
  val supplierPan: String = "",
  val supplierAddress: String = "",
  val supplierBillNo: String,
  val dateBs: String,
  val dateAd: String,
  val paymentMethod: String = "Credit",
  val isImport: Boolean = false,
  val customsDeclarationNo: String = "",
  val customsDuty: Double = 0.0,
  val exciseDuty: Double = 0.0,
  val tdsCategory: String = "None",
  val tdsAmount: Double = 0.0,
  val subtotal: Double = 0.0,
  val discountTotal: Double = 0.0,
  val taxableAmount: Double = 0.0,
  val nonTaxableAmount: Double = 0.0,
  val vatAmount: Double = 0.0,
  val totalAmount: Double = 0.0,
  val paidAmount: Double = 0.0,
  val remarks: String = "",
  val status: String = "ACTIVE", // ACTIVE, CANCELLED
  val cancelledReason: String? = null,
  val cancelledBy: String? = null,
  val cancelledAtMillis: Long? = null,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "purchase_lines",
  indices = [Index("purchaseId"), Index("organizationId")]
)
data class PurchaseLineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val purchaseId: Long,
  val organizationId: Long,
  val itemId: Long? = null,
  val description: String,
  val unit: String = "Pcs",
  val quantity: Double,
  val rate: Double,
  val discountPercent: Double = 0.0,
  val vatRate: Double = 13.0,
  val taxableAmount: Double,
  val vatAmount: Double,
  val lineTotal: Double
)

@Entity(
  tableName = "expenses",
  indices = [Index("organizationId")]
)
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val dateBs: String,
  val category: String,
  val paidTo: String,
  val supplierPan: String = "",
  val supplierBillNo: String = "",
  val paidBy: String = "Cash",
  val amountBeforeVat: Double,
  val vatAmount: Double = 0.0,
  val tdsRate: Double = 0.0,
  val tdsAmount: Double = 0.0,
  val totalAmount: Double,
  val notes: String = "",
  val status: String = "ACTIVE", // ACTIVE, CANCELLED
  val cancelledReason: String? = null,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "employees",
  indices = [Index("organizationId")]
)
data class EmployeeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val name: String,
  val pan: String = "",
  val designation: String = "",
  val maritalStatus: String = "SINGLE", // SINGLE, MARRIED
  val monthlyBasicSalary: Double,
  val monthlyAllowance: Double = 0.0,
  val ssfApplicable: Boolean = true,
  val isActive: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "payroll_runs",
  indices = [Index("organizationId"), Index("employeeId")]
)
data class PayrollRunEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val employeeId: Long,
  val employeeName: String,
  val monthBs: String,
  val yearBs: Int,
  val monthIndexBs: Int,
  val grossSalary: Double,
  val ssfEmployee: Double,
  val ssfEmployer: Double,
  val incomeTaxTds: Double,
  val socialSecurityTax: Double,
  val netPayable: Double,
  val paidBy: String = "Bank Transfer",
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "tax_deposits",
  indices = [Index("organizationId")]
)
data class TaxDepositEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val taxType: String, // VAT, TDS, ADVANCE_INCOME_TAX
  val periodLabel: String,
  val dateBs: String,
  val amount: Double,
  val voucherNo: String = "",
  val paidBy: String = "Bank Transfer",
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "accounts",
  indices = [Index("organizationId")]
)
data class AccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val code: String,
  val name: String,
  val type: String // Asset, Liability, Equity, Revenue, Expense
)

@Entity(
  tableName = "journal_entries",
  indices = [Index("organizationId")]
)
data class JournalEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val dateBs: String,
  val referenceType: String,
  val referenceId: Long,
  val referenceNo: String,
  val description: String,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "journal_lines",
  indices = [Index("journalEntryId"), Index("organizationId"), Index("accountCode")]
)
data class JournalLineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val journalEntryId: Long,
  val organizationId: Long,
  val accountCode: String,
  val accountName: String,
  val debit: Double = 0.0,
  val credit: Double = 0.0
)

@Entity(
  tableName = "activity_logs",
  indices = [Index("organizationId")]
)
data class ActivityLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val timestampMillis: Long = System.currentTimeMillis(),
  val user: String = "owner",
  val action: String,
  val recordTitle: String,
  val details: String
)

@Entity(
  tableName = "cbms_logs",
  indices = [Index("organizationId"), Index("billId")]
)
data class CbmsLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val billId: Long,
  val billNumber: String,
  val submissionType: String, // BILL, BILL_RETURN
  val status: String, // SYNCED, QUEUED, FAILED
  val isRealTime: Boolean = false,
  val httpCode: Int? = null,
  val responseMessage: String = "",
  val attemptedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "bank_accounts",
  indices = [Index("organizationId")]
)
data class BankAccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val accountName: String,
  val accountType: String, // BANK, WALLET
  val bankName: String = "",
  val accountNumber: String = "",
  val openingBalance: Double = 0.0,
  val isRemoved: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "cash_bank_txns",
  indices = [Index("organizationId")]
)
data class CashBankTxnEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val dateBs: String,
  val txnType: String, // DEPOSIT_TO_BANK, WITHDRAW_TO_CASH, CAPITAL_INFLOW, OWNER_DRAWING, BANK_TRANSFER, BANK_CHARGE, BANK_INTEREST
  val fromAccountLabel: String,
  val toAccountLabel: String,
  val bankAccountId: Long? = null,
  val amount: Double,
  val reference: String = "",
  val notes: String = "",
  val status: String = "ACTIVE", // ACTIVE, CANCELLED
  val cancelledReason: String = "",
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "fixed_assets",
  indices = [Index("organizationId")]
)
data class FixedAssetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val assetCode: String,
  val name: String,
  val taxBlock: String, // BLOCK_A_5, BLOCK_B_25, BLOCK_C_20, BLOCK_D_15, BLOCK_E_INTANGIBLE
  val depreciationRate: Double,
  val purchaseDateBs: String,
  val cost: Double,
  val salvageValue: Double = 0.0,
  val accumulatedDepreciation: Double = 0.0,
  val vendorName: String = "",
  val billNo: String = "",
  val paymentMethod: String = "Bank Transfer",
  val status: String = "ACTIVE", // ACTIVE, DISPOSED
  val disposalDateBs: String? = null,
  val disposalAmount: Double = 0.0,
  val disposalReason: String = "",
  val notes: String = "",
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "depreciation_runs",
  indices = [Index("organizationId"), Index("assetId")]
)
data class DepreciationRunEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val organizationId: Long,
  val assetId: Long,
  val assetName: String,
  val taxBlock: String,
  val periodLabel: String,
  val dateBs: String,
  val openingWdv: Double,
  val depreciationAmount: Double,
  val closingWdv: Double,
  val createdBy: String = "owner",
  val createdAtMillis: Long = System.currentTimeMillis()
)

