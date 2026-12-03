package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.PackageEntity
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus

fun PackageEntity.toDomain(): MedicalPackage {
    return MedicalPackage(
        id = this.id,
        tracking = this.tracking,
        barcode = this.barcode,
        productName = this.productName,
        category = this.category,
        isControlled = this.isControlled,
        lot = this.lot,
        tempMin = this.tempMin,
        tempMax = this.tempMax,
        expirationDate = this.expirationDate,
        requiresPhoto = this.requiresPhoto,
        requiresVideo = this.requiresVideo,
        specialInstructions = this.specialInstructions,
        destinationId = this.destinationId,
        status = this.status
    )
}

fun MedicalPackage.toEntity(): PackageEntity {
    return PackageEntity(
        id = this.id,
        tracking = this.tracking,
        barcode = this.barcode,
        productName = this.productName,
        category = this.category,
        isControlled = this.isControlled,
        lot = this.lot,
        tempMin = this.tempMin,
        tempMax = this.tempMax,
        expirationDate = this.expirationDate,
        requiresPhoto = this.requiresPhoto,
        requiresVideo = this.requiresVideo,
        specialInstructions = this.specialInstructions,
        destinationId = this.destinationId,
        status = this.status
    )
}