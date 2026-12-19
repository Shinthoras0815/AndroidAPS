package app.aaps.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import app.aaps.ComposeMainActivity

/**
 * Lets another app open the Bolus Wizard with the carbs filled in, for example CarbCam
 * (`de.be10.carbcam`). CarbCam sends the action `info.nightscout.androidaps.action.OPEN_BOLUS_WIZARD`
 * (see the manifest) with [EXTRA_CARBS] (Int, grams) and, if it wants, [EXTRA_NOTES]. Keep the class
 * name, the action and the extras as they are, because CarbCam uses them.
 *
 * This activity only checks the request and hands it to [ComposeMainActivity]. It never gives insulin.
 * The main screen asks for the bolus protection, if one is set, and the user confirms the bolus in the
 * wizard.
 *
 * [ALLOWED_CALLERS] is a filter, not a security check. Android cannot tell this activity for sure which
 * app started it, because the calling app can set the referrer itself. The protection check and the
 * confirmation in the wizard are what keep the bolus safe.
 */
class WizardLaunchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val caller = callingPackage ?: referrer?.host
        // A recreated or re-launched activity would bring old values back, so only a new start counts.
        val isNewStart = savedInstanceState == null && !intent.isFromHistory()
        val request = ExternalWizardRequest.of(intent.getIntExtra(EXTRA_CARBS, 0), intent.getStringExtra(EXTRA_NOTES))
        if (isNewStart && caller in ALLOWED_CALLERS && request != null) {
            startActivity(
                Intent(this, ComposeMainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(EXTRA_FORWARDED_CARBS, request.carbs)
                    .putExtra(EXTRA_FORWARDED_NOTES, request.notes)
            )
        }
        finish()
    }

    companion object {

        private const val EXTRA_CARBS = "carbs"
        private const val EXTRA_NOTES = "notes"

        internal const val EXTRA_FORWARDED_CARBS = "app.aaps.external_wizard_carbs"
        internal const val EXTRA_FORWARDED_NOTES = "app.aaps.external_wizard_notes"

        private val ALLOWED_CALLERS = setOf("de.be10.carbcam", "de.be10.carbcam.debug")

        /**
         * The request this activity handed to [ComposeMainActivity], or null when [intent] has none.
         *
         * [ComposeMainActivity] is exported, so any app can send it these extras directly. That is why
         * the carbs are checked again here.
         */
        fun forwardedRequest(intent: Intent): ExternalWizardRequest? {
            if (intent.isFromHistory() || !intent.hasExtra(EXTRA_FORWARDED_CARBS)) return null
            return ExternalWizardRequest.of(intent.getIntExtra(EXTRA_FORWARDED_CARBS, 0), intent.getStringExtra(EXTRA_FORWARDED_NOTES))
        }

        /** Opened again from the recent apps list, with the old extras. */
        private fun Intent.isFromHistory(): Boolean = (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
    }
}
