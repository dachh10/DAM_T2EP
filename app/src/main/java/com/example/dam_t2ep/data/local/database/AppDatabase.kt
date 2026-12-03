package com.example.dam_t2ep.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.dam_t2ep.data.local.dao.DeliveryDao
import com.example.dam_t2ep.data.local.dao.DestinationDao
import com.example.dam_t2ep.data.local.dao.EvidenceDao
import com.example.dam_t2ep.data.local.dao.IncidentDao
import com.example.dam_t2ep.data.local.dao.OperatorDao
import com.example.dam_t2ep.data.local.dao.PackageDao
import com.example.dam_t2ep.data.local.entity.DeliveryEntity
import com.example.dam_t2ep.data.local.entity.DestinationEntity
import com.example.dam_t2ep.data.local.entity.EvidenceEntity
import com.example.dam_t2ep.data.local.entity.IncidentEntity
import com.example.dam_t2ep.data.local.entity.OperatorEntity
import com.example.dam_t2ep.data.local.entity.PackageEntity

@Database(
    entities = [
        OperatorEntity::class,
        DestinationEntity::class,
        PackageEntity::class,
        DeliveryEntity::class,
        EvidenceEntity::class,
        IncidentEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun operatorDao(): OperatorDao
    abstract fun destinationDao(): DestinationDao
    abstract fun packageDao(): PackageDao
    abstract fun deliveryDao(): DeliveryDao
    abstract fun evidenceDao(): EvidenceDao
    abstract fun incidentDao(): IncidentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE packages ADD COLUMN barcode TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medical_logistics_db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}