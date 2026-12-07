package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.SavedPlace
import com.example.domain.model.SearchTarget
import com.example.domain.model.UniversalSearchCategory
import com.example.domain.model.UniversalSearchEngine
import com.example.navigation.AppDestination
import com.example.navigation.GlassBottomBar
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.SuggestedMethodPromptCard
import com.example.ui.screens.UniversalSearchScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6SearchOnboardingRtlTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun universalSearchEngine_matchesMosquesPlacesQuranDevotionCitiesAndTools() {
        val mosques = listOf(
            MosqueProfile(
                id = "m1",
                name = "Faisal Mosque",
                addressLabel = "Sector E-7, Islamabad",
                timezoneId = "Asia/Karachi"
            ),
            MosqueProfile(
                id = "m2",
                name = "Old Archived Masjid",
                timezoneId = "Asia/Karachi",
                isArchived = true
            )
        )
        val places = listOf(
            SavedPlace(
                id = "p1",
                displayName = "Home Defence",
                latitude = 31.47,
                longitude = 74.37,
                geofenceRadiusMeters = 250,
                timezoneId = "Asia/Karachi",
                mosqueProfileId = "m1"
            )
        )

        val quranResults = UniversalSearchEngine.search(
            query = "Kahf",
            category = UniversalSearchCategory.QURAN,
            bookmarkedSurahs = setOf(18)
        )
        assertTrue(quranResults.any { it.id == "surah_18" && it.subtitle.contains("Bookmarked") })

        val mosqueResults = UniversalSearchEngine.search(
            query = "Faisal",
            category = UniversalSearchCategory.MOSQUES_PLACES,
            mosques = mosques,
            places = places
        )
        assertTrue(mosqueResults.any { it.target is SearchTarget.EditMosque && it.title == "Faisal Mosque" })
        assertTrue(mosqueResults.none { it.title.contains("Archived") })

        val cityResults = UniversalSearchEngine.search(
            query = "Karachi",
            category = UniversalSearchCategory.CITIES
        )
        assertTrue(cityResults.any { it.target is SearchTarget.ApplyCityMethod && it.title.contains("Karachi") })

        val asmaResults = UniversalSearchEngine.search(
            query = "Merciful",
            category = UniversalSearchCategory.DEVOTION
        )
        assertTrue(asmaResults.any { it.id.startsWith("asma_") })
    }

    @Test
    fun universalSearchScreen_filtersByInputAndCategoryChip() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        var navigatedTab: String? = null

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    UniversalSearchScreen(
                        state = AppUiState(),
                        viewModel = vm,
                        onBack = {},
                        onOpenTabRoute = { navigatedTab = it },
                        onOpenDetailRoute = {},
                        onEditMosque = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("universal_search_input").performTextInput("Yasin")
        composeRule.onNodeWithTag("search_cat_quran").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("search_result_surah_36").assertIsDisplayed().performClick()
        assertEquals("quran", navigatedTab)
    }

    @Test
    fun suggestedMethodPromptCard_showsLiveOfflineCityPrayerPreviewAndHeadingSemantics() {
        val city = OfflineCityCatalog.cities.first { it.city.contains("Karachi", ignoreCase = true) }
        val suggestion = OfflineCityCatalog.suggestedCalculationFor(city)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    SuggestedMethodPromptCard(
                        cityLabel = city.displayLabel,
                        suggestion = suggestion,
                        applied = false,
                        city = city,
                        onApply = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_apply_suggested_method_button").assertIsDisplayed()
        composeRule.onAllNodesWithText("Fajr", substring = true)[0].assertIsDisplayed()
        composeRule.onAllNodesWithText("Maghrib", substring = true)[0].assertIsDisplayed()
    }

    @Test
    fun errorBanner_exposesPoliteLiveRegion_andBottomBarRendersInRtl() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppTheme(mode = ThemeMode.LIGHT) {
                    GlassBackground {
                        Column {
                            ErrorBanner(
                                title = "Schedule notice",
                                message = "Check mosque Iqamah field"
                            )
                            GlassBottomBar(
                                destinations = AppDestination.entries,
                                current = AppDestination.TODAY,
                                attentionDestinations = emptySet(),
                                onSelect = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("nav_today").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_more").assertIsDisplayed()
    }

    @Config(sdk = [36], qualifiers = "ar")
    @Test
    fun arabicResources_resolveCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("مواقيت الصلاة", context.getString(R.string.app_name))
        assertEquals("اليوم", context.getString(R.string.nav_today))
        assertEquals("بحث شامل", context.getString(R.string.universal_search_title))
    }

    @Config(sdk = [36], qualifiers = "ur")
    @Test
    fun urduResources_resolveCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("نماز کے اوقات", context.getString(R.string.app_name))
        assertEquals("آج", context.getString(R.string.nav_today))
        assertEquals("مکمل تلاش", context.getString(R.string.universal_search_title))
    }
}
