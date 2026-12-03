package com.example.dam_t2ep.domain.model

data class MedicalPackage(
    val id: String,
    val tracking: String,
    val barcode: String?,
    val productName: String,
    val category: PackageCategory,
    val isControlled: Boolean,
    val lot: String,
    val tempMin: Double,
    val tempMax: Double,
    val expirationDate: Long,
    val requiresPhoto: Boolean,
    val requiresVideo: Boolean,
    val specialInstructions: String?,
    val destinationId: String,
    val status: PackageStatus
)