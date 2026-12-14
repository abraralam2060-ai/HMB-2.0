package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    OrganizationEntity::class,
    PartyEntity::class,
    ItemEntity::class,
    StockMovementEntity::class,
    BillEntity::class,
    BillLineEntity::class,
    PosHoldEntity::class,
    PaymentEntity::class,
    PurchaseEntity::class,
    PurchaseLineEntity::class,
    ExpenseEntity::class,
    EmployeeEntity::class,
    PayrollRunEntity::class,
    TaxDepositEntity::class,
    AccountEntity::class,
    JournalEntryEntity::class,
    JournalLineEntity::class,
    ActivityLogEntity::class,
    CbmsLogEntity::class,
    BankAccountEntity::class,
    CashBankTxnEntity::class,
    FixedAssetEntity::class,
    DepreciationRunEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun appDao(): AppDao

  companion object {
    const val DB_NAME = "handle_my_business.db"

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `bank_accounts` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `organizationId` INTEGER NOT NULL,
            `accountName` TEXT NOT NULL,
            `accountType` TEXT NOT NULL,
            `bankName` TEXT NOT NULL,
            `accountNumber` TEXT NOT NULL,
            `openingBalance` REAL NOT NULL,
            `isRemoved` INTEGER NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_accounts_organizationId` ON `bank_accounts` (`organizationId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `cash_bank_txns` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `organizationId` INTEGER NOT NULL,
            `dateBs` TEXT NOT NULL,
            `txnType` TEXT NOT NULL,
            `fromAccountLabel` TEXT NOT NULL,
            `toAccountLabel` TEXT NOT NULL,
            `bankAccountId` INTEGER,
            `amount` REAL NOT NULL,
            `reference` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `cancelledReason` TEXT NOT NULL,
            `createdBy` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_bank_txns_organizationId` ON `cash_bank_txns` (`organizationId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `fixed_assets` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `organizationId` INTEGER NOT NULL,
            `assetCode` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `taxBlock` TEXT NOT NULL,
            `depreciationRate` REAL NOT NULL,
            `purchaseDateBs` TEXT NOT NULL,
            `cost` REAL NOT NULL,
            `salvageValue` REAL NOT NULL,
            `accumulatedDepreciation` REAL NOT NULL,
            `vendorName` TEXT NOT NULL,
            `billNo` TEXT NOT NULL,
            `paymentMethod` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `disposalDateBs` TEXT,
            `disposalAmount` REAL NOT NULL,
            `disposalReason` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdBy` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fixed_assets_organizationId` ON `fixed_assets` (`organizationId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `depreciation_runs` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `organizationId` INTEGER NOT NULL,
            `assetId` INTEGER NOT NULL,
            `assetName` TEXT NOT NULL,
            `taxBlock` TEXT NOT NULL,
            `periodLabel` TEXT NOT NULL,
            `dateBs` TEXT NOT NULL,
            `openingWdv` REAL NOT NULL,
            `depreciationAmount` REAL NOT NULL,
            `closingWdv` REAL NOT NULL,
            `createdBy` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_depreciation_runs_organizationId` ON `depreciation_runs` (`organizationId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_depreciation_runs_assetId` ON `depreciation_runs` (`assetId`)")
      }
    }

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          DB_NAME
        )
          .addMigrations(MIGRATION_1_2)
          // Truncate journal mode keeps everything in a single clean SQLite file for 1-click backups
          .setJournalMode(JournalMode.TRUNCATE)
          .build()
          .also { INSTANCE = it }
      }
    }

    fun closeForRestore() {
      synchronized(this) {
        INSTANCE?.close()
        INSTANCE = null
      }
    }
  }
}

