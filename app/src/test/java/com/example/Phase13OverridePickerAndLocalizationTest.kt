package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.MosqueEditorScreen
import com.example.ui.screens.MosqueManualOverrideCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase13OverridePickerAndLocalizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mosqueManualOverrideCard_supportsTomorrowSelectionPickDateDialogAndPrefill() {
        val today = LocalDate.of(2026, 6, 15)
        val tomorrow = today.plusDays(1)
        val existingTomorrowAsr = ManualOverride("m-13", tomorrow, PrayerName.ASR, "16:40", null)
        var saved: ManualOverride? = null

        composeRule.setContent {
            var selectedDate by remember { mutableStateOf(today) }
            var selectedPrayer by remember { mutableStateOf(PrayerName.FAJR) }
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    MosqueManualOverrideCard(
                        savedId = "m-13",
                        today = today,
                        selectedDate = selectedDate,
                        selectedPrayer = selectedPrayer,
                        existingOverrides = listOf(existingTomorrowAsr),
                        onSelectDate = { selectedDate = it },
                        onSelectPrayer = { selectedPrayer = it },
                        onSaveOverride = { saved = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("override_date_tomorrow_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasTestTag("override_selected_date_label").and(hasText(tomorrow.toString(), substring = true))
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("override_prayer_chip_ASR").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("override_existing_loaded_pill").assertIsDisplayed()

        composeRule.onNodeWithTag("override_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals(existingTomorrowAsr, saved)

        composeRule.onNodeWithTag("override_pick_date_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("override_date_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("override_date_picker_cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("override_date_picker_dialog").assertDoesNotExist()
    }

    @Test
    fun mosqueEditorScreen_clickingSavedOverrideRowLoadsDateAndPrayerIntoEditor() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        val today = LocalDate.now()
        val futureDate = today.plusDays(4)
        val mosque = MosqueProfile(id = "m-p13-row", name = "Masjid Noor", timezoneId = "UTC")
        val ov = ManualOverride(mosque.id, futureDate, PrayerName.ISHA, "21:15", "21:30")

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    MosqueEditorScreen(
                        state = AppUiState(
                            loading = false,
                            snapshot = MosqueSnapshot(
                                places = emptyList(),
                                mosques = listOf(mosque),
                                schedules = emptyList(),
                                entries = emptyList(),
                                overrides = listOf(ov),
                                reminderPreferences = emptyList()
                            )
                        ),
                        viewModel = vm,
                        mosqueId = mosque.id,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mosque_editor_list")
            .performScrollToNode(hasTestTag("override_row_${futureDate}_ISHA"))
        composeRule.onNodeWithTag("override_row_${futureDate}_ISHA").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mosque_editor_list")
            .performScrollToNode(hasTestTag("override_selected_date_label"))
        composeRule.onNode(
            hasTestTag("override_selected_date_label").and(hasText(futureDate.toString(), substring = true))
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("override_existing_loaded_pill").assertIsDisplayed()
    }

    @Test
    fun phase13Strings_haveFullEnArUrKeyParityAndResolveDistinctTranslations() {
        val baseDir = listOf(File("app/src/main/res"), File("src/main/res")).first { it.exists() }
        val keyRegex = Regex("""name="([^"]+)"""")
        fun keysIn(folder: String): Set<String> =
            keyRegex.findAll(File(baseDir, "$folder/strings.xml").readText())
                .map { it.groupValues[1] }
                .toSet()

        val enKeys = keysIn("values")
        assertTrue("Expected >= 205 keys, got ${enKeys.size}", enKeys.size >= 205)
        assertEquals("Missing Arabic keys: ${enKeys - keysIn("values-ar")}", enKeys, keysIn("values-ar"))
        assertEquals("Missing Urdu keys: ${enKeys - keysIn("values-ur")}", enKeys, keysIn("values-ur"))

        val baseCtx = ApplicationProvider.getApplicationContext<Context>()
        val arCtx = baseCtx.createConfigurationContext(Configuration(baseCtx.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ar"))
        })
        val urCtx = baseCtx.createConfigurationContext(Configuration(baseCtx.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur"))
        })

        listOf(
            R.string.override_form_title,
            R.string.mosque_save_profile_btn,
            R.string.calc_save_btn,
            R.string.hijri_save_btn,
            R.string.location_save_thresholds_btn,
            R.string.privacy_app_locked_title
        ).forEach { resId ->
            assertNotEquals(baseCtx.getString(resId), arCtx.getString(resId))
            assertNotEquals(baseCtx.getString(resId), urCtx.getString(resId))
        }
    }
}
