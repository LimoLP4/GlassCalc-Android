package com.limonatalp4.glasscalcproject

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.ui.util.AppIconManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppCrashRegressionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() = runBlocking {
        runCatching {
            if (composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()) {
                composeTestRule.onNodeWithTag("btn_close_settings").performClick()
                composeTestRule.waitForIdle()
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        GlassCalcPreferences(app).resetAll()
        AppIconManager.applyAppIcon(app, AppIconOption.CLASSIC)
    }

    @Test
    fun testLaunchCalculatorAndOpenAllDialogsAndSearchWithoutCrash() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display").assertIsDisplayed()

        // Basic calculation
        composeTestRule.onNodeWithTag("btn_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_add").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_equals").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("display_result_text")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Text)
                ?.joinToString("") == "10"
        }
        composeTestRule.onNodeWithTag("display_result_text").assertTextEquals("10")

        // Toggle keyboard via pill button (open -> close -> open), type with blocked chars, evaluate
        composeTestRule.onNodeWithTag("btn_open_keyboard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_open_keyboard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_open_keyboard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_clear").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("display_expression_text").performTextInput("2+3@äф")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_equals").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("display_result_text")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Text)
                ?.joinToString("") == "5"
        }
        composeTestRule.onNodeWithTag("display_result_text").assertTextEquals("5")

        // Scientific panel & Constants dialog
        composeTestRule.onNodeWithTag("btn_toggle_scientific").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_constants").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_constants").assertIsDisplayed()
        composeTestRule.onNodeWithTag("constant_π").performClick()
        composeTestRule.waitForIdle()

        // History Sheet
        composeTestRule.onNodeWithTag("btn_top_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_clear_history").performClick()
        composeTestRule.waitForIdle()

        // Dismiss History Sheet via back
        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()

        // Open Hamburger Menu & Formula Search
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_nav_menu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_formula_search_input").performTextInput("pyth")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("formula_item_pythagoras").performClick()
        composeTestRule.waitForIdle()

        // Open Unit Converter, Search, Select Suggestion & Test Extreme Inputs
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_converter").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_unit_converter").fetchSemanticsNodes().isNotEmpty()
        }
        // Toggle Supported Conversion Systems info card via info button (no redundant close button inside)
        composeTestRule.onNodeWithTag("btn_converter_info").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_converter_systems_info").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("text_converter_systems_detail").assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("btn_close_converter_info").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("btn_close_converter").assertIsDisplayed()

        // Tapping info button again toggles the info card closed
        composeTestRule.onNodeWithTag("btn_converter_info").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_converter_systems_info").fetchSemanticsNodes().isEmpty()
        }

        // Open info card again, recreate activity -> remains open, then close entire popup with global X
        composeTestRule.onNodeWithTag("btn_converter_info").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_converter_systems_info").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_converter_systems_info").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_close_converter").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_unit_converter").fetchSemanticsNodes().isEmpty()
        }

        // Reopen Unit Converter and continue normal flow
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_converter").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_unit_converter").fetchSemanticsNodes().isNotEmpty()
        }
        // Pairs accordion initially collapsed, expands on tap, and preserves state on recreate
        composeTestRule.onNodeWithTag("card_converter_pairs_accordion").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("pair_m_ft").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("card_converter_pairs_accordion").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("pair_m_ft").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("pair_m_ft").performScrollTo().assertIsDisplayed()
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("pair_m_ft").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("pair_m_ft").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("converter_search_input").performTextInput("gig")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unit_suggestion_gigabyte").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_converter_value").performTextClearance()
        composeTestRule.onNodeWithTag("input_converter_value").performTextInput("1e500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_converter_value").performTextClearance()
        composeTestRule.onNodeWithTag("input_converter_value").performTextInput("NaN")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_converter_value").performTextClearance()
        composeTestRule.onNodeWithTag("input_converter_value").performTextInput("2")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_import_converter").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Open Graph Dialog, click presets, zoom & pan
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_graph").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_graph").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("tan(x)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        // Select sin(x) for clean finite points across the viewport
        composeTestRule.onNodeWithText("sin(x)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Tap 1 -> sets P1
        composeTestRule.onNodeWithTag("graph_canvas_container").performTouchInput {
            click(Offset(80f, 100f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("graph_point_1_info").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("graph_point_1_info").performScrollTo().assertIsDisplayed()

        // Tap 2 -> sets P2 and displays slope & distance analysis
        composeTestRule.onNodeWithTag("graph_canvas_container").performTouchInput {
            click(Offset(200f, 100f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("graph_point_2_info").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("graph_point_2_info").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("graph_points_analysis").performScrollTo().assertIsDisplayed()

        // Tap 3 -> moves P1 while keeping P2
        val p1BeforeText = composeTestRule.onAllNodesWithText("P1:", substring = true)
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.config
            ?.getOrNull(SemanticsProperties.Text)
            ?.joinToString("")
        composeTestRule.onNodeWithTag("graph_canvas_container").performTouchInput {
            click(Offset(40f, 100f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            val currentText = composeTestRule.onAllNodesWithText("P1:", substring = true)
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Text)
                ?.joinToString("")
            currentText != null && currentText != p1BeforeText
        }
        composeTestRule.onNodeWithTag("graph_point_1_info").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("graph_point_2_info").performScrollTo().assertIsDisplayed()

        // Clear points and verify lock blocks point placement
        composeTestRule.onNodeWithTag("btn_clear_graph_points").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assert(composeTestRule.onAllNodesWithTag("graph_trace_hud").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("btn_lock_graph").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("graph_canvas_container").performTouchInput {
            click(Offset(120f, 100f))
        }
        composeTestRule.waitForIdle()
        assert(composeTestRule.onAllNodesWithTag("graph_trace_hud").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("btn_lock_graph").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val zoomInDesc = composeTestRule.activity.getString(R.string.graph_zoom_in)
        val panLeftDesc = composeTestRule.activity.getString(R.string.graph_pan_left)
        composeTestRule.onNodeWithContentDescription(zoomInDesc).performScrollTo().performClick()
        composeTestRule.onNodeWithContentDescription(panLeftDesc).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_close_graph_dialog").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Open Settings Dialog, Search, Tap Tab directly during search, Open Info -> Click GitHub without browser
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("settings_search_input").performTextInput("haptik")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_clear_settings_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_settings_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("LimoLP4/GlassCalc-Android").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_settings_4").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_close_settings").performClick()
        composeTestRule.waitForIdle()

        // Activity recreate stability check
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display").assertIsDisplayed()
    }

    @Test
    fun testDesignTabAccordionsExpandAndSurviveRecreate() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Initially collapsed: accordion headers visible, inner radio pills and QS tile button hidden
        composeTestRule.onNodeWithTag("card_theme_accordion").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_app_icon_accordion").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_qs_tile").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("radio_theme_DARK_MODE").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("radio_app_icon_BLUE").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("btn_add_qs_tile").fetchSemanticsNodes().isEmpty())

        // Expand Theme accordion
        composeTestRule.onNodeWithTag("card_theme_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_theme_DARK_MODE").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_theme_DARK_MODE").performScrollTo().assertIsDisplayed()

        // Expand App-Icon accordion
        composeTestRule.onNodeWithTag("card_app_icon_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_app_icon_BLUE").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_app_icon_BLUE").performScrollTo().assertIsDisplayed()

        // Expand Quick Settings Tile accordion
        composeTestRule.onNodeWithTag("card_qs_tile").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("btn_add_qs_tile").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_add_qs_tile").performScrollTo().assertIsDisplayed()

        // Recreate activity (simulates rotation / configuration change) -> all stay expanded
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_theme_DARK_MODE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_app_icon_BLUE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_add_qs_tile").performScrollTo().assertIsDisplayed()

        // Switch to Units tab: angle mode accordion initially collapsed
        composeTestRule.onNodeWithTag("tab_settings_1").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_angle_mode_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_angle_mode_accordion").assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("radio_angle_deg").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("radio_angle_rad").fetchSemanticsNodes().isEmpty())
        val supportedSystemsTitle = composeTestRule.activity.getString(R.string.units_supported_systems)
        assert(composeTestRule.onAllNodesWithText(supportedSystemsTitle).fetchSemanticsNodes().isEmpty())

        // Expand Angle mode accordion & select RAD
        composeTestRule.onNodeWithTag("card_angle_mode_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_angle_deg").fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithTag("radio_angle_rad").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_angle_deg").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_angle_rad").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_angle_rad").performClick()
        composeTestRule.waitForIdle()

        // Recreate activity -> Units tab and expanded Angle mode accordion stay preserved
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_angle_rad").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_angle_deg").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_angle_rad").performScrollTo().assertIsDisplayed()

        // Switch to Language tab: accordion initially collapsed
        composeTestRule.onNodeWithTag("tab_settings_4").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_language_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_language_accordion").assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("radio_lang_GERMAN").fetchSemanticsNodes().isEmpty())

        // Expand Language accordion
        composeTestRule.onNodeWithTag("card_language_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_lang_GERMAN").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_lang_GERMAN").performScrollTo().assertIsDisplayed()

        // Recreate activity -> Language tab and expanded Language accordion stay preserved
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_lang_GERMAN").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_lang_GERMAN").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun testMaterialYouAppIconDisabledAndFallsBackBelowApi33() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Open App-Icon accordion on API 35 -> Material You is enabled & selectable
        composeTestRule.onNodeWithTag("card_app_icon_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_app_icon_MATERIAL_YOU").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_app_icon_MATERIAL_YOU")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_app_icon_MATERIAL_YOU")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Selected) == true
        }
        composeTestRule.onNodeWithTag("radio_app_icon_MATERIAL_YOU").assertIsSelected()
        assert(
            composeTestRule.onAllNodesWithTag("text_app_icon_material_you_unsupported")
                .fetchSemanticsNodes()
                .isEmpty()
        )

        // Enable Simulated API (default level 30 < 33) in Developer Options
        composeTestRule.onNodeWithTag("tab_settings_2").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_dev_system_api_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_dev_system_api_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_simulate_api").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("switch_simulate_api").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Return to Design tab -> Material You icon is disabled with error text, CLASSIC is active fallback
        composeTestRule.onNodeWithTag("tab_settings_0").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag(
                "text_app_icon_material_you_unsupported",
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_app_icon_CLASSIC")
            .performScrollTo()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("radio_app_icon_MATERIAL_YOU")
            .performScrollTo()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithTag("text_app_icon_material_you_unsupported", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(sdk = [32])
    fun testMaterialYouAppIconDisabledOnRealApi32() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("card_app_icon_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_app_icon_MATERIAL_YOU").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_app_icon_CLASSIC")
            .performScrollTo()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("radio_app_icon_MATERIAL_YOU")
            .performScrollTo()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithTag("text_app_icon_material_you_unsupported", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun testDeveloperTabAccordionsCollapseExpandAndPersistAcrossRecreation() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Developer tab
        composeTestRule.onNodeWithTag("tab_settings_2").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_dev_system_api_accordion").fetchSemanticsNodes().isNotEmpty()
        }

        // All 4 accordions start collapsed
        composeTestRule.onNodeWithTag("card_dev_system_api_accordion").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_dev_haptic_accordion").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_dev_behavior_accordion").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_dev_storage_accordion").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("switch_simulate_api").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("switch_haptic_feedback").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("switch_auto_result").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("btn_clear_cache").fetchSemanticsNodes().isEmpty())

        // Expand System & API + App Behavior + Storage & Cache
        composeTestRule.onNodeWithTag("card_dev_system_api_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_simulate_api").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_dev_behavior_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_auto_result").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_simulate_background").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("card_dev_storage_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("btn_clear_cache").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_reset_storage").performScrollTo().assertIsDisplayed()

        // Expand and re-collapse Haptics & Feedback
        composeTestRule.onNodeWithTag("card_dev_haptic_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_haptic_feedback").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("slider_haptic_intensity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_dev_haptic_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_haptic_feedback").fetchSemanticsNodes().isEmpty()
        }

        // Recreate Activity and verify expanded/collapsed states persist via rememberSaveable
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("card_dev_system_api_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("switch_simulate_api").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_auto_result").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_clear_cache").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("switch_haptic_feedback").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun testInfoTabOssLicensesCardMatchesCompactPillLayout() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("tab_settings_3").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_legal_notices_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Version and GitHub cards remain outside the Legal Notices accordion (always visible)
        composeTestRule.onNodeWithTag("card_app_version").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_github_repo").performScrollTo().assertIsDisplayed()

        // Legal Notices accordion starts collapsed
        composeTestRule.onNodeWithTag("card_legal_notices_accordion").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("card_oss_licenses").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("card_apache_license").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("card_frankfurter_api").fetchSemanticsNodes().isEmpty())

        // Expanding Legal Notices reveals clickable OSS Licenses card (without btn_oss_licenses), Apache License 2.0, and Frankfurter API
        composeTestRule.onNodeWithTag("card_legal_notices_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("card_oss_licenses").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("card_oss_licenses")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
        composeTestRule.onNodeWithTag("oss_licenses_icon_pill", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("btn_oss_licenses").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("card_apache_license").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_frankfurter_api").performScrollTo().assertIsDisplayed()

        // Recreate Activity -> Legal Notices accordion remains expanded via rememberSaveable
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("card_oss_licenses").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_oss_licenses")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasClickAction()
        assert(composeTestRule.onAllNodesWithTag("btn_oss_licenses").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("btn_close_settings").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun testRapidKeypadTapsAndOverlappingMultiPointerTapsDoNotDropInput() {
        composeTestRule.waitForIdle()

        // 1. Rapid sequential taps for '7' and '8' -> "78"
        composeTestRule.onNodeWithTag("btn_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_8").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            val node = composeTestRule.onAllNodesWithTag("display_expression_text")
                .fetchSemanticsNodes()
                .firstOrNull()
            node?.config?.getOrNull(SemanticsProperties.EditableText)?.text == "78"
        }

        // 2. Rapid sequential taps without intermediate waitForIdle(): "7+3" -> "10"
        composeTestRule.onNodeWithTag("btn_clear").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_add").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_equals").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            val res = composeTestRule.onAllNodesWithTag("display_result_text")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Text)
                ?.joinToString("")
            res == "10"
        }
    }

    @Test
    fun testCustomAccentColorHiddenForMaterialYouAndReactiveAcrossThemes() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Default on API 35 is Material You -> Custom Accent Color card must NOT be visible
        composeTestRule.onNodeWithTag("card_theme_accordion").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("card_accent_color_accordion").fetchSemanticsNodes().isEmpty())

        // Expand Theme accordion and switch to White Mode -> Custom Accent Color card appears
        composeTestRule.onNodeWithTag("card_theme_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_theme_WHITE_MODE").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_theme_WHITE_MODE").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_accent_color_accordion").fetchSemanticsNodes().isNotEmpty()
        }

        // Expand Custom Accent Color accordion and pick PURPLE
        composeTestRule.onNodeWithTag("card_accent_color_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_PURPLE").fetchSemanticsNodes().isNotEmpty()
        }
        // Tap PURPLE circle -> Hex field populates with #9333EA
        composeTestRule.onNodeWithTag("accent_color_DEFAULT").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("accent_color_PURPLE").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_PURPLE")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Selected) == true
        }
        composeTestRule.onNodeWithTag("accent_color_PURPLE").assertIsSelected()
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().assertTextContains("#9333EA")

        // Enter partial hex "#FF5" -> error text appears
        composeTestRule.onNodeWithTag("btn_clear_accent_hex").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().performTextInput("#FF5")
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("text_accent_hex_error", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assert(composeTestRule.onAllNodesWithTag("text_accent_hex_error", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())

        // Enter custom hex with invalid chars filtered ("#ff57Z22g" -> "#FF5722") -> applies immediately, clears error, deselects presets
        composeTestRule.onNodeWithTag("btn_clear_accent_hex").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().performTextInput("ff57Z22g")
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("text_accent_hex_error", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("input_accent_hex").assertTextContains("#FF5722")
        composeTestRule.onNodeWithTag("text_active_accent_color", useUnmergedTree = true).assertTextContains("#FF5722", substring = true)
        composeTestRule.onNodeWithTag("accent_color_DEFAULT").assertIsNotSelected()
        composeTestRule.onNodeWithTag("accent_color_PURPLE").assertIsNotSelected()

        // Recreate Activity -> custom hex #FF5722 stays active and persisted
        composeTestRule.runOnUiThread {
            composeTestRule.activity.recreate()
        }
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("input_accent_hex").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().assertTextContains("#FF5722")
        composeTestRule.onNodeWithTag("accent_color_DEFAULT").assertIsNotSelected()

        // Switch back to Material You -> both circles & hex input hide
        composeTestRule.onNodeWithTag("radio_theme_MATERIAL_YOU").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_accent_color_accordion").fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodesWithTag("input_accent_hex").fetchSemanticsNodes().isEmpty()
        }

        // Switch to AMOLED (DARK_MODE) -> Custom Accent Color reappears with #FF5722 preserved
        composeTestRule.onNodeWithTag("radio_theme_DARK_MODE").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("input_accent_hex").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().assertTextContains("#FF5722")

        // Typing preset hex "#9333EA" automatically re-selects PURPLE circle
        composeTestRule.onNodeWithTag("btn_clear_accent_hex").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().performTextInput("#9333EA")
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_PURPLE")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Selected) == true
        }
        composeTestRule.onNodeWithTag("accent_color_PURPLE").assertIsSelected()

        // Tap DEFAULT to restore standard blue and sync hex field to dark default (#4FC3F7)
        composeTestRule.onNodeWithTag("accent_color_DEFAULT").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_DEFAULT")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Selected) == true
        }
        composeTestRule.onNodeWithTag("accent_color_DEFAULT").assertIsSelected()
        composeTestRule.onNodeWithTag("input_accent_hex").performScrollTo().assertTextContains("#4FC3F7")
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land")
    fun testLandscapeTabletHidesScientificByDefaultAndToggles() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_toggle_scientific").assertIsDisplayed()
        // Scientific keypad must be collapsed initially in landscape/tablet layout
        assert(composeTestRule.onAllNodesWithTag("btn_sin").fetchSemanticsNodes().isEmpty())

        // Expanding scientific toggle reveals the scientific keypad
        composeTestRule.onNodeWithTag("btn_toggle_scientific").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("btn_sin").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_sin").assertIsDisplayed()

        // Collapsing hides it again
        composeTestRule.onNodeWithTag("btn_toggle_scientific").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("btn_sin").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun testRecentAccentColorsQuickSettingsTileAndCurrencyTabUi() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to White Mode so Accent Color card is visible
        composeTestRule.onNodeWithTag("card_theme_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("radio_theme_WHITE_MODE").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("radio_theme_WHITE_MODE").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_accent_color_accordion").fetchSemanticsNodes().isNotEmpty()
        }

        // Expand Accent Color and pick TEAL then CORAL -> recent swatches appear
        composeTestRule.onNodeWithTag("card_accent_color_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_TEAL").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("accent_color_TEAL").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("accent_color_CORAL").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("recent_accent_color_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("recent_accent_color_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("recent_accent_color_1").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("accent_color_TEAL")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Selected) == true
        }

        // Still in Design tab -> Quick Settings Tile accordion starts collapsed, expands on click, and shows btn_add_qs_tile
        composeTestRule.onNodeWithTag("card_qs_tile").performScrollTo().assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("btn_add_qs_tile").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("card_qs_tile").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("btn_add_qs_tile").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_add_qs_tile").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Switch to Developer tab -> expand System & API accordion -> Quick Settings Tile is absent
        composeTestRule.onNodeWithTag("tab_settings_2").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_dev_system_api_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_dev_system_api_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_simulate_api").fetchSemanticsNodes().isNotEmpty()
        }
        assert(composeTestRule.onAllNodesWithTag("card_qs_tile").fetchSemanticsNodes().isEmpty())
        assert(composeTestRule.onAllNodesWithTag("btn_add_qs_tile").fetchSemanticsNodes().isEmpty())

        // Switch to Info tab -> expand Legal Notices accordion -> Frankfurter API card is displayed and Quick Settings Tile is absent
        composeTestRule.onNodeWithTag("tab_settings_3").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_legal_notices_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_legal_notices_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_frankfurter_api").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_frankfurter_api").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("frankfurter_api_icon_pill", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("card_qs_tile").fetchSemanticsNodes().isEmpty())

        // Close Settings and open Unit Converter -> switch to Currency tab
        composeTestRule.onNodeWithTag("btn_close_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_converter").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_unit_converter").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("tab_cat_CURRENCY").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("currency_rate_status_pill").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("currency_rate_status_pill").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_refresh_currency_rates").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("text_currency_api_disclaimer", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp-land")
    fun testLandscapeKeyboardToggleKeepsFocusAndDisplayDimensionsRigid() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_open_keyboard").assertIsDisplayed()

        val boundsBefore = composeTestRule.onNodeWithTag("calculator_display")
            .fetchSemanticsNode()
            .boundsInRoot

        composeTestRule.onNodeWithTag("btn_open_keyboard").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("display_expression_text")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.Focused) == true
        }

        val boundsAfter = composeTestRule.onNodeWithTag("calculator_display")
            .fetchSemanticsNode()
            .boundsInRoot
        assert(boundsBefore == boundsAfter) {
            "Expected rigid calculator_display bounds in landscape, before=$boundsBefore after=$boundsAfter"
        }

        composeTestRule.onNodeWithTag("display_expression_text").performTextInput("42")
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            val node = composeTestRule.onAllNodesWithTag("display_expression_text")
                .fetchSemanticsNodes()
                .firstOrNull()
            node?.config?.getOrNull(SemanticsProperties.EditableText)?.text == "42" &&
                node.config.getOrNull(SemanticsProperties.Focused) == true
        }
    }

    @Test
    fun testDeveloperCurrencyUpdatesAccordionToggleSliderAndSaveableState() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_hamburger_menu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_settings").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("dialog_settings").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("tab_settings_2").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("card_dev_currency_updates_accordion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Accordion starts collapsed
        assert(composeTestRule.onAllNodesWithTag("switch_currency_sync").fetchSemanticsNodes().isEmpty())

        // Expand Currency Updates accordion
        composeTestRule.onNodeWithTag("card_dev_currency_updates_accordion").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("switch_currency_sync").fetchSemanticsNodes().isNotEmpty()
        }

        // Default: enabled (ON), interval = 24 hours, slider enabled
        composeTestRule.onNodeWithTag("switch_currency_sync").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithTag("text_currency_sync_interval", useUnmergedTree = true)
            .performScrollTo()
            .assertTextContains("24", substring = true)
        composeTestRule.onNodeWithTag("slider_currency_sync_interval").performScrollTo().assertIsEnabled()

        // Turn switch OFF -> slider is disabled (grayed out), interval value remains visible
        composeTestRule.onNodeWithTag("switch_currency_sync").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_currency_sync")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.ToggleableState) == androidx.compose.ui.state.ToggleableState.Off
        }
        composeTestRule.onNodeWithTag("slider_currency_sync_interval").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("text_currency_sync_interval", useUnmergedTree = true)
            .assertTextContains("24", substring = true)

        // Recreate Activity -> accordion stays expanded and switch stays OFF via rememberSaveable + DataStore
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("switch_currency_sync").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("switch_currency_sync").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithTag("slider_currency_sync_interval").performScrollTo().assertIsNotEnabled()

        // Turn switch back ON -> slider enabled again
        composeTestRule.onNodeWithTag("switch_currency_sync").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("switch_currency_sync")
                .fetchSemanticsNodes()
                .firstOrNull()
                ?.config
                ?.getOrNull(SemanticsProperties.ToggleableState) == androidx.compose.ui.state.ToggleableState.On
        }
        composeTestRule.onNodeWithTag("slider_currency_sync_interval").performScrollTo().assertIsEnabled()
    }
}
