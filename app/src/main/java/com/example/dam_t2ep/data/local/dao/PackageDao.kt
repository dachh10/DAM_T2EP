package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.dam_t2ep.data.local.entity.PackageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PackageDao {
    @Insert
    suspend fun insertPackage(packageEntity: PackageEntity)

    @Update
    suspend fun updatePackage(packageEntity: PackageEntity)

    @Query("SELECT * FROM packages WHERE tracking = :tracking")
    suspend fun getPackageByTracking(tracking: String): PackageEntity?

    @Query("SELECT * FROM packages WHERE barcode = :barcode")
    suspend fun getPackageByBarcode(barcode: String): PackageEntity?

    @Query("SELECT * FROM packages WHERE id = :id")
    suspend fun getPackageById(id: String): PackageEntity?

    @Query("SELECT * FROM packages WHERE destinationId = :destinationId")
    fun getPackagesByDestination(destinationId: String): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages WHERE category = :category")
    fun getPackagesByCategory(category: String): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages WHERE status = :status")
    fun getPackagesByStatus(status: String): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages")
    fun getAllPackages(): Flow<List<PackageEntity>>
}