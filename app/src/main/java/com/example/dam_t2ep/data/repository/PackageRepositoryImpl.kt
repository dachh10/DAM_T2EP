package com.example.dam_t2ep.data.repository

import com.example.dam_t2ep.data.local.dao.PackageDao
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.repository.PackageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PackageRepositoryImpl(
    private val packageDao: PackageDao
) : PackageRepository {
    override suspend fun insertPackage(medicalPackage: MedicalPackage) {
        packageDao.insertPackage(medicalPackage.toEntity())
    }

    override suspend fun updatePackage(medicalPackage: MedicalPackage) {
        packageDao.updatePackage(medicalPackage.toEntity())
    }

    override suspend fun getPackageByTracking(tracking: String): MedicalPackage? {
        return packageDao.getPackageByTracking(tracking)?.toDomain()
    }

    override suspend fun getPackageByBarcode(barcode: String): MedicalPackage? {
        return packageDao.getPackageByBarcode(barcode)?.toDomain()
    }

    override suspend fun getPackageById(id: String): MedicalPackage? {
        return packageDao.getPackageById(id)?.toDomain()
    }

    override fun getPackagesByDestination(destinationId: String): Flow<List<MedicalPackage>> {
        return packageDao.getPackagesByDestination(destinationId).map { packages -> packages.map { it.toDomain() } }
    }

    override fun getPackagesByCategory(category: String): Flow<List<MedicalPackage>> {
        return packageDao.getPackagesByCategory(category).map { packages -> packages.map { it.toDomain() } }
    }

    override fun getPackagesByStatus(status: String): Flow<List<MedicalPackage>> {
        return packageDao.getPackagesByStatus(status).map { packages -> packages.map { it.toDomain() } }
    }

    override fun getAllPackages(): Flow<List<MedicalPackage>> {
        return packageDao.getAllPackages().map { packages -> packages.map { it.toDomain() } }
    }
}