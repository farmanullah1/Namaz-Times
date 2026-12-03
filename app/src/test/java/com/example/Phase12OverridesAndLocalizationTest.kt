package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.data.local.NamazDatabase
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.TombstoneIds
import com.example.data.repository.MosqueRepository
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.MosqueEditorScreen
import com.example.ui.screens.MosqueOverridesCard
import kotlinx.coroutines.runBlocking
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
class Phase12OverridesAndLocalizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mosqueOverridesCard_displaysPastAndHonestSlotsAndFiresActions() {
        val today = LocalDate.of(2026, 6, 15)
        val pastOv = ManualOverride("m-1", today.minusDays(2), PrayerName.FAJR, "04:45", null)
        val futureOv = ManualOverride("m-1", today.plusDays(1), PrayerName.MAGHRIB, "19:20", "19:25")
        var deleted: ManualOverride? = null
        var clearedPast = false

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    MosqueOverridesCard(
                        overrides = listOf(futureOv, pastOv),
                        today = today,
                        onDeleteOverride = { deleted = it },
                        onClearPastOverrides = { clearedPast = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mosque_overrides_card").assertIsDisplayed()
        composeRule.onNodeWithTag("override_row_${pastOv.date}_FAJR").assertIsDisplayed()
        composeRule.onAllNodesWithText("Not entered", substring = true)[0].assertIsDisplayed()
        composeRule.onAllNodesWithText("Past", substring = true)[0].assertIsDisplayed()

        composeRule.onNodeWithTag("override_delete_${futureOv.date}_MAGHRIB").performClick()
        composeRule.waitForIdle()
        assertEquals(futureOv, deleted)

        composeRule.onNodeWithTag("overrides_clear_past_button").performClick()
        composeRule.waitForIdle()
        assertTrue(clearedPast)
    }

    @Test
    fun mosqueRepository_clearingPastOverridesDeletesExpiredAndWritesTombstone(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MosqueRepository(db)
            val mosqueId = "m-ov-1"
            repo.upsertMosque(MosqueProfile(id = mosqueId, name = "Override Masjid", timezoneId = "UTC"))
            val today = LocalDate.of(2026, 6, 15)
            val past = ManualOverride(mosqueId, today.minusDays(3), PrayerName.FAJR, "05:00", null)
            val upcoming = ManualOverride(mosqueId, today.plusDays(2), PrayerName.DHUHR, "13:00", "13:30")

            repo.saveManualOverride(past)
            repo.saveManualOverride(upcoming)
            val revBefore = repo.snapshot().mosque(mosqueId)!!.scheduleRevision

            // Clear past override by saving null adhan/iqamah (same path used by MosqueOverridesCard & clearPastManualOverrides)
            repo.saveManualOverride(past.copy(adhan = null, iqamah = null))

            val snapAfter = repo.snapshot()
            assertEquals(1, snapAfter.overrides.size)
            val actual = snapAfter.overrides.first()
            assertTrue(actual.updatedAt > 0L)
            assertEquals(upcoming.copy(updatedAt = actual.updatedAt), actual)
            assertEquals(revBefore + 1L, snapAfter.mosque(mosqueId)!!.scheduleRevision)

            val expectedDocId = TombstoneIds.sanitizeDocId(
                TombstoneIds.overrideRawKey(mosqueId, past.date.toString(), past.prayer.name)
            )
            val tombstones = db.tombstoneDao().getAll()
            assertTrue(tombstones.any { it.entityType == SyncEntityType.OVERRIDE.name && it.docId == expectedDocId })
        } finally {
            db.close()
        }
    }

    @Test
    fun mosqueEditorScreen_rendersSavedOverridesCardWhenMosqueHasDatedOverrides() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        val today = LocalDate.of(2026, 6, 15)
        val mosque = MosqueProfile(id = "m-ed-1", name = "Masjid Al-Huda", timezoneId = "UTC")
        val ov = ManualOverride("m-ed-1", today, PrayerName.ASR, "16:30", "17:00")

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
            .performScrollToNode(hasTestTag("override_row_${today}_ASR"))
        composeRule.onNodeWithTag("override_row_${today}_ASR").assertIsDisplayed()
        composeRule.onNodeWithTag("override_delete_${today}_ASR").assertIsDisplayed()
    }

    @Test
    fun phase12Strings_haveFullEnArUrKeyParityAndResolveDistinctTranslations() {
        val baseDir = listOf(File("app/src/main/res"), File("src/main/res")).first { it.exists() }
        val keyRegex = Regex("""name="([^"]+)"""")
        fun keysIn(folder: String): Set<String> =
            keyRegex.findAll(File(baseDir, "$folder/strings.xml").readText())
                .map { it.groupValues[1] }
                .toSet()

        val enKeys = keysIn("values")
        assertTrue(enKeys.size >= 170)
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
            R.string.overrides_section_title,
            R.string.mosque_dialog_csv_title,
            R.string.backup_export_title,
            R.string.notif_sound_section_title
        ).forEach { resId ->
            assertNotEquals(baseCtx.getString(resId), arCtx.getString(resId))
            assertNotEquals(baseCtx.getString(resId), urCtx.getString(resId))
        }
    }
}
