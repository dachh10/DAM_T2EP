package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.DestinationEntity
import com.example.dam_t2ep.domain.model.Destination

fun DestinationEntity.toDomain(): Destination {
    return Destination(
        id = this.id,
        name = this.name,
        address = this.address,
        latitude = this.latitude,
        longitude = this.longitude,
        allowedRadius = this.allowedRadius
    )
}

fun Destination.toEntity(): DestinationEntity {
    return DestinationEntity(
        id = this.id,
        name = this.name,
        address = this.address,
        latitude = this.latitude,
        longitude = this.longitude,
        allowedRadius = this.allowedRadius
    )
}