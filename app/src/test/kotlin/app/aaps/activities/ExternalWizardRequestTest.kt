package app.aaps.activities

import android.content.Intent
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ExternalWizardRequestTest {

    @Test
    fun `carbs inside the range are accepted`() {
        assertThat(ExternalWizardRequest.of(1, null)).isEqualTo(ExternalWizardRequest(1, null))
        assertThat(ExternalWizardRequest.of(42, "Pizza")).isEqualTo(ExternalWizardRequest(42, "Pizza"))
        assertThat(ExternalWizardRequest.of(80, null)).isEqualTo(ExternalWizardRequest(80, null))
    }

    @Test
    fun `carbs outside the range are refused`() {
        assertThat(ExternalWizardRequest.of(0, "Pizza")).isNull()
        assertThat(ExternalWizardRequest.of(-5, null)).isNull()
        assertThat(ExternalWizardRequest.of(81, null)).isNull()
        assertThat(ExternalWizardRequest.of(Int.MAX_VALUE, null)).isNull()
    }

    @Test
    fun `notes are trimmed and empty notes become null`() {
        assertThat(ExternalWizardRequest.of(20, "  Apple ")?.notes).isEqualTo("Apple")
        assertThat(ExternalWizardRequest.of(20, "   ")?.notes).isNull()
        assertThat(ExternalWizardRequest.of(20, "")?.notes).isNull()
    }

    private fun forwardedIntent(carbs: Int?, notes: String? = null, flags: Int = 0): Intent = mock<Intent>().also {
        whenever(it.flags).thenReturn(flags)
        whenever(it.hasExtra(WizardLaunchActivity.EXTRA_FORWARDED_CARBS)).thenReturn(carbs != null)
        whenever(it.getIntExtra(WizardLaunchActivity.EXTRA_FORWARDED_CARBS, 0)).thenReturn(carbs ?: 0)
        whenever(it.getStringExtra(WizardLaunchActivity.EXTRA_FORWARDED_NOTES)).thenReturn(notes)
    }

    @Test
    fun `a forwarded request is read back`() {
        assertThat(WizardLaunchActivity.forwardedRequest(forwardedIntent(carbs = 42, notes = "Pizza")))
            .isEqualTo(ExternalWizardRequest(42, "Pizza"))
    }

    @Test
    fun `an intent without a forwarded request gives none`() {
        assertThat(WizardLaunchActivity.forwardedRequest(forwardedIntent(carbs = null))).isNull()
    }

    @Test
    fun `an intent opened again from the recent apps list gives none`() {
        val intent = forwardedIntent(carbs = 42, flags = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertThat(WizardLaunchActivity.forwardedRequest(intent)).isNull()
    }

    /** The main activity is exported, so another app can send it the extras directly, past the filter. */
    @Test
    fun `carbs sent straight to the main activity are checked again`() {
        assertThat(WizardLaunchActivity.forwardedRequest(forwardedIntent(carbs = 500))).isNull()
    }
}
