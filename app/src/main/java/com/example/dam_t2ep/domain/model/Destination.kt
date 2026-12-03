package com.example.dam_t2ep.domain.model

data class Destination(
    val id: String,
    val name: String,
    val address: String?,
    val latitude: Double,
    val longitude: Double,
    val allowedRadius: Int
)
