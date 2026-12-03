package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.MedicalPackage
import kotlinx.coroutines.flow.Flow

interface PackageRepository {
    suspend fun insertPackage(medicalPackage: MedicalPackage)
    suspend fun updatePackage(medicalPackage: MedicalPackage)
    suspend fun getPackageByTracking(tracking: String): MedicalPackage?
    suspend fun getPackageByBarcode(barcode: String): MedicalPackage?
    suspend fun getPackageById(id: String): MedicalPackage?
    fun getPackagesByDestination(destinationId: String): Flow<List<MedicalPackage>>
    fun getPackagesByCategory(category: String): Flow<List<MedicalPackage>>
    fun getPackagesByStatus(status: String): Flow<List<MedicalPackage>>
    fun getAllPackages(): Flow<List<MedicalPackage>>
}