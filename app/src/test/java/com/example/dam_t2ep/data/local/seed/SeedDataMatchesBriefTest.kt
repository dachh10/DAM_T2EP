package com.example.dam_t2ep.data.local.seed

import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Las cuatro tablas del enunciado, transcritas tal cual aparecen. Si alguien
 * cambia un lote, una fecha o un flag en el seed, este test lo descubre sin
 * abrir la app ni mirar la base del dispositivo.
 */
class SeedDataMatchesBriefTest {

    private data class Row(
        val id: String,
        val tracking: String,
        val product: String,
        val lot: String,
        val min: Double,
        val max: Double,
        val expiry: String,
        val video: Boolean,
        val photo: Boolean,
        val category: PackageCategory
    )

    private val vacunas = listOf(
        Row("VAC-001", "TRK-VAC-0001", "Vacuna Antigripal", "VG26A01", 2.0, 8.0, "3/15/2027", false, true, PackageCategory.VACUNA),
        Row("VAC-002", "TRK-VAC-0002", "Vacuna Hepatitis B", "VH26B02", 2.0, 8.0, "5/20/2027", false, true, PackageCategory.VACUNA),
        Row("VAC-003", "TRK-VAC-0003", "Vacuna Hepatitis A", "VA26C03", 2.0, 8.0, "1/10/2027", false, true, PackageCategory.VACUNA),
        Row("VAC-004", "TRK-VAC-0004", "Vacuna VPH", "VP26D04", 2.0, 8.0, "8/30/2027", true, false, PackageCategory.VACUNA),
        Row("VAC-005", "TRK-VAC-0005", "Vacuna Neumocócica", "VN26E05", 2.0, 8.0, "2/18/2027", false, true, PackageCategory.VACUNA),
        Row("VAC-006", "TRK-VAC-0006", "Vacuna Triple Viral", "VT26F06", 2.0, 8.0, "9/20/2026", true, false, PackageCategory.VACUNA),
        Row("VAC-007", "TRK-VAC-0007", "Vacuna Polio IPV", "VI26G07", 2.0, 8.0, "1/25/2028", false, true, PackageCategory.VACUNA),
        Row("VAC-008", "TRK-VAC-0008", "Vacuna Rotavirus", "VR26H08", 2.0, 8.0, "12/5/2026", true, true, PackageCategory.VACUNA),
        Row("VAC-009", "TRK-VAC-0009", "Vacuna Varicela", "VV26I09", 2.0, 8.0, "11/12/2027", true, true, PackageCategory.VACUNA),
        Row("VAC-010", "TRK-VAC-0010", "Vacuna Fiebre Amarilla", "VF26J10", 2.0, 8.0, "6/28/2027", true, true, PackageCategory.VACUNA)
    )

    private val arm = listOf(
        Row("ARM-001", "TRK-ARM-0001", "Insulina humana", "IH26A01", 2.0, 8.0, "4/15/2027", true, true, PackageCategory.ARM),
        Row("ARM-002", "TRK-ARM-0002", "Insulina glargina", "IG26B02", 2.0, 8.0, "7/20/2027", true, true, PackageCategory.ARM),
        Row("ARM-003", "TRK-ARM-0003", "Heparina", "HH26C03", 15.0, 25.0, "2/10/2027", false, true, PackageCategory.ARM),
        Row("ARM-004", "TRK-ARM-0004", "Enoxaparina", "EN26D04", 15.0, 25.0, "9/1/2027", false, false, PackageCategory.ARM),
        Row("ARM-005", "TRK-ARM-0005", "Cloruro de potasio concentrado", "KP26E05", 15.0, 25.0, "1/15/2028", true, true, PackageCategory.ARM),
        Row("ARM-006", "TRK-ARM-0006", "Sulfato de magnesio", "SM26F06", 15.0, 25.0, "11/30/2027", false, false, PackageCategory.ARM),
        Row("ARM-007", "TRK-ARM-0007", "Adrenalina", "AD26G07", 15.0, 25.0, "3/12/2027", true, false, PackageCategory.ARM),
        Row("ARM-008", "TRK-ARM-0008", "Noradrenalina", "NO26H08", 2.0, 8.0, "5/18/2027", true, false, PackageCategory.ARM),
        Row("ARM-009", "TRK-ARM-0009", "Medicamento citotóxico A", "CT26I09", 2.0, 8.0, "10/25/2026", true, false, PackageCategory.ARM),
        Row("ARM-010", "TRK-ARM-0010", "Medicamento citotóxico B", "CT26J10", 15.0, 25.0, "8/14/2027", true, true, PackageCategory.ARM)
    )

