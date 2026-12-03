package com.example.dam_t2ep.domain.model

data class Operator(
    val id: Long = 0,
    val username: String,
    val fullName: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long
)
