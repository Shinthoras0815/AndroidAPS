package app.aaps.appshell.navigation

import android.content.Context
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import app.aaps.core.interfaces.plugin.ActivePlugin
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The navigation graph is assembled once and every drawer entry, search result and deep link resolves
 * against it, so a route registered under the wrong template is a dead menu entry rather than a
 * compile error.
 *
 * Building the graph runs the `composable(...)` registrations without rendering any screen, which is
 * what makes this cheap: the destinations need no view model state, only that the view models exist.
 * Rendering each of the ~39 screens would mean stubbing every one of their state flows, for far less
 * than it costs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppNavGraphTest {

    private val activePlugin: ActivePlugin = mock<ActivePlugin>().apply {
        whenever(getPluginsList()).thenReturn(ArrayList())
    }

    private fun buildGraph(withOverview: Boolean): Set<String> =
        createAppGraph(newNavController(), withOverview).mapNotNull { it.route }.toSet()

    /** A controller on the real graph, so a route is matched and its arguments parsed as in the app. */
    private fun navControllerOnAppGraph(): NavHostController =
        newNavController().apply { graph = createAppGraph(this, withOverview = true) }

    private fun newNavController(): NavHostController =
        NavHostController(ApplicationProvider.getApplicationContext<Context>()).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            navigatorProvider.addNavigator(DialogNavigator())
        }

    private fun createAppGraph(navController: NavHostController, withOverview: Boolean): NavGraph =
        navController.createGraph(startDestination = AppRoute.Treatments.route) {
            appNavGraph(
                navController = navController,
                insulinManagementViewModel = mock(),
                profileManagementViewModel = mock(),
                profileEditorViewModel = mock(),
                profileHelperViewModel = mock(),
                tempTargetManagementViewModel = mock(),
                quickWizardManagementViewModel = mock(),
                runningModeManagementViewModel = mock(),
                importViewModel = mock(),
                configurationViewModel = mock(),
                treatmentsViewModel = mock(),
                statsViewModel = mock(),
                siteRotationManagementViewModel = mock(),
                graphViewModel = mock(),
                chipsViewModel = mock(),
                swDefinition = mock(),
                rxBus = mock(),
                activePlugin = activePlugin,
                pluginPermissions = mock(),
                automationRuntime = mock(),
                preferences = mock(),
                rh = mock(),
                builtInSearchables = mock(),
                configBuilder = mock(),
                prefFileList = mock(),
                persistenceLayer = mock(),
                visibilityContext = mock(),
                onNavigationRequest = { _, _ -> },
                onShowDeliveryError = { _, _ -> },
                withProtection = { _, action -> action() },
                requestEditModeAuthorization = { onGranted -> onGranted() },
                onRefreshPermissions = {},
                onExecuteQuickWizard = {},
                onRequestDirectoryAccess = {},
                onRequestPermission = {},
                overview = if (withOverview) ({ }) else null
            )
        }

    /** Notes can be any text, also from another app. The wizard must get them back exactly. */
    @Test
    fun wizardNotesReachTheScreenUnchanged() {
        val navController = navControllerOnAppGraph()
        val notes = "Pizza & Pasta, 50% #2? Käse+Öl"

        navController.navigate(AppRoute.WizardDialog.createRoute(carbs = 42, notes = notes))

        val entry = navController.currentBackStackEntry
        assertThat(entry?.destination?.route).isEqualTo(AppRoute.WizardDialog.route)
        assertThat(entry?.arguments?.getString("carbs")).isEqualTo("42")
        assertThat(entry?.arguments?.getString("notes")).isEqualTo(notes)
    }

    @Test
    fun wizardNotesCannotChangeTheCarbs() {
        val navController = navControllerOnAppGraph()

        navController.navigate(AppRoute.WizardDialog.createRoute(carbs = 20, notes = "x&carbs=200"))

        val arguments = navController.currentBackStackEntry?.arguments
        assertThat(arguments?.getString("carbs")).isEqualTo("20")
        assertThat(arguments?.getString("notes")).isEqualTo("x&carbs=200")
    }

    /** The same navigate call `ComposeMainActivity` makes for a Bolus Wizard request from another app. */
    @Test
    fun aSecondWizardFromAnotherAppReplacesTheFirst() {
        val navController = navControllerOnAppGraph()
        fun openFromAnotherApp(carbs: Int) =
            navController.navigate(AppRoute.WizardDialog.createRoute(carbs = carbs)) {
                popUpTo(AppRoute.WizardDialog.route) { inclusive = true }
            }

        // No wizard is open yet: popUpTo finds none, and the wizard must open all the same.
        openFromAnotherApp(30)
        openFromAnotherApp(45)

        val wizards = navController.currentBackStack.value.filter { it.destination.route == AppRoute.WizardDialog.route }
        assertThat(wizards).hasSize(1)
        assertThat(wizards.single().arguments?.getString("carbs")).isEqualTo("45")
    }

    @Test
    fun everyDrawerDestinationIsRegistered() {
        val routes = buildGraph(withOverview = true)

        assertThat(routes).containsAtLeast(
            AppRoute.Treatments.route,
            AppRoute.Stats.route,
            AppRoute.ProfileHelper.route,
            AppRoute.HistoryBrowser.route,
            AppRoute.Preferences.route,
            AppRoute.RunningMode.route,
            AppRoute.Configuration.route,
            AppRoute.SetupWizard.route
        )
    }

    @Test
    fun everyTreatmentDialogIsRegistered() {
        val routes = buildGraph(withOverview = true)

        assertThat(routes).containsAtLeast(
            AppRoute.CarbsDialog.route,
            AppRoute.InsulinDialog.route,
            AppRoute.TreatmentDialog.route,
            AppRoute.TempBasalDialog.route,
            AppRoute.ExtendedBolusDialog.route,
            AppRoute.CalibrationDialog.route
        )
    }

    @Test
    fun everyManagementScreenIsRegistered() {
        val routes = buildGraph(withOverview = true)

        assertThat(routes).containsAtLeast(
            AppRoute.InsulinManagement.route,
            AppRoute.Profile.route,
            AppRoute.TempTargetManagement.route,
            AppRoute.QuickWizardManagement.route,
            AppRoute.FoodManagement.route,
            AppRoute.SceneList.route,
            AppRoute.AutomationList.route,
            AppRoute.SiteRotationManagement.route
        )
    }

    /**
     * A caller with no overview to hand in should get an unresolved route rather than a blank home
     * screen, which is the documented contract of the nullable slot.
     */
    @Test
    fun theHomeRouteExistsOnlyWhenAnOverviewIsSupplied() {
        assertThat(buildGraph(withOverview = true)).contains(AppRoute.Main.route)

        assertThat(buildGraph(withOverview = false)).doesNotContain(AppRoute.Main.route)
    }

    /** The graph is assembled at all, with a plugin list that contributes no preference screens. */
    @Test
    fun theGraphBuildsWithNoPluginsInstalled() {
        val routes = buildGraph(withOverview = true)

        assertThat(routes).isNotEmpty()
        assertThat(routes).contains(AppRoute.Treatments.route)
    }
}
