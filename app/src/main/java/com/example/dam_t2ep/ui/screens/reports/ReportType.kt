package com.example.dam_t2ep.ui.screens.reports

import androidx.annotation.DrawableRes
import com.example.dam_t2ep.R

/**
 * The consolidation criterion a report is scoped to.
 *
 * The six criteria are the six buttons of the artboard, in the artboard's order. Two of them name a
 * traceable element instead of a period, which is what [needsTraceable] separates: for those the
 * scope is "this one acta" or "every delivery of this product", and the screen asks which element
 * before it can offer anything to generate.
 *
 * @param label the caption of the button, verbatim from the artboard.
 * @param iconRes the button glyph.
 * @param needsTraceable whether the criterion requires one element to be chosen.
 */
enum class ReportType(
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val needsTraceable: Boolean
) {
    DAY("Del día", R.drawable.ic_today, false),
    INDIVIDUAL("Entrega individual", R.drawable.ic_inventory_2, true),
    PRODUCT("Por producto", R.drawable.ic_medication, true),
    WEEK("De la semana", R.drawable.ic_date_range, false),
    MONTH("Del mes", R.drawable.ic_calendar_month, false),
    YEAR("Del año", R.drawable.ic_calendar_today, false)
}
