package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.DeliveryEntity
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.ExpirationStatus

fun DeliveryEntity.toDomain(): Delivery {
    return Delivery(
        id = this.id,
        packageId = this.packageId,
        operatorId = this.operatorId,
        deliveredAt = this.deliveredAt,
        registeredTemp = this.registeredTemp,
        tempMinAllowed = this.tempMinAllowed,
        tempMaxAllowed = this.tempMaxAllowed,
        expirationStatus = this.expirationStatus,
        labelChecksOk = this.labelChecksOk,
        gpsLat = this.gpsLat,
        gpsLng = this.gpsLng,
        gpsDistance = this.gpsDistance,
        gpsAccuracy = this.gpsAccuracy,
        gpsValid = this.gpsValid,
        receiverName = this.receiverName,
        receiverRole = this.receiverRole,
        receiverInstitution = this.receiverInstitution,
        receiverIdDoc = this.receiverIdDoc,
        signaturePath = this.signaturePath
    )
}

fun Delivery.toEntity(): DeliveryEntity {
    return DeliveryEntity(
        id = this.id,
        packageId = this.packageId,
        operatorId = this.operatorId,
        deliveredAt = this.deliveredAt,
        registeredTemp = this.registeredTemp,
        tempMinAllowed = this.tempMinAllowed,
        tempMaxAllowed = this.tempMaxAllowed,
        expirationStatus = this.expirationStatus,
        labelChecksOk = this.labelChecksOk,
        gpsLat = this.gpsLat,
        gpsLng = this.gpsLng,
        gpsDistance = this.gpsDistance,
        gpsAccuracy = this.gpsAccuracy,
        gpsValid = this.gpsValid,
        receiverName = this.receiverName,
        receiverRole = this.receiverRole,
        receiverInstitution = this.receiverInstitution,
        receiverIdDoc = this.receiverIdDoc,
        signaturePath = this.signaturePath
    )
}