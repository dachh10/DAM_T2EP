package com.example.dam_t2ep.data.local.seed

import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.util.DemoCredentials
import com.example.dam_t2ep.util.PasswordHasher
import java.time.LocalDate
import java.time.ZoneId

/**
 * Datos de prueba de la ruta.
 *
 * 40 paquetes (10 por categoría) y 6 destinos, usados para poder demostrar los
 * casos de prueba obligatorios: temperatura correcta/alta/baja, producto normal,
 * próximo a caducar, caducado, GPS dentro y fuera del radio, foto obligatoria
 * faltante, video obligatorio faltante, receptor incompleto, sin firma y una
 * entrega completamente válida.
 *
 * Origen de los datos: las seis ubicaciones son reales y fueron entregadas por el
 * usuario, todas en el municipio de Toluca y Metepec. Las coordenadas de
 * [DST_TECNM_TOLUCA], [DST_ISSEMYM_TOLUCA], [DST_IMSS_HGR_251_METEPEC] y
 * [DST_ANDRES_QUINTANA_ROO] las proporcionó él; las de las otras dos provienen de
 * resolver sus enlaces de Google Maps.
 *
 * [DST_TECNM_TOLUCA] es el punto donde defenderá el proyecto, así que es el destino
 * con el que se demuestra una entrega con GPS válido de punta a punta.
 *
 * Los seis comparten radio de 100 m, que es la frontera que el usuario fijó entre
 * ubicación válida y no válida.
 */
object SeedData {

    const val DST_TECNM_TOLUCA = "DST-001"
    const val DST_IMSS_HGR_220 = "DST-002"
    const val DST_ISSEMYM_TOLUCA = "DST-003"
    const val DST_HOSPITAL_ADOLFO_LOPEZ = "DST-004"
    const val DST_IMSS_HGR_251_METEPEC = "DST-005"
    const val DST_ANDRES_QUINTANA_ROO = "DST-006"

    /**
     * Operador de prueba con el que se puede entrar apenas se instala la app.
     *
     * Se guarda con el mismo PBKDF2 que usa el registro, así que el login lo
     * autentica exactamente igual que a cualquier cuenta creada a mano. El salt
     * se genera una vez por proceso: el seeder lo inserta solo si el usuario
     * todavía no existe, de modo que un inicio posterior no reescribe el hash
     * de una cuenta que ya estaba en la base.
     */
    val demoOperator: Operator = run {
        val salt = PasswordHasher.newSalt()
        Operator(
            username = DemoCredentials.USERNAME,
            fullName = DemoCredentials.FULL_NAME,
            passwordHash = PasswordHasher.hash(DemoCredentials.PASSWORD, salt),
            salt = salt,
            createdAt = System.currentTimeMillis()
        )
    }

    /**
     * The six stops of the route, in the order every category serves them.
     *
     * [pkg] takes a position into this list instead of a destination id, so the
     * rotation that has to cover forty packages cannot silently pair a package with
     * the wrong stop.
     *
     * Forty packages over six stops does not divide evenly, so the last two stops of
     * each category's rotation take one package fewer than the first four. Each
     * category still walks the route in the same order, wrapping at the end.
     */
    private val DESTINATION_CYCLE = listOf(
        DST_TECNM_TOLUCA,
        DST_IMSS_HGR_220,
        DST_ISSEMYM_TOLUCA,
        DST_HOSPITAL_ADOLFO_LOPEZ,
        DST_IMSS_HGR_251_METEPEC,
        DST_ANDRES_QUINTANA_ROO
    )

    /** Convierte una fecha local (año/mes/día) al epoch millis que guarda Room. */
    private fun fecha(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    /** Instrucciones especiales derivadas del rango térmico real del paquete. */
    private fun instrucciones(tempMin: Double, tempMax: Double): String =
        if (tempMax <= 8.0) {
            "Mantener entre ${tempMin.toInt()} °C y ${tempMax.toInt()} °C. " +
                "No congelar. Mantener protegido de la luz."
        } else {
            "Mantener entre ${tempMin.toInt()} °C y ${tempMax.toInt()} °C. " +
                "Conservar en lugar seco y protegido de la luz."
        }

    @Suppress("LongParameterList")
    private fun pkg(
        id: String,
        tracking: String,
        productName: String,
        category: PackageCategory,
        lot: String,
        tempMin: Double,
        tempMax: Double,
        year: Int,
        month: Int,
        day: Int,
        requiresVideo: Boolean,
        requiresPhoto: Boolean,
    stop: Int,
    barcode: String? = null
) = MedicalPackage(
    id = id,
    tracking = tracking,
    barcode = barcode,
    productName = productName,
        category = category,
        // "Medicamentos de Alto Riesgo" es la categoría controlada de la ruta.
        isControlled = category == PackageCategory.ARM,
        lot = lot,
        tempMin = tempMin,
        tempMax = tempMax,
        expirationDate = fecha(year, month, day),
        requiresPhoto = requiresPhoto,
        requiresVideo = requiresVideo,
        specialInstructions = instrucciones(tempMin, tempMax),
        destinationId = DESTINATION_CYCLE[stop],
        status = PackageStatus.PENDIENTE
    )

    val destinations: List<Destination> = listOf(
        Destination(
            id = DST_TECNM_TOLUCA,
            name = "TecNM - Instituto Tecnológico de Toluca",
            address = "Av. Tecnológico 100-s/n, Agrícola, 52149 San Salvador Tizatlalli, Méx.",
            latitude = 19.25470686888447,
            longitude = -99.57897209034246,
            allowedRadius = 100
        ),
        Destination(
            id = DST_IMSS_HGR_220,
            name = "IMSS Hospital General Regional 220",
            address = "Vértice Manzana 038, Progreso, 50150 Toluca de Lerdo, Méx.",
            latitude = 19.283262,
            longitude = -99.639502,
            allowedRadius = 100
        ),
        Destination(
            id = DST_ISSEMYM_TOLUCA,
            name = "ISSEMYM Hospital Regional de Toluca",
            address = "Calle Dr. Nicolás San Juan S/N, Delegación San Lorenzo Tepaltitlán I, 50010 Santa Cruz Atzcapotzaltongo, Méx.",
            latitude = 19.320683098784183,
            longitude = -99.63445113266901,
            allowedRadius = 100
        ),
        Destination(
            id = DST_HOSPITAL_ADOLFO_LOPEZ,
            name = "Hospital Adolfo López Mateos Toluca",
            address = "Ote. 112-124, Delegación San Lorenzo Tepaltitlán I, Celanese, 50010 San Lorenzo Tepaltitlán, Méx.",
            latitude = 19.3199988,
            longitude = -99.633018,
            allowedRadius = 100
        ),
        Destination(
            id = DST_IMSS_HGR_251_METEPEC,
            name = "IMSS Hospital General Regional 251 Metepec",
            address = "Bosques de Metepec Manzana 003, 52148 Col. Llano Grande, Méx.",
            latitude = 19.24692187791913,
            longitude = -99.57682989034265,
            allowedRadius = 100
        ),
        Destination(
            id = DST_ANDRES_QUINTANA_ROO,
            name = "Andrés Quintana Roo 34",
            address = "Andrés Quintana Roo 34, Delegación San Mateo Otzacatipan, 50016 Crespa Floresta, Méx.",
            latitude = 19.306984663417744,
            longitude = -99.59759060037042,
            allowedRadius = 100
        )
    )

    val packages: List<MedicalPackage> = listOf(

        // ---- Vacunas (cadena de frío 2 °C - 8 °C) --------------------------
        pkg("VAC-001", "TRK-VAC-0001", "Vacuna Antigripal", PackageCategory.VACUNA, "VG26A01", 2.0, 8.0, 2027, 3, 15, requiresVideo = false, requiresPhoto = true, stop = 0, barcode = "4749284563257"),
        pkg("VAC-002", "TRK-VAC-0002", "Vacuna Hepatitis B", PackageCategory.VACUNA, "VH26B02", 2.0, 8.0, 2027, 5, 20, requiresVideo = false, requiresPhoto = true, stop = 1),
        pkg("VAC-003", "TRK-VAC-0003", "Vacuna Hepatitis A", PackageCategory.VACUNA, "VA26C03", 2.0, 8.0, 2027, 1, 10, requiresVideo = false, requiresPhoto = true, stop = 2),
        pkg("VAC-004", "TRK-VAC-0004", "Vacuna VPH", PackageCategory.VACUNA, "VP26D04", 2.0, 8.0, 2027, 8, 30, requiresVideo = true, requiresPhoto = false, stop = 3),
        pkg("VAC-005", "TRK-VAC-0005", "Vacuna Neumocócica", PackageCategory.VACUNA, "VN26E05", 2.0, 8.0, 2027, 2, 18, requiresVideo = false, requiresPhoto = true, stop = 4),
        pkg("VAC-006", "TRK-VAC-0006", "Vacuna Triple Viral", PackageCategory.VACUNA, "VT26F06", 2.0, 8.0, 2026, 9, 20, requiresVideo = true, requiresPhoto = false, stop = 5),
        pkg("VAC-007", "TRK-VAC-0007", "Vacuna Polio IPV", PackageCategory.VACUNA, "VI26G07", 2.0, 8.0, 2028, 1, 25, requiresVideo = false, requiresPhoto = true, stop = 0),
        pkg("VAC-008", "TRK-VAC-0008", "Vacuna Rotavirus", PackageCategory.VACUNA, "VR26H08", 2.0, 8.0, 2026, 12, 5, requiresVideo = true, requiresPhoto = true, stop = 1),
        pkg("VAC-009", "TRK-VAC-0009", "Vacuna Varicela", PackageCategory.VACUNA, "VV26I09", 2.0, 8.0, 2027, 11, 12, requiresVideo = true, requiresPhoto = true, stop = 2),
        pkg("VAC-010", "TRK-VAC-0010", "Vacuna Fiebre Amarilla", PackageCategory.VACUNA, "VF26J10", 2.0, 8.0, 2027, 6, 28, requiresVideo = true, requiresPhoto = true, stop = 3),

        // ---- ARM: Medicamentos de Alto Riesgo (controlados) ----------------
        pkg("ARM-001", "TRK-ARM-0001", "Insulina humana", PackageCategory.ARM, "IH26A01", 2.0, 8.0, 2027, 4, 15, requiresVideo = true, requiresPhoto = true, stop = 0, barcode = "2001234567893"),
        pkg("ARM-002", "TRK-ARM-0002", "Insulina glargina", PackageCategory.ARM, "IG26B02", 2.0, 8.0, 2027, 7, 20, requiresVideo = true, requiresPhoto = true, stop = 1),
        pkg("ARM-003", "TRK-ARM-0003", "Heparina", PackageCategory.ARM, "HH26C03", 15.0, 25.0, 2027, 2, 10, requiresVideo = false, requiresPhoto = true, stop = 2),
        // Deliberate exception to the rotation: ARM-004 is the only ARM owing neither a photo nor a video, so it is pinned to the defence point to demonstrate a whole delivery on site.
        pkg("ARM-004", "TRK-ARM-0004", "Enoxaparina", PackageCategory.ARM, "EN26D04", 15.0, 25.0, 2027, 9, 1, requiresVideo = false, requiresPhoto = false, stop = 0),
        pkg("ARM-005", "TRK-ARM-0005", "Cloruro de potasio concentrado", PackageCategory.ARM, "KP26E05", 15.0, 25.0, 2028, 1, 15, requiresVideo = true, requiresPhoto = true, stop = 4),
        pkg("ARM-006", "TRK-ARM-0006", "Sulfato de magnesio", PackageCategory.ARM, "SM26F06", 15.0, 25.0, 2027, 11, 30, requiresVideo = false, requiresPhoto = false, stop = 5, barcode = "1946753214860"),
        pkg("ARM-007", "TRK-ARM-0007", "Adrenalina", PackageCategory.ARM, "AD26G07", 15.0, 25.0, 2027, 3, 12, requiresVideo = true, requiresPhoto = false, stop = 0),
        pkg("ARM-008", "TRK-ARM-0008", "Noradrenalina", PackageCategory.ARM, "NO26H08", 2.0, 8.0, 2027, 5, 18, requiresVideo = true, requiresPhoto = false, stop = 1),
        pkg("ARM-009", "TRK-ARM-0009", "Medicamento citotóxico A", PackageCategory.ARM, "CT26I09", 2.0, 8.0, 2026, 10, 25, requiresVideo = true, requiresPhoto = false, stop = 2),
        pkg("ARM-010", "TRK-ARM-0010", "Medicamento citotóxico B", PackageCategory.ARM, "CT26J10", 15.0, 25.0, 2027, 8, 14, requiresVideo = true, requiresPhoto = true, stop = 3),

        // ---- Biológicos (cadena de frío 2 °C - 8 °C) -----------------------
        pkg("BIO-001", "TRK-BIO-0001", "Anticuerpo monoclonal A", PackageCategory.BIOLOGICO, "BM26A01", 2.0, 8.0, 2027, 2, 28, requiresVideo = true, requiresPhoto = false, stop = 0, barcode = "2001234567909"),
        pkg("BIO-002", "TRK-BIO-0002", "Anticuerpo monoclonal B", PackageCategory.BIOLOGICO, "BM26B02", 2.0, 8.0, 2027, 4, 30, requiresVideo = true, requiresPhoto = false, stop = 1),
        pkg("BIO-003", "TRK-BIO-0003", "Factor de coagulación A", PackageCategory.BIOLOGICO, "FC26C03", 2.0, 8.0, 2027, 6, 15, requiresVideo = true, requiresPhoto = false, stop = 2),
        pkg("BIO-004", "TRK-BIO-0004", "Factor de coagulación B", PackageCategory.BIOLOGICO, "FC26D04", 2.0, 8.0, 2027, 10, 20, requiresVideo = true, requiresPhoto = true, stop = 3),
        pkg("BIO-005", "TRK-BIO-0005", "Proteína terapéutica A", PackageCategory.BIOLOGICO, "PT26E05", 2.0, 8.0, 2027, 1, 31, requiresVideo = false, requiresPhoto = false, stop = 4),
        pkg("BIO-006", "TRK-BIO-0006", "Proteína terapéutica B", PackageCategory.BIOLOGICO, "PT26F06", 2.0, 8.0, 2027, 8, 10, requiresVideo = false, requiresPhoto = true, stop = 5),
        pkg("BIO-007", "TRK-BIO-0007", "Inmunoglobulina A", PackageCategory.BIOLOGICO, "IG26G07", 2.0, 8.0, 2028, 2, 12, requiresVideo = true, requiresPhoto = false, stop = 0),
        // Deliberate exception to the rotation: pinned to the last destination.
        pkg("BIO-008", "TRK-BIO-0008", "Inmunoglobulina B", PackageCategory.BIOLOGICO, "IG26H08", 2.0, 8.0, 2027, 12, 1, requiresVideo = true, requiresPhoto = true, stop = 5),
        // Deliberate exception to the rotation: pinned to the defence point.
        pkg("BIO-009", "TRK-BIO-0009", "Terapia enzimática A", PackageCategory.BIOLOGICO, "TE26I09", 2.0, 8.0, 2027, 9, 22, requiresVideo = true, requiresPhoto = true, stop = 0),
        // Deliberate exception to the rotation: this exhausted sample is pinned to the last destination for the rejection demo.
        pkg("BIO-010", "TRK-BIO-0010", "Terapia enzimática B", PackageCategory.BIOLOGICO, "TE26J10", 2.0, 8.0, 2026, 9, 18, requiresVideo = true, requiresPhoto = true, stop = 5),

        // ---- Fármacos (ambiente controlado 15 °C - 25 °C) ------------------
        pkg("FAR-001", "TRK-FAR-0001", "Paracetamol", PackageCategory.FARMACO, "PF26A01", 15.0, 25.0, 2028, 1, 10, requiresVideo = false, requiresPhoto = true, stop = 0),
        pkg("FAR-002", "TRK-FAR-0002", "Amoxicilina", PackageCategory.FARMACO, "AM26B02", 15.0, 25.0, 2027, 11, 15, requiresVideo = false, requiresPhoto = true, stop = 1),
        pkg("FAR-003", "TRK-FAR-0003", "Metformina", PackageCategory.FARMACO, "MF26C03", 15.0, 25.0, 2028, 3, 20, requiresVideo = false, requiresPhoto = true, stop = 2),
        pkg("FAR-004", "TRK-FAR-0004", "Losartán", PackageCategory.FARMACO, "LS26D04", 15.0, 25.0, 2027, 10, 12, requiresVideo = false, requiresPhoto = false, stop = 3),
        pkg("FAR-005", "TRK-FAR-0005", "Omeprazol", PackageCategory.FARMACO, "OM26E05", 15.0, 25.0, 2027, 9, 8, requiresVideo = false, requiresPhoto = true, stop = 4),
        pkg("FAR-006", "TRK-FAR-0006", "Cefalexina", PackageCategory.FARMACO, "CF26F06", 15.0, 25.0, 2027, 12, 17, requiresVideo = false, requiresPhoto = false, stop = 5),
        pkg("FAR-007", "TRK-FAR-0007", "Ibuprofeno", PackageCategory.FARMACO, "IB26G07", 15.0, 25.0, 2028, 2, 28, requiresVideo = false, requiresPhoto = true, stop = 0),
        pkg("FAR-008", "TRK-FAR-0008", "Atorvastatina", PackageCategory.FARMACO, "AT26H08", 15.0, 25.0, 2028, 4, 5, requiresVideo = false, requiresPhoto = true, stop = 1),
        pkg("FAR-009", "TRK-FAR-0009", "Levotiroxina", PackageCategory.FARMACO, "LV26I09", 15.0, 25.0, 2027, 7, 22, requiresVideo = false, requiresPhoto = true, stop = 2),
        pkg("FAR-010", "TRK-FAR-0010", "Furosemida", PackageCategory.FARMACO, "FU26J10", 15.0, 25.0, 2028, 5, 18, requiresVideo = false, requiresPhoto = true, stop = 3)
    )
}
