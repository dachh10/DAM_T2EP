package com.example.dam_t2ep.util

import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator

/**
 * Everything one full acta needs, gathered before the PDF writer runs.
 *
 * The report screen already had the delivery, package, destination and operator;
 * the evidence and incident rows are added here so a period report can print the
 * same document the "Generar Acta PDF" button prints, instead of a listing that
 * leaves out GPS, photographs and the signature.
 */
data class DeliveryActa(
    val delivery: Delivery,
    val pkg: MedicalPackage,
    val destination: Destination?,
    val operator: Operator?,
    val evidences: List<Evidence>,
    val incidents: List<Incident>
)
