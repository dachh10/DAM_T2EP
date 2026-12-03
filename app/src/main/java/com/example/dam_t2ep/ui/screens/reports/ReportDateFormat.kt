package com.example.dam_t2ep.ui.screens.reports

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Date copy of the reports screen, in one place.
 *
 * The month names are spelled out instead of going through a locale formatter on purpose: the app
 * must read the same on a phone whose language is not Spanish, and a formatter bound to
 * `Locale("es")` silently falls back to English when the device has no Spanish data installed. The
 * three-letter abbreviations are capitalised because that is how the artboard prints them, and they
 * are lower case in Spanish prose - the difference is a design decision and not an oversight.
 */
internal val REPORT_MONTHS = listOf(
    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
)

private val REPORT_MONTHS_FULL = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

private val reportClockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

/** "17 Oct 2026", the shape the artboard's audit interval reads in. */
internal fun reportDayLabel(date: LocalDate): String =
    "${date.dayOfMonth} ${REPORT_MONTHS[date.monthValue - 1]} ${date.year}"

/** "Octubre de 2026", used as the label of a whole-month scope. */
internal fun reportMonthLabel(date: LocalDate): String =
    "${REPORT_MONTHS_FULL[date.monthValue - 1]} de ${date.year}"

/**
 * When a delivery happened, read the way an operator reads a shift log: "Hoy, 14:32:08" while it is
 * still today, and "16 Oct, 14:32:08" once it belongs to another day. Seconds are kept because two
 * handovers at the same site can share a minute.
 */
internal fun reportDateTimeLabel(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val moment = Instant.ofEpochMilli(millis).atZone(zone)
    val date = moment.toLocalDate()
    val clock = moment.format(reportClockFormatter)
    return if (date == LocalDate.now(zone)) {
        "Hoy, $clock"
    } else {
        "${date.dayOfMonth} ${REPORT_MONTHS[date.monthValue - 1]}, $clock"
    }
}
