package com.example.dam_t2ep.data.local.database

import androidx.room.TypeConverter
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.EvidenceType
import com.example.dam_t2ep.domain.model.IncidentReason
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus

class Converters {
    @TypeConverter
    fun fromPackageCategory(value: PackageCategory): String = value.name

    @TypeConverter
    fun toPackageCategory(value: String): PackageCategory = PackageCategory.valueOf(value)

    @TypeConverter
    fun fromPackageStatus(value: PackageStatus): String = value.name

    @TypeConverter
    fun toPackageStatus(value: String): PackageStatus = PackageStatus.valueOf(value)

    @TypeConverter
    fun fromExpirationStatus(value: ExpirationStatus): String = value.name

    @TypeConverter
    fun toExpirationStatus(value: String): ExpirationStatus = ExpirationStatus.valueOf(value)

    @TypeConverter
    fun fromEvidenceType(value: EvidenceType): String = value.name

    @TypeConverter
    fun toEvidenceType(value: String): EvidenceType = EvidenceType.valueOf(value)

    @TypeConverter
    fun fromIncidentReason(value: IncidentReason): String = value.name

    @TypeConverter
    fun toIncidentReason(value: String): IncidentReason = IncidentReason.valueOf(value)
}