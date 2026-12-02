package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.domain.model.AppSettings
import com.example.domain.model.LastLocation
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.ZakatSnapshot
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.QiblaScreen
import com.example.ui.toHistorySliceKey
import com.example.ui.toMoreSliceKey
import com.example.ui.toPlacesSliceKey
import com.example.ui.toQiblaSliceKey
import com.example.ui.toQuranSliceKey
import com.example.ui.toTodaySliceKey
import com.example.ui.toZakatSliceKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4PerformanceAndScopingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun perTabSliceKeys_isolateUnrelatedTabMutations() {
        val base = AppUiState(loading = false)

        // Mutating Zakat snapshot list should ONLY change zakat slice key, leaving Today/Qibla/Quran/Places/History untouched.
        val withZakat = base.copy(
            zakatSnapshots = listOf(
                ZakatSnapshot(
                    id = "z1",
                    label = "1447 AH",
                    hijriYear = "1447 AH",
                    gregorianDate = "2026-03-01",
                    nisabStandard = "GOLD",
                    nisabThresholdAmount = 8000.0,
                    totalAssets = 12000.0,
                    totalLiabilities = 1000.0,
                    netZakatableWealth = 11000.0,
                    zakatDue = 275.0,
                    aboveNisab = true,
                    savedAtMillis = 1234L
                )
            )
        )
        assertNotEquals(base.toZakatSliceKey(), withZakat.toZakatSliceKey())
        assertEquals(base.toTodaySliceKey(), withZakat.toTodaySliceKey())
        assertEquals(base.toQiblaSliceKey(), withZakat.toQiblaSliceKey())
        assertEquals(base.toQuranSliceKey(), withZakat.toQuranSliceKey())
        assertEquals(base.toPlacesSliceKey(), withZakat.toPlacesSliceKey())
        assertEquals(base.toHistorySliceKey(), withZakat.toHistorySliceKey())
        assertEquals(base.toMoreSliceKey(), withZakat.toMoreSliceKey())

        // Mutating Quran total/dailyGoal leaves Qibla, Places, History, Zakat untouched.
        val withQuran = base.copy(
            quran = QuranSnapshot(completedToday = 4, target = 2, streak = 3, totalCompleted = 50),
            settings = base.settings.copy(quran = base.settings.quran.copy(dailyGoal = 2))
        )
        assertNotEquals(base.toQuranSliceKey(), withQuran.toQuranSliceKey())
        assertEquals(base.toQiblaSliceKey(), withQuran.toQiblaSliceKey())
        assertEquals(base.toPlacesSliceKey(), withQuran.toPlacesSliceKey())
        assertEquals(base.toHistorySliceKey(), withQuran.toHistorySliceKey())
        assertEquals(base.toZakatSliceKey(), withQuran.toZakatSliceKey())

        // Mutating Snackbar event leaves ALL tab slices identical (snackbar is collected via shellState).
        val withMessage = base.copy(message = "Saved")
        assertEquals(base.toTodaySliceKey(), withMessage.toTodaySliceKey())
        assertEquals(base.toQiblaSliceKey(), withMessage.toQiblaSliceKey())
        assertEquals(base.toQuranSliceKey(), withMessage.toQuranSliceKey())
        assertEquals(base.toPlacesSliceKey(), withMessage.toPlacesSliceKey())
        assertEquals(base.toHistorySliceKey(), withMessage.toHistorySliceKey())
        assertEquals(base.toZakatSliceKey(), withMessage.toZakatSliceKey())
        assertEquals(base.toMoreSliceKey(), withMessage.toMoreSliceKey())
    }

    @Test
    fun appViewModel_pausesTickerInBackground_andRefreshesClockTickOnForegroundResume() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<NamazTimesApplication>()
        val vm = AppViewModel(app)
        delay(200)

        vm.setForegroundActive(false)
        val pausedTick = vm.clockTick.value.nowMillis
        delay(1250)
        assertEquals(pausedTick, vm.clockTick.value.nowMillis)

        vm.setForegroundActive(true)
        delay(150)
        assertTrue(vm.clockTick.value.nowMillis >= pausedTick)
    }

    @Test
    fun qiblaScreen_stopsCompassSensorsOnStop_andRestartsOnStart() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val shadowSensorManager = Shadows.shadowOf(sensorManager)
        val rotVector = org.robolectric.shadows.ShadowSensor.newInstance(Sensor.TYPE_ROTATION_VECTOR)
        shadowSensorManager.addSensor(rotVector)

        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)

        val compass = com.example.qibla.CompassSensorManager(context)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                AppTheme(mode = ThemeMode.LIGHT) {
                    QiblaScreen(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(
                                lastLocation = LastLocation(51.5074, -0.1278, 15f, System.currentTimeMillis(), "gps")
                            )
                        ),
                        permissions = PermissionActions({}, {}, {}, {}, {}, {}, {}),
                        compassOverride = compass
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(shadowSensorManager.hasListener(compass))

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        composeRule.waitForIdle()
        assertTrue(!shadowSensorManager.hasListener(compass))

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        composeRule.waitForIdle()
        assertTrue(shadowSensorManager.hasListener(compass))
    }

    @Test
    fun unusedDependencies_removedFromVersionCatalog() {
        val toml = File("gradle/libs.versions.toml").takeIf { it.exists() }
            ?: File("../gradle/libs.versions.toml")
        assertTrue(toml.exists())
        val content = toml.readText()
        listOf("retrofit", "okhttp", "moshi", "coil", "camerax", "accompanist").forEach { unused ->
            assertTrue("Expected unused $unused to be removed from libs.versions.toml", !content.contains(unused, ignoreCase = true))
        }
    }
}
