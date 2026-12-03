package com.example.dam_t2ep.domain.model

data class Delivery(
    val id: Long = 0,
    val packageId: String,
    val operatorId: Long,
    val deliveredAt: Long,
    val registeredTemp: Double,
    val tempMinAllowed: Double,
    val tempMaxAllowed: Double,
    val expirationStatus: ExpirationStatus,
    val labelChecksOk: Boolean,
    val gpsLat: Double,
    val gpsLng: Double,
    val gpsDistance: Double,
    val gpsAccuracy: Float?,
    val gpsValid: Boolean,
    val receiverName: String,
    val receiverRole: String,
    val receiverInstitution: String?,
    val receiverIdDoc: String,
    val signaturePath: String
)
