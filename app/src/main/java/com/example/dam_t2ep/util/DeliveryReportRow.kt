package com.example.dam_t2ep.util

import com.example.dam_t2ep.domain.model.PackageCategory

/**
 * One delivery, projected the way a report needs to read it.
 *
 * This type lives in `util` on purpose. The PDF generator must not depend on `ui`, and the reports
 * screen must not build a second, slightly different copy of the same row: if the screen and the
 * printed page each assembled their own projection, the two would drift the first time either was
 * touched, and a report that disagrees with the screen it was generated from is worse than no
 * report. So the view model joins the stored delivery with the package and destination it points
 * at exactly once, and both consumers read the result.
 *
 * @param deliveryId the stored record, so a row can open its own acta.
 * @param tracking the package tracking code, the traceable identifier of the delivery.
 * @param lot the production lot of the package.
 * @param productName the product as the package carries it.
 * @param category the product category, which selects the thermal range it was stored at.
 * @param destinationName the site the package was handed over at.
 * @param receiverName the person who received it, as registered at the door.
 * @param receiverRole the role that person signed under.
 * @param registeredTemp the temperature the operator read and registered.
 * @param tempMinAllowed lower bound of the range that applied to this delivery.
 * @param tempMaxAllowed upper bound of the same range.
 * @param deliveredAt when the delivery was written, in epoch millis.
 * @param hasSignature whether the record carries a captured signature.
 */
data class DeliveryReportRow(
    val deliveryId: Long,
    val tracking: String,
    val lot: String,
    val productName: String,
    val category: PackageCategory,
    val destinationName: String,
    val receiverName: String,
    val receiverRole: String,
    val registeredTemp: Double,
    val tempMinAllowed: Double,
    val tempMaxAllowed: Double,
    val deliveredAt: Long,
    val hasSignature: Boolean
) {

    /**
     * Whether the registered reading sits inside the range the record itself carries.
     *
     * The bounds come from the stored delivery and not from the package as it looks today, because
     * the report describes what was certified at the moment of the handover.
     */
    val tempInRange: Boolean
        get() = registeredTemp >= tempMinAllowed && registeredTemp <= tempMaxAllowed
}
