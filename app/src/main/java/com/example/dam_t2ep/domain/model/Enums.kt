package com.example.dam_t2ep.domain.model

enum class PackageCategory {
    VACUNA,
    ARM,
    BIOLOGICO,
    FARMACO
}

enum class PackageStatus {
    PENDIENTE,
    ENTREGADO
}

enum class ExpirationStatus {
    NORMAL,
    PROXIMO_A_CADUCAR,
    CADUCADO
}

enum class EvidenceType {
    PHOTO_PACKAGE,
    PHOTO_LABEL,
    PHOTO_EXTRA,
    VIDEO
}

enum class IncidentReason {
    CADUCADO,
    TEMP_FUERA_RANGO,
    GPS_FUERA,
    DAÑADO,
    OTRO
}