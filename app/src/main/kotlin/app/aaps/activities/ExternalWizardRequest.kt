package app.aaps.activities

/**
 * Carbs, and optional notes, that another app asks to fill into the Bolus Wizard.
 *
 * It only fills in the wizard. The user still checks the values and confirms the bolus, the same
 * way as when they type the carbs in themselves.
 */
data class ExternalWizardRequest(val carbs: Int, val notes: String?) {

    companion object {

        const val MIN_CARBS = 1
        const val MAX_CARBS = 80

        /**
         * Returns the request, or null when [carbs] is not in [MIN_CARBS]..[MAX_CARBS].
         * Empty notes become null.
         */
        fun of(carbs: Int, notes: String?): ExternalWizardRequest? =
            if (carbs in MIN_CARBS..MAX_CARBS) ExternalWizardRequest(carbs, notes?.trim()?.ifEmpty { null })
            else null
    }
}
