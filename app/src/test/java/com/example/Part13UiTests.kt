package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AccentPreset
import com.example.core.design.AmoledAppColors
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.DarkAppColors
import com.example.core.design.LightAppColors
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.QuickActionGrid
import com.example.core.design.TextScalePreset
import com.example.core.design.ThemeMode
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.HijriSettings
import com.example.domain.model.PrayerName
import com.example.navigation.AppDestination
import com.example.navigation.DetailRoutes
import com.example.navigation.GlassBottomBar
import com.example.navigation.navigateToTab
import com.example.ui.AppUiState
import com.example.ui.components.HijriCalendarCard
import com.example.ui.screens.TodayContent
import com.example.ui.today.PrayerRow
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class Part13UiTests {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleRows() = listOf(
        PrayerRowUi(
            prayer = PrayerName.FAJR,
            name = "Fajr",
            arabicName = "الفجر",
            icon = Icons.Filled.WbTwilight,
            adhanFormatted = "05:18",
            iqamahFormatted = "05:45",
            state = PrayerRowState.PASSED,
            sourceLabel = "Defence Mosque"
        ),
        PrayerRowUi(
            prayer = PrayerName.DHUHR,
            name = "Dhuhr",
            arabicName = "الظهر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = "12:20",
            iqamahFormatted = "13:30",
            state = PrayerRowState.CURRENT,
            sourceLabel = "Defence Mosque"
        ),
        PrayerRowUi(
            prayer = PrayerName.ASR,
            name = "Asr",
            arabicName = "العصر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = null,
            iqamahFormatted = null,
            state = PrayerRowState.UPCOMING,
            sourceLabel = null
        ),
        PrayerRowUi(
            prayer = PrayerName.MAGHRIB,
            name = "Maghrib",
            arabicName = "المغرب",
            icon = Icons.Filled.NightsStay,
            adhanFormatted = "17:42",
            iqamahFormatted = "17:47",
            state = PrayerRowState.UPCOMING
        ),
        PrayerRowUi(
            prayer = PrayerName.ISHA,
            name = "Isha",
            arabicName = "العشاء",
            icon = Icons.Filled.Brightness2,
            adhanFormatted = "19:05",
            iqamahFormatted = "19:30",
            state = PrayerRowState.UPCOMING
        )
    )

    private fun assertInsideContainer(container: DpRect, child: DpRect, label: String) {
        val tolerance = 2f
        assertTrue(
            "$label left=${child.left} < container.left=${container.left}",
            child.left.value >= container.left.value - tolerance
        )
        assertTrue(
            "$label right=${child.right} > container.right=${container.right}",
            child.right.value <= container.right.value + tolerance
        )
        assertTrue(
            "$label top=${child.top} < container.top=${container.top}",
            child.top.value >= container.top.value - tolerance
        )
        assertTrue(
            "$label bottom=${child.bottom} > container.bottom=${container.bottom}",
            child.bottom.value <= container.bottom.value + tolerance
        )
    }

    private fun rectsOverlap(a: DpRect, b: DpRect): Boolean {
        val tol = 1f
        return a.left.value < b.right.value - tol &&
            a.right.value > b.left.value + tol &&
            a.top.value < b.bottom.value - tol &&
            a.bottom.value > b.top.value + tol
    }

    @Test
    fun glassBottomBar_neverOverlapsAcrossWidthsAndFontScales() {
        val widths = listOf(320.dp, 360.dp, 411.dp, 600.dp, 840.dp)
        val scales = listOf(1.0f, 1.5f, 2.0f)

        var selectedTab by mutableStateOf(AppDestination.TODAY)
        var boxWidth by mutableStateOf(360.dp)
        var scale by mutableStateOf(1.0f)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, scale)) {
                AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                    Box(
                        Modifier
                            .width(boxWidth)
                            .testTag("root_container")
                    ) {
                        GlassBottomBar(
                            destinations = AppDestination.entries,
                            current = selectedTab,
                            attentionDestinations = setOf(AppDestination.MORE),
                            onSelect = { selectedTab = it }
                        )
                    }
                }
            }
        }

        for (w in widths) {
            for (s in scales) {
                boxWidth = w
                scale = s
                composeRule.waitForIdle()

                val rootBounds = composeRule.onNodeWithTag("root_container").getBoundsInRoot()
                val tabBounds = AppDestination.entries.map { dest ->
                    dest to composeRule.onNodeWithTag("nav_${dest.route}").getBoundsInRoot()
                }
                tabBounds.forEach { (dest, bounds) ->
                    assertInsideContainer(rootBounds, bounds, "${dest.route} @ ${w} x${s}")
                }
                for (i in 0 until tabBounds.size - 1) {
                    val (d1, r1) = tabBounds[i]
                    val (d2, r2) = tabBounds[i + 1]
                    assertFalse(
                        "Tabs ${d1.route} and ${d2.route} overlap @ ${w} x${s}: $r1 vs $r2",
                        rectsOverlap(r1, r2)
                    )
                }
            }
        }
    }

    @Test
    fun quickActionGrid_and_prayerRow_neverClipOrOverlapAcrossWidthsAndFontScales() {
        val widths = listOf(320.dp, 360.dp, 411.dp, 600.dp, 840.dp)
        val scales = listOf(1.0f, 1.5f, 2.0f)

        var boxWidth by mutableStateOf(320.dp)
        var scale by mutableStateOf(1.0f)
        val rows = sampleRows()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, scale)) {
                AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                    Box(
                        Modifier
                            .width(boxWidth)
                            .testTag("responsive_root")
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Box(Modifier.testTag("quick_actions_wrap")) {
                                QuickActionGrid(
                                    actions = listOf(
                                        Triple(Icons.Filled.CheckCircle, "Mark prayed") {},
                                        Triple(Icons.Filled.Explore, "Qibla") {},
                                        Triple(Icons.AutoMirrored.Filled.MenuBook, "Add Ruku") {},
                                        Triple(Icons.Filled.SwapHoriz, "Switch mosque") {}
                                    )
                                )
                            }
                            PrayerRow(
                                row = rows[0],
                                isMarked = true,
                                hapticsEnabled = false,
                                onRowClick = {},
                                onTogglePrayed = {},
                                modifier = Modifier.testTag("row_fajr")
                            )
                            PrayerRow(
                                row = rows[2],
                                isMarked = false,
                                hapticsEnabled = false,
                                onRowClick = {},
                                onTogglePrayed = {},
                                modifier = Modifier.testTag("row_asr_unentered")
                            )
                        }
                    }
                }
            }
        }

        for (w in widths) {
            for (s in scales) {
                boxWidth = w
                scale = s
                composeRule.waitForIdle()

                val root = composeRule.onNodeWithTag("responsive_root").getBoundsInRoot()
                val actionMark = composeRule.onNodeWithText("Mark prayed").getBoundsInRoot()
                val actionQibla = composeRule.onNodeWithText("Qibla").getBoundsInRoot()
                val actionRuku = composeRule.onNodeWithText("Add Ruku").getBoundsInRoot()
                val actionSwitch = composeRule.onNodeWithText("Switch mosque").getBoundsInRoot()
                val actionRects = listOf(
                    "Mark prayed" to actionMark,
                    "Qibla" to actionQibla,
                    "Add Ruku" to actionRuku,
                    "Switch mosque" to actionSwitch
                )
                actionRects.forEach { (name, rect) ->
                    assertInsideContainer(root, rect, "$name @ $w x$s")
                }
                for (i in actionRects.indices) {
                    for (j in i + 1 until actionRects.size) {
                        assertFalse(
                            "${actionRects[i].first} overlaps ${actionRects[j].first} @ $w x$s",
                            rectsOverlap(actionRects[i].second, actionRects[j].second)
                        )
                    }
                }

                val fajrRowBounds = composeRule.onNodeWithTag("row_fajr").getBoundsInRoot()
                val asrRowBounds = composeRule.onNodeWithTag("row_asr_unentered").getBoundsInRoot()
                assertInsideContainer(root, fajrRowBounds, "row_fajr @ $w x$s")
                assertInsideContainer(root, asrRowBounds, "row_asr @ $w x$s")
                assertFalse("Prayer rows overlap @ $w x$s", rectsOverlap(fajrRowBounds, asrRowBounds))

                val toggleBounds = composeRule.onNodeWithTag("prayer_toggle_fajr").getBoundsInRoot()
                assertInsideContainer(fajrRowBounds, toggleBounds, "toggle_fajr @ $w x$s")
            }
        }
    }

    @Test
    fun todayContent_rendersCompactAndExpandedWithoutHadithOrClippedBounds() {
        val scenarios: List<Pair<Dp, WindowWidthSizeClass>> = listOf(
            320.dp to WindowWidthSizeClass.Compact,
            411.dp to WindowWidthSizeClass.Compact,
            600.dp to WindowWidthSizeClass.Medium,
            840.dp to WindowWidthSizeClass.Expanded
        )

        var boxWidth by mutableStateOf(320.dp)
        var sizeClass by mutableStateOf(WindowWidthSizeClass.Compact)
        val rows = sampleRows()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                Box(
                    Modifier
                        .width(boxWidth)
                        .height(900.dp)
                        .testTag("today_root")
                ) {
                    TodayContent(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(onboardingComplete = true, remindersEnabled = true)
                        ),
                        today = null,
                        prayerRows = rows,
                        markedPrayers = setOf(PrayerName.FAJR),
                        widthSizeClass = sizeClass
                    )
                }
            }
        }

        for ((w, sc) in scenarios) {
            boxWidth = w
            sizeClass = sc
            composeRule.waitForIdle()

            if (sc == WindowWidthSizeClass.Compact) {
                composeRule.onNodeWithTag("today_list")
                    .performScrollToNode(hasTestTag("prayer_toggle_fajr"))
            } else {
                composeRule.onNodeWithTag("prayer_toggle_fajr").performScrollTo()
            }
            composeRule.waitForIdle()

            val root = composeRule.onNodeWithTag("today_root").getBoundsInRoot()
            val fajrToggle = composeRule.onNodeWithTag("prayer_toggle_fajr").getBoundsInRoot()
            assertInsideContainer(root, fajrToggle, "TodayContent toggle_fajr @ $w ($sc)")
            composeRule.onNodeWithText("Hadith", substring = true, ignoreCase = true).assertDoesNotExist()
        }
    }

    @Test
    fun bottomBarNavigation_switchesTabsAndRetapPopsNestedRoute() {
        lateinit var nav: NavHostController

        composeRule.setContent {
            nav = rememberNavController()
            val backStack by nav.currentBackStackEntryAsState()
            val route = backStack?.destination?.route
            val currentTab = when (route) {
                AppDestination.QIBLA.route -> AppDestination.QIBLA
                AppDestination.QURAN.route -> AppDestination.QURAN
                AppDestination.PLACES.route -> AppDestination.PLACES
                AppDestination.MORE.route, DetailRoutes.APPEARANCE -> AppDestination.MORE
                else -> AppDestination.TODAY
            }

            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                Column(Modifier.fillMaxSize()) {
                    NavHost(
                        navController = nav,
                        startDestination = AppDestination.TODAY.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(AppDestination.TODAY.route) { Text("Screen Today") }
                        composable(AppDestination.QIBLA.route) { Text("Screen Qibla") }
                        composable(AppDestination.QURAN.route) { Text("Screen Quran") }
                        composable(AppDestination.PLACES.route) { Text("Screen Places") }
                        composable(AppDestination.MORE.route) {
                            Column {
                                Text("Screen More")
                                Button(
                                    onClick = { nav.navigate(DetailRoutes.APPEARANCE) },
                                    modifier = Modifier.testTag("open_appearance_btn")
                                ) {
                                    Text("Open Appearance")
                                }
                            }
                        }
                        composable(DetailRoutes.APPEARANCE) { Text("Screen Appearance Detail") }
                    }
                    GlassBottomBar(
                        destinations = AppDestination.entries,
                        current = currentTab,
                        attentionDestinations = emptySet(),
                        onSelect = { dest ->
                            val currentRoute = nav.currentBackStackEntry?.destination?.route
                            if (currentRoute?.startsWith("detail/") == true && dest == currentTab) {
                                nav.popBackStack(dest.route, inclusive = false)
                            } else {
                                navigateToTab(nav, dest)
                            }
                        }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_today").assertIsSelected()
        composeRule.onNodeWithText("Screen Today").assertExists()

        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_more").assertIsSelected()
        composeRule.onNodeWithTag("nav_today").assertIsNotSelected()
        composeRule.onNodeWithText("Screen More").assertExists()

        composeRule.onNodeWithTag("open_appearance_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Screen Appearance Detail").assertExists()

        // Re-tapping the active More tab pops the nested Appearance screen back to More root.
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Screen More").assertExists()
        composeRule.onNodeWithText("Screen Appearance Detail").assertDoesNotExist()
    }

    @Test
    fun motionReduction_setsDurationsToZero() {
        assertEquals(0, Motion(reduced = true).ms(Motion.ELEMENT))
        assertEquals(Motion.ELEMENT, Motion(reduced = false).ms(Motion.ELEMENT))

        var resolvedMotion: Motion? = null
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                resolvedMotion = LocalMotion.current
                Text("Motion check")
            }
        }
        composeRule.waitForIdle()
        assertEquals(true, resolvedMotion?.reduced)
        assertEquals(0, resolvedMotion?.ms(Motion.SCREEN))
    }

    @Test
    fun themeMode_and_settingsRepository_persistAndApplyPalette() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setThemeMode(ThemeMode.DARK.prefValue)
        repo.setAnimationSetting(AnimationSetting.REDUCED)
        repo.setDynamicColor(true)
        repo.setHapticsEnabled(false)

        val stored = repo.current()
        assertEquals("dark", stored.themeMode)
        assertEquals(AnimationSetting.REDUCED, stored.animationSetting)
        assertEquals(true, stored.dynamicColorEnabled)
        assertEquals(false, stored.hapticsEnabled)

        val encoded = repo.encode(stored)
        repo.setThemeMode(ThemeMode.LIGHT.prefValue)
        assertTrue(repo.applyEncoded(encoded))
        assertEquals("dark", repo.current().themeMode)

        var modeState by mutableStateOf(ThemeMode.LIGHT)
        var capturedBg = LightAppColors.background
        composeRule.setContent {
            AppTheme(mode = modeState, animationSetting = AnimationSetting.OFF) {
                capturedBg = LocalAppColors.current.background
                Text("Theme Palette")
            }
        }
        composeRule.waitForIdle()
        assertEquals(LightAppColors.background, capturedBg)

        modeState = ThemeMode.DARK
        composeRule.waitForIdle()
        assertEquals(DarkAppColors.background, capturedBg)
    }

    @Test
    fun prayerRow_toggleChangesStateDescriptionSemantics() {
        var marked by mutableStateOf(false)
        val fajr = sampleRows().first()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                PrayerRow(
                    row = fajr,
                    isMarked = marked,
                    hapticsEnabled = false,
                    onRowClick = {},
                    onTogglePrayed = { marked = it }
                )
            }
        }
        composeRule.waitForIdle()

        val notMarkedMatcher = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not marked")
        val prayedMatcher = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Prayed")

        composeRule.onNodeWithTag("prayer_toggle_fajr").assert(notMarkedMatcher)
        composeRule.onNodeWithTag("prayer_toggle_fajr").performClick()
        composeRule.waitForIdle()

        assertTrue(marked)
        composeRule.onNodeWithTag("prayer_toggle_fajr").assert(prayedMatcher)
    }

    @Test
    fun settingsRepository_persistsAccentHighContrastTextScaleAndTasbihRollover() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setAccentPreset(AccentPreset.EMERALD)
        repo.setHighContrastGlass(true)
        repo.setTextScalePreset(TextScalePreset.LARGE)
        repo.setThemeMode(ThemeMode.AMOLED.prefValue)
        repo.resetTasbih()
        repo.setTasbihTarget(3)

        val (_, reachedAtOne) = repo.incrementTasbih()
        assertFalse(reachedAtOne)
        repo.incrementTasbih()
        val (atThree, reachedAtThree) = repo.incrementTasbih()
        assertTrue(reachedAtThree)
        assertEquals(3, atThree.tasbihCount)
        assertEquals(0, atThree.tasbihRounds)

        val (wrapped, _) = repo.incrementTasbih()
        assertEquals(1, wrapped.tasbihCount)
        assertEquals(1, wrapped.tasbihRounds)

        val encoded = repo.encode(wrapped)
        repo.resetTasbih()
        repo.setAccentPreset(AccentPreset.GOLD)
        assertTrue(repo.applyEncoded(encoded))

        val restored = repo.current()
        assertEquals(AccentPreset.EMERALD, restored.accentPreset)
        assertTrue(restored.highContrastGlass)
        assertEquals(TextScalePreset.LARGE, restored.textScalePreset)
        assertEquals(ThemeMode.AMOLED.prefValue, restored.themeMode)
        assertEquals(1, restored.tasbihCount)
        assertEquals(1, restored.tasbihRounds)
    }

    @Test
    fun appTheme_appliesAmoledAndTextScaleLarge() {
        var resolvedBg = LightAppColors.background
        var resolvedFontScale = 1.0f

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, 1.0f)) {
                AppTheme(
                    mode = ThemeMode.AMOLED,
                    animationSetting = AnimationSetting.OFF,
                    accentPreset = AccentPreset.SAPPHIRE,
                    highContrastGlass = true,
                    textScalePreset = TextScalePreset.LARGE
                ) {
                    resolvedBg = LocalAppColors.current.background
                    resolvedFontScale = LocalDensity.current.fontScale
                    Text("AMOLED Large")
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(AmoledAppColors.background, resolvedBg)
        assertEquals(1.15f, resolvedFontScale, 0.01f)
    }

    @Test
    fun hijriCalendarCard_rendersWithoutOverlapAndJumpsMonths() {
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                Box(
                    Modifier
                        .width(320.dp)
                        .padding(8.dp)
                        .testTag("hijri_box")
                ) {
                    HijriCalendarCard(
                        settings = HijriSettings(),
                        maghribPassed = false
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val root = composeRule.onNodeWithTag("hijri_box").getBoundsInRoot()
        val prev = composeRule.onNodeWithTag("hijri_prev_month").getBoundsInRoot()
        val next = composeRule.onNodeWithTag("hijri_next_month").getBoundsInRoot()
        assertInsideContainer(root, prev, "hijri_prev_month")
        assertInsideContainer(root, next, "hijri_next_month")
        assertFalse("Hijri month arrows overlap", rectsOverlap(prev, next))

        composeRule.onNodeWithText("Jump to current month").assertDoesNotExist()
        composeRule.onNodeWithTag("hijri_next_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Jump to current month").assertExists()
    }

    @Test
    fun todayContent_amoledHighContrastLargeText_hasThemeToggleAndShareWithoutOverlap() {
        val widths = listOf(320.dp to WindowWidthSizeClass.Compact, 840.dp to WindowWidthSizeClass.Expanded)
        var boxWidth by mutableStateOf(320.dp)
        var sizeClass by mutableStateOf(WindowWidthSizeClass.Compact)
        var themeClicks = 0
        var shareClicks = 0
        val rows = sampleRows()

        composeRule.setContent {
            AppTheme(
                mode = ThemeMode.AMOLED,
                animationSetting = AnimationSetting.OFF,
                accentPreset = AccentPreset.EMERALD,
                highContrastGlass = true,
                textScalePreset = TextScalePreset.LARGE
            ) {
                Box(
                    Modifier
                        .width(boxWidth)
                        .height(920.dp)
                        .testTag("today_themed_root")
                ) {
                    TodayContent(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(
                                onboardingComplete = true,
                                themeMode = ThemeMode.AMOLED.prefValue,
                                accentPreset = AccentPreset.EMERALD,
                                highContrastGlass = true,
                                textScalePreset = TextScalePreset.LARGE
                            )
                        ),
                        today = null,
                        prayerRows = rows,
                        markedPrayers = setOf(PrayerName.FAJR, PrayerName.DHUHR),
                        widthSizeClass = sizeClass,
                        onCycleTheme = { themeClicks++ },
                        onShareTimetable = { shareClicks++ }
                    )
                }
            }
        }

        for ((w, sc) in widths) {
            boxWidth = w
            sizeClass = sc
            composeRule.waitForIdle()

            val root = composeRule.onNodeWithTag("today_themed_root").getBoundsInRoot()
            val themeBtn = composeRule.onNodeWithTag("today_theme_toggle").getBoundsInRoot()
            val shareBtn = composeRule.onNodeWithTag("today_share_button").getBoundsInRoot()
            assertInsideContainer(root, themeBtn, "today_theme_toggle @ $w")
            assertInsideContainer(root, shareBtn, "today_share_button @ $w")
            assertFalse("Theme and share buttons overlap @ $w", rectsOverlap(themeBtn, shareBtn))
            composeRule.onNodeWithText("Hadith", substring = true, ignoreCase = true).assertDoesNotExist()
        }

        composeRule.onNodeWithTag("today_theme_toggle").performClick()
        composeRule.onNodeWithTag("today_share_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, themeClicks)
        assertEquals(1, shareClicks)
    }

    @Test
    fun settingsRepository_persistsScheduledDarkWarmNightCelestial24hAndOngoingCountdown() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setThemeMode(ThemeMode.SCHEDULED.prefValue)
        repo.setScheduledDarkHours(startMinutes = 21 * 60 + 15, endMinutes = 5 * 60 + 45)
        repo.setWarmNightTint(true)
        repo.setCelestialBackdrop(false)
        repo.setUse24HourClock(true)
        repo.setOngoingCountdownEnabled(true)

        val saved = repo.current()
        val encoded = repo.encode(saved)
        repo.setThemeMode(ThemeMode.LIGHT.prefValue)
        repo.setWarmNightTint(false)
        repo.setCelestialBackdrop(true)
        repo.setUse24HourClock(false)
        repo.setOngoingCountdownEnabled(false)

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()
        assertEquals(ThemeMode.SCHEDULED.prefValue, restored.themeMode)
        assertEquals(21 * 60 + 15, restored.scheduledDarkStartMinutes)
        assertEquals(5 * 60 + 45, restored.scheduledDarkEndMinutes)
        assertTrue(restored.warmNightTintEnabled)
        assertFalse(restored.celestialBackdropEnabled)
        assertTrue(restored.use24HourClock)
        assertTrue(restored.ongoingCountdownEnabled)
    }

    @Test
    fun widgetUpdateCoordinator_syncsAmoledLightAndWarmNightPalettes() {
        val amoledPalette = WidgetUpdateCoordinator.resolveWidgetPalette(
            settings = AppSettings(themeMode = ThemeMode.AMOLED.prefValue, accentPreset = AccentPreset.SAPPHIRE),
            systemDark = false
        )
        assertEquals(R.drawable.widget_bg_amoled, amoledPalette.backgroundRes)

        val lightPalette = WidgetUpdateCoordinator.resolveWidgetPalette(
            settings = AppSettings(themeMode = ThemeMode.LIGHT.prefValue, accentPreset = AccentPreset.EMERALD),
            systemDark = true
        )
        assertEquals(R.drawable.widget_bg_light, lightPalette.backgroundRes)

        val warmNightPalette = WidgetUpdateCoordinator.resolveWidgetPalette(
            settings = AppSettings(
                themeMode = ThemeMode.DARK.prefValue,
                warmNightTintEnabled = true
            ),
            systemDark = false,
            fallbackLocalTime = java.time.LocalTime.of(22, 0)
        )
        assertEquals(R.drawable.widget_bg_warm_night, warmNightPalette.backgroundRes)
    }
}
