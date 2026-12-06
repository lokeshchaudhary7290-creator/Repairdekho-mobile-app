package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.BookingDao
import com.example.data.local.dao.BrandDao
import com.example.data.local.dao.DeviceModelDao
import com.example.data.local.dao.DeviceServiceDao
import com.example.data.local.dao.DiscountCodeDao
import com.example.data.local.dao.MobileRepairOrderDao
import com.example.data.local.dao.RepairIssueDao
import com.example.data.local.dao.RepairServiceDao
import com.example.data.local.dao.ReviewDao
import com.example.data.local.dao.ServiceableAreaDao
import com.example.data.local.dao.SyncHistoryDao
import com.example.data.local.dao.UserPreferenceDao
import com.example.data.local.dao.WarrantyClaimDao
import com.example.data.local.entity.BookingEntity
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.local.entity.DiscountCodeEntity
import com.example.data.local.entity.MobileRepairOrderEntity
import com.example.data.local.entity.RepairIssueEntity
import com.example.data.local.entity.RepairOrderStatusHistoryEntity
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ReviewEntity
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.local.entity.SyncHistoryEntity
import com.example.data.local.entity.UserPreferenceEntity
import com.example.data.local.entity.WarrantyClaimEntity

@Database(
    entities = [
        BookingEntity::class,
        UserPreferenceEntity::class,
        ServiceableAreaEntity::class,
        DeviceModel::class,
        RepairIssueEntity::class,
        DiscountCodeEntity::class,
        DeviceServiceEntity::class,
        RepairService::class,
        ReviewEntity::class,
        WarrantyClaimEntity::class,
        SyncHistoryEntity::class,
        BrandEntity::class,
        MobileRepairOrderEntity::class,
        RepairOrderStatusHistoryEntity::class
    ],
    version = 16,
    exportSchema = true
)
abstract class RepairDatabase : RoomDatabase() {

    abstract fun bookingDao(): BookingDao
    abstract fun brandDao(): BrandDao
    abstract fun mobileRepairOrderDao(): MobileRepairOrderDao
    abstract fun userPreferenceDao(): UserPreferenceDao
    abstract fun serviceableAreaDao(): ServiceableAreaDao
    abstract fun deviceModelDao(): DeviceModelDao
    abstract fun repairIssueDao(): RepairIssueDao
    abstract fun discountCodeDao(): DiscountCodeDao
    abstract fun deviceServiceDao(): DeviceServiceDao
    abstract fun repairServiceDao(): RepairServiceDao
    abstract fun reviewDao(): ReviewDao
    abstract fun warrantyClaimDao(): WarrantyClaimDao
    abstract fun syncHistoryDao(): SyncHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: RepairDatabase? = null

        private fun hasTable(db: SupportSQLiteDatabase, tableName: String): Boolean {
            db.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
                arrayOf(tableName)
            ).use { cursor ->
                return cursor.moveToFirst()
            }
        }

        private fun hasColumn(
            db: SupportSQLiteDatabase,
            tableName: String,
            columnName: String
        ): Boolean {
            if (!hasTable(db, tableName)) return false
            db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == columnName) {
                        return true
                    }
                }
            }
            return false
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            tableName: String,
            columnName: String,
            definitionSql: String
        ) {
            if (!hasColumn(db, tableName, columnName)) {
                db.execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $definitionSql")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `discount_codes` (
                        `code` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `discountAmount` INTEGER NOT NULL,
                        `discountType` TEXT NOT NULL,
                        `minOrderValue` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `addedTimestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`code`)
                    )
                    """.trimIndent()
                )
                addColumnIfMissing(db, "repair_bookings", "alternatePhone", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "landmark", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "issuesDetails", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "customerNote", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `device_services` (
                        `id` TEXT NOT NULL,
                        `deviceModelId` TEXT NOT NULL,
                        `serviceId` TEXT NOT NULL,
                        `serviceTitle` TEXT NOT NULL,
                        `serviceSubtitle` TEXT NOT NULL,
                        `tagText` TEXT NOT NULL,
                        `warrantyText` TEXT NOT NULL,
                        `cost` INTEGER NOT NULL,
                        `turnaroundMinutes` INTEGER NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_device_services_deviceModelId` ON `device_services` (`deviceModelId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_device_services_serviceId` ON `device_services` (`serviceId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_device_services_deviceModelId_serviceId` ON `device_services` (`deviceModelId`, `serviceId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `repair_services` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `cost` INTEGER NOT NULL,
                        `turnaroundMinutes` INTEGER NOT NULL,
                        `warrantyMonths` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `tagText` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastUpdated` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customer_reviews` (
                        `id` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `deviceModelId` TEXT NOT NULL,
                        `deviceModelName` TEXT NOT NULL,
                        `brandId` TEXT NOT NULL,
                        `serviceId` TEXT NOT NULL,
                        `serviceTitle` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `reviewText` TEXT NOT NULL,
                        `dateText` TEXT NOT NULL,
                        `isVerifiedDoorstep` INTEGER NOT NULL,
                        `turnaroundMinutes` INTEGER NOT NULL,
                        `helpfulCount` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "user_preferences", "savedCartItemIds", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "repair_bookings", "technicianUid", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "technicianNotes", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "proofPhotoUris", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "paymentCollectionStatus", "TEXT NOT NULL DEFAULT 'Pending'")
                addColumnIfMissing(db, "repair_bookings", "completionOtp", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "repair_bookings", "paymentMethod", "TEXT NOT NULL DEFAULT 'Pay After Service'")
                addColumnIfMissing(db, "repair_bookings", "paymentReference", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "completedAtMillis", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "repair_bookings", "warrantyMonths", "INTEGER NOT NULL DEFAULT 6")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `warranty_claims` (
                        `claimId` TEXT NOT NULL,
                        `bookingId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `customerPhone` TEXT NOT NULL,
                        `deviceModelName` TEXT NOT NULL,
                        `brandName` TEXT NOT NULL,
                        `issueDescription` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `resolutionNotes` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`claimId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warranty_claims_bookingId` ON `warranty_claims` (`bookingId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_warranty_claims_status` ON `warranty_claims` (`status`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "repair_bookings", "selectedAccessories", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "repair_bookings", "lastSyncedAtMillis", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "repair_bookings", "hasPendingOfflineSync", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "repair_bookings", "lastLocalModifiedAtMillis", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "user_preferences", "autoPushNotificationsEnabled", "INTEGER NOT NULL DEFAULT 1")
                addColumnIfMissing(db, "user_preferences", "manualForceOfflineSyncEnabled", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookingId` TEXT NOT NULL,
                        `triggerSource` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `attemptedCount` INTEGER NOT NULL,
                        `syncedCount` INTEGER NOT NULL,
                        `failedCount` INTEGER NOT NULL,
                        `message` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_history_timestampMillis` ON `sync_history` (`timestampMillis`)")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `device_brands` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `shortCode` TEXT NOT NULL,
                        `brandColorHex` INTEGER NOT NULL,
                        `textColorHex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastUpdated` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_device_brands_sortOrder` ON `device_brands` (`sortOrder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_device_models_brandId` ON `device_models` (`brandId`)")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mobile_repair_orders` (
                        `orderId` TEXT NOT NULL,
                        `bookingId` TEXT NOT NULL,
                        `deviceBrand` TEXT NOT NULL,
                        `deviceModel` TEXT NOT NULL,
                        `issueDescription` TEXT NOT NULL,
                        `preferredAppointmentTime` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `customerPhone` TEXT NOT NULL,
                        `customerAddress` TEXT NOT NULL,
                        `selectedServiceTitle` TEXT NOT NULL,
                        `estimatedPrice` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`orderId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mobile_repair_orders_status` ON `mobile_repair_orders` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mobile_repair_orders_createdAtMillis` ON `mobile_repair_orders` (`createdAtMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `repair_order_status_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `orderId` TEXT NOT NULL,
                        `previousStatus` TEXT NOT NULL,
                        `newStatus` TEXT NOT NULL,
                        `statusNote` TEXT NOT NULL,
                        `updatedBy` TEXT NOT NULL,
                        `changedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_repair_order_status_history_orderId` ON `repair_order_status_history` (`orderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_repair_order_status_history_changedAtMillis` ON `repair_order_status_history` (`changedAtMillis`)")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16
        )

        fun getInstance(context: Context): RepairDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RepairDatabase::class.java,
                    "repairdekho_database"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
