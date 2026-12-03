package com.example.dam_t2ep.ui.viewmodel

/**
 * The eight steps of the delivery wizard, in the order the operator walks them.
 *
 * The wizard is a single navigation destination whose current step lives in
 * [DeliveryViewModel]. Keeping the step in state instead of in the graph means
 * the package is loaded once for the whole flow, and the Android back button
 * walks the steps backwards (through a `BackHandler`) instead of dropping the
 * operator out of a delivery they are halfway through.
 *
 * The enum carries only the step's position and nothing else: the operator-facing
 * titles and descriptions are UI copy and live in the `ui.screens.delivery`
 * package, next to the layouts that render them.
 */
enum class DeliveryWizardStep(val index: Int) {
    PACKAGE_DATA(1),
    TEMPERATURE(2),
    LABEL_VALIDATION(3),
    LOCATION(4),
    EVIDENCE(5),
    RECEIVER(6),
    SIGNATURE(7),
    SUMMARY(8);

    val isFirst: Boolean get() = ordinal == 0

    val isLast: Boolean get() = ordinal == entries.size - 1

    companion object {
        val COUNT: Int = entries.size

        fun first(): DeliveryWizardStep = entries.first()

        fun last(): DeliveryWizardStep = entries.last()

        /**
         * Resolves a stored `1..8` index.
         *
         * An index outside the range cannot happen through the UI, and returning
         * the first step is preferable to throwing inside a render pass.
         */
        fun fromIndex(index: Int): DeliveryWizardStep =
            entries.firstOrNull { it.index == index } ?: first()

        /** The step after [step], or `null` when [step] is the last one. */
        fun after(step: DeliveryWizardStep): DeliveryWizardStep? =
            entries.getOrNull(step.ordinal + 1)

        /** The step before [step], or `null` when [step] is the first one. */
        fun before(step: DeliveryWizardStep): DeliveryWizardStep? =
            entries.getOrNull(step.ordinal - 1)

        /**
         * Progress share of [step], formatted the way the artboards print it:
         * one decimal, with a trailing `.0` collapsed (`12.5%`, `25%`, `100%`).
         */
        fun progressLabel(step: DeliveryWizardStep): String {
            val percent = step.index * 100.0 / COUNT
            val rounded = Math.round(percent * 10.0) / 10.0
            val text = if (rounded == Math.floor(rounded)) {
                rounded.toInt().toString()
            } else {
                rounded.toString()
            }
            return "$text%"
        }
    }
}

/**
 * The five mandatory label confirmations of step 3.
 *
 * These are wizard UI state only. The exam's business rules do not require the
 * five confirmations to be persisted individually, so the domain keeps its single
 * [com.example.dam_t2ep.domain.model.Delivery.labelChecksOk] flag and the wizard
 * collapses "all five done" into it on submit. That keeps the Room schema — and
 * therefore the user's database — untouched.
 *
 * The enum intentionally carries no copy: the label, the completed description
 * (which embeds the real lot, tracking and expiry date) and the pending
 * description are built by the step that renders them.
 */
enum class LabelCheck {
    LOT,
    TRACKING,
    EXPIRATION_DATE,
    LEGIBLE_LABEL,
    INTACT_PACKAGING
}

/**
 * How far the location acquisition of step 4 has got.
 *
 * [IDLE] means the step has not asked for a fix yet, [SEARCHING] that the platform
 * is being asked right now, [FIXED] that a reading arrived, and [UNAVAILABLE] that
 * the attempt ended without one — missing permission, system location switched off,
 * or no reading inside the provider's own timeout.
 *
 * Note what is absent: there is no failure state that carries a position. A step 4
 * that cannot read the device shows that it cannot; it never falls back to a
 * simulated or remembered coordinate, because the whole point of the step is to
 * prove the operator was actually there.
 */
enum class LocationFixState {
    IDLE,
    SEARCHING,
    FIXED,
    UNAVAILABLE
}

/**
 * The three photo slots of step 5, in the order the protocol asks for them.
 *
 * [PACKAGE] and [LABEL] are the two named photographs the exam requires before a
 * transfer can be completed; [EXTRA] is the optional backup shot. The photograph of
 * each slot is held in `DeliveryUiState.photoPaths`, so an absent key already means
 * "nothing captured yet" and no second flag has to be kept in sync with it.
 *
 * Whether a package asks for photographs at all is deliberately NOT decided here: it
 * comes from the package's own `requiresPhoto`, because the same protocol also lets a
 * container through with no photographic record at all.
 */
enum class EvidenceSlot(val mandatory: Boolean) {
    PACKAGE(true),
    LABEL(true),
    EXTRA(false)
}

/**
 * The rules the step 8 summary reports on, each naming the step that owns it.
 *
 * The order is the order the operator walked the protocol in, so the summary reads as the
 * flow they just completed rather than as an arbitrary list of validations.
 *
 * [target] is where "Resolver" sends the operator when the rule is not satisfied. Every
 * rule lives in exactly one step, so a failed line always has somewhere to go - which is
 * the whole point of showing the summary before the delivery is written: a blocked
 * operator is told what is missing AND where to fix it, instead of only being refused.
 */
enum class SummaryCheckId(val target: DeliveryWizardStep) {
    TEMPERATURE(DeliveryWizardStep.TEMPERATURE),
    EXPIRATION(DeliveryWizardStep.PACKAGE_DATA),
    LABEL(DeliveryWizardStep.LABEL_VALIDATION),
    LOCATION(DeliveryWizardStep.LOCATION),
    EVIDENCE(DeliveryWizardStep.EVIDENCE),
    RECEIVER(DeliveryWizardStep.RECEIVER),
    SIGNATURE(DeliveryWizardStep.SIGNATURE)
}

/**
 * One line of the step 8 summary.
 *
 * [ok] carries the verdict the owning step already computed, instead of the summary asking
 * the package again. The summary is a projection of the gates, never a second
 * implementation of them, so a line can never read "completo" while the step that owns it
 * refuses to advance - the two cannot drift apart because there is only one verdict.
 *
 * The type deliberately carries no copy, exactly like [LabelCheck]: the title and both
 * values embed the real reading, lot and expiry date of the package on screen, so they are
 * built by the step that renders them.
 */
data class SummaryCheck(val id: SummaryCheckId, val ok: Boolean)