    private val biologicos = listOf(
        Row("BIO-001", "TRK-BIO-0001", "Anticuerpo monoclonal A", "BM26A01", 2.0, 8.0, "2/28/2027", true, false, PackageCategory.BIOLOGICO),
        Row("BIO-002", "TRK-BIO-0002", "Anticuerpo monoclonal B", "BM26B02", 2.0, 8.0, "4/30/2027", true, false, PackageCategory.BIOLOGICO),
        Row("BIO-003", "TRK-BIO-0003", "Factor de coagulación A", "FC26C03", 2.0, 8.0, "6/15/2027", true, false, PackageCategory.BIOLOGICO),
        Row("BIO-004", "TRK-BIO-0004", "Factor de coagulación B", "FC26D04", 2.0, 8.0, "10/20/2027", true, true, PackageCategory.BIOLOGICO),
        Row("BIO-005", "TRK-BIO-0005", "Proteína terapéutica A", "PT26E05", 2.0, 8.0, "1/31/2027", false, false, PackageCategory.BIOLOGICO),
        Row("BIO-006", "TRK-BIO-0006", "Proteína terapéutica B", "PT26F06", 2.0, 8.0, "8/10/2027", false, true, PackageCategory.BIOLOGICO),
        Row("BIO-007", "TRK-BIO-0007", "Inmunoglobulina A", "IG26G07", 2.0, 8.0, "2/12/2028", true, false, PackageCategory.BIOLOGICO),
        Row("BIO-008", "TRK-BIO-0008", "Inmunoglobulina B", "IG26H08", 2.0, 8.0, "12/1/2027", true, true, PackageCategory.BIOLOGICO),
        Row("BIO-009", "TRK-BIO-0009", "Terapia enzimática A", "TE26I09", 2.0, 8.0, "9/22/2027", true, true, PackageCategory.BIOLOGICO),
        Row("BIO-010", "TRK-BIO-0010", "Terapia enzimática B", "TE26J10", 2.0, 8.0, "9/18/2026", true, true, PackageCategory.BIOLOGICO)
    )

    private val farmacos = listOf(
        Row("FAR-001", "TRK-FAR-0001", "Paracetamol", "PF26A01", 15.0, 25.0, "1/10/2028", false, true, PackageCategory.FARMACO),
        Row("FAR-002", "TRK-FAR-0002", "Amoxicilina", "AM26B02", 15.0, 25.0, "11/15/2027", false, true, PackageCategory.FARMACO),
        Row("FAR-003", "TRK-FAR-0003", "Metformina", "MF26C03", 15.0, 25.0, "3/20/2028", false, true, PackageCategory.FARMACO),
        Row("FAR-004", "TRK-FAR-0004", "Losartán", "LS26D04", 15.0, 25.0, "10/12/2027", false, false, PackageCategory.FARMACO),
        Row("FAR-005", "TRK-FAR-0005", "Omeprazol", "OM26E05", 15.0, 25.0, "9/8/2027", false, true, PackageCategory.FARMACO),
        Row("FAR-006", "TRK-FAR-0006", "Cefalexina", "CF26F06", 15.0, 25.0, "12/17/2027", false, false, PackageCategory.FARMACO),
        Row("FAR-007", "TRK-FAR-0007", "Ibuprofeno", "IB26G07", 15.0, 25.0, "2/28/2028", false, true, PackageCategory.FARMACO),
        Row("FAR-008", "TRK-FAR-0008", "Atorvastatina", "AT26H08", 15.0, 25.0, "4/5/2028", false, true, PackageCategory.FARMACO),
        Row("FAR-009", "TRK-FAR-0009", "Levotiroxina", "LV26I09", 15.0, 25.0, "7/22/2027", false, true, PackageCategory.FARMACO),
        Row("FAR-010", "TRK-FAR-0010", "Furosemida", "FU26J10", 15.0, 25.0, "5/18/2028", false, true, PackageCategory.FARMACO)
    )

    private val expected = vacunas + arm + biologicos + farmacos

    private val dateFormat = DateTimeFormatter.ofPattern("M/d/yyyy")

    private fun MedicalPackage.expiryAsPrinted(): String =
        Instant.ofEpochMilli(expirationDate)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormat)

    @Test
    fun `los cuarenta paquetes sembrados son exactamente los de las tablas`() {
        assertEquals(40, expected.size)
        assertEquals(40, SeedData.packages.size)
        assertEquals(expected.map { it.id }, SeedData.packages.map { it.id })

        val byId = SeedData.packages.associateBy { it.id }
        expected.forEach { row ->
            val actual = byId[row.id]
            assertTrue("Falta el paquete ${row.id}", actual != null)
            actual!!
            assertEquals("${row.id} tracking", row.tracking, actual.tracking)
            assertEquals("${row.id} producto", row.product, actual.productName)
            assertEquals("${row.id} lote", row.lot, actual.lot)
            assertEquals("${row.id} temp min", row.min, actual.tempMin, 0.0)
            assertEquals("${row.id} temp max", row.max, actual.tempMax, 0.0)
            assertEquals("${row.id} caducidad", row.expiry, actual.expiryAsPrinted())
            assertEquals("${row.id} video", row.video, actual.requiresVideo)
            assertEquals("${row.id} foto", row.photo, actual.requiresPhoto)
            assertEquals("${row.id} categoría", row.category, actual.category)
        }
    }
}
