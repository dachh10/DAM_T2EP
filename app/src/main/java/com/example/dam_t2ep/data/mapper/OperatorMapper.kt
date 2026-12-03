package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.OperatorEntity
import com.example.dam_t2ep.domain.model.Operator

fun OperatorEntity.toDomain(): Operator {
    return Operator(
        id = this.id,
        username = this.username,
        fullName = this.fullName,
        passwordHash = this.passwordHash,
        salt = this.salt,
        createdAt = this.createdAt
    )
}

fun Operator.toEntity(): OperatorEntity {
    return OperatorEntity(
        id = this.id,
        username = this.username,
        fullName = this.fullName,
        passwordHash = this.passwordHash,
        salt = this.salt,
        createdAt = this.createdAt
    )
}