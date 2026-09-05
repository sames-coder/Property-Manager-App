package dev.samandar.propertymanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import dev.samandar.propertymanager.data.local.converter.Converters
import dev.samandar.propertymanager.data.local.dao.*
import dev.samandar.propertymanager.data.local.entity.*

@Database(
    entities = [
        RoomEntity::class,
        TenantEntity::class,
        ContractEntity::class,
        PaymentEntity::class,
        RoomTariffEntity::class,
        HouseEntity::class

    ],
    version = 14,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun roomDao(): RoomDao
    abstract fun tenantDao(): TenantDao
    abstract fun contractDao(): ContractDao
    abstract fun paymentDao(): PaymentDao
    abstract fun houseDao(): HouseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val DB_NAME = "property_manager_db"

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            ).build()
        }

        /**
         * Restore dan keyin chaqiriladi.
         * Eski instance yopiladi, yangi quriladi —
         * Room yangi fayl bilan ishlaydi.
         */
        fun rebuildAfterRestore(context: Context): AppDatabase {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
                return buildDatabase(context).also { INSTANCE = it }
            }
        }
    }
}