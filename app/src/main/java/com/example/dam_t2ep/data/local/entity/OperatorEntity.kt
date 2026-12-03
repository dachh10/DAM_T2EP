package com.example.dam_t2ep.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "operators",
    indices = [Index(value = ["username"], unique = true)]
)
data class OperatorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val fullName: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long
)