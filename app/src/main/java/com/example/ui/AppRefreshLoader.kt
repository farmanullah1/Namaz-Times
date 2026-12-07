package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.example.core.notifications.NotificationChannels
import com.example.core.notifications.PrayerChannel
import com.example.core.time.formatClock
import com.example.domain.model.HijriSettings
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.receivers.BootReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

internal class AppRefreshLoader(
    private val ctx: AppCoordinatorContext,
    private val prayerQuran: AppPrayerQuranCoordinator,
    private val clockTick: MutableStateFlow<ClockTick>
) {
    @Volatile
    var lastReloadedDate: LocalDate? = null
        private set

    suspend fun refreshFromStorage(): Unit = withContext(Dispatchers.Default) {
        coroutineScope {
        val context = ctx.application
        val settingsDeferred = async(Dispatchers.IO) { ctx.graph.settingsRepository.current() }
        val snapshotDeferred = async(Dispatchers.IO) { ctx.graph.mosqueRepository.snapshot() }
        val settings = settingsDeferred.await()
        val snapshot = snapshotDeferred.await()
        val now = Instant.now()
        val today = ctx.graph.prayerScheduleService.buildToday(settings, snapshot, now)
        lastReloadedDate = today.today

        val historyDeferred = async(Dispatchers.IO) { ctx.graph.prayerHistoryRepository.historyForDate(today.today) }
        val recentDeferred = async(Dispatchers.IO) { ctx.graph.prayerHistoryRepository.historyBetween(today.today.minusDays(29), today.today) }
        val qadaDeferred = async(Dispatchers.IO) { ctx.graph.prayerHistoryRepository.qadaRecords() }
        val firstSessionDeferred = async(Dispatchers.IO) { ctx.graph.quranRepository.firstSessionDate() }
        val goalsDeferred = async(Dispatchers.IO) { ctx.graph.quranRepository.goalHistory() }

        val firstSessionDate = firstSessionDeferred.await()
        val quranSettings = settings.quran.copy(startedOn = settings.quran.startedOn ?: firstSessionDate ?: today.today)
        if (goalsDeferred.await().isEmpty() && quranSettings.startedOn != null) {
            withContext(Dispatchers.IO) {
                ctx.graph.quranRepository.setDailyGoal(quranSettings.dailyGoal, quranSettings.startedOn)
            }
        }
        if (quranSettings != settings.quran) {
            withContext(Dispatchers.IO) {
                ctx.graph.settingsRepository.setQuranSettings(quranSettings)
            }
        }

        val nowMs = now.toEpochMilli()
        val quranKey = prayerQuran.quranDateKey(quranSettings, today, now)
        val quranSnapshotDeferred = async(Dispatchers.IO) { ctx.graph.quranRepository.snapshot(quranKey, quranSettings) }
        val sessionsDeferred = async(Dispatchers.IO) { ctx.graph.quranRepository.sessionsForDate(quranKey) }
        val markedRukusDeferred = async(Dispatchers.IO) { ctx.graph.quranRepository.markedRukuKeys() }
        val zakatDeferred = async(Dispatchers.IO) { ctx.graph.zakatRepository.getAll() }
        val pendingTombstonesDeferred = async(Dispatchers.IO) { ctx.graph.database.tombstoneDao().countPending() }
        val scheduledAlarmsDeferred = async(Dispatchers.IO) { ctx.graph.database.prayerDao().getScheduledAlarms() }
        val upcomingOccurrencesDeferred = async(Dispatchers.IO) { ctx.graph.database.prayerDao().occurrencesFrom(nowMs) }

        val history = historyDeferred.await()
        val recent = recentDeferred.await()
        val qada = qadaDeferred.await()
        val quranSnapshot = quranSnapshotDeferred.await()
        val sessions = sessionsDeferred.await()
        val markedRukus = markedRukusDeferred.await()
        val zakat = zakatDeferred.await()
        val pendingDeletes = pendingTombstonesDeferred.await() +
            settings.deletedDuaTombstones.size +
            settings.deletedBookmarkTombstones.size
        val scheduledAlarms = scheduledAlarmsDeferred.await()
        val upcomingOccurrences = upcomingOccurrencesDeferred.await()

        val futureAlarms = scheduledAlarms.filter { it.scheduledAtMillis > nowMs }
        val occurrenceById = upcomingOccurrences.associateBy { it.id }
        val nextArmedAlarm = futureAlarms.minByOrNull { it.scheduledAtMillis }
        val nextArmedOccurrence = nextArmedAlarm?.let { occurrenceById[it.eventId] }
        val nextArmedLabel = nextArmedOccurrence?.let { occ ->
            val prayerTitle = PrayerName.fromKey(occ.prayer)?.title ?: occ.prayer
            val eventType = PrayerEventType.entries.firstOrNull { it.name == occ.eventType }
            val eventLabel = when (eventType) {
                PrayerEventType.PRE_ADHAN -> "Pre-Adhan (-${occ.offsetMinutes}m)"
                PrayerEventType.PRE_IQAMAH -> "Pre-Iqamah (-${occ.offsetMinutes}m)"
                PrayerEventType.ADHAN -> "Adhan"
                PrayerEventType.IQAMAH -> "Iqamah"
                PrayerEventType.KHUTBAH -> "Khutbah"
                PrayerEventType.JUMUAH -> "Jumu'ah"
                PrayerEventType.TAHAJJUD -> "Tahajjud"
                PrayerEventType.ADHKAR_MORNING -> "Morning Adhkar"
                PrayerEventType.ADHKAR_EVENING -> "Evening Adhkar"
                PrayerEventType.SUHOOR -> "Suhoor"
                PrayerEventType.IFTAR -> "Iftar"
                PrayerEventType.DEVOTIONAL_ROUTINE -> "Routine (${occ.offsetMinutes}m)"
                null -> occ.eventType
            }
            val timeStr = formatClock(Instant.ofEpochMilli(occ.instantMillis), today.zone, settings.use24HourClock)
            "$prayerTitle $eventLabel · $timeStr"
        } ?: nextArmedAlarm?.let { alarm ->
            "Scheduled alert · ${formatClock(Instant.ofEpochMilli(alarm.scheduledAtMillis), today.zone, settings.use24HourClock)}"
        }

        val maghrib = today.resolved[PrayerName.MAGHRIB]?.adhan
        val hijri = ctx.hijriProvider.hijriFor(
            date = today.today,
            settings = HijriSettings(settings.hijriAdjustmentDays, settings.hijriSunsetBoundary),
            maghribPassed = maghrib != null && now.isAfter(maghrib)
        )
        val batteryIgnored = try {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } catch (_: Exception) {
            true
        }
        val bootReceiverOk = isBootReceiverRegistered(context)
        val countdownMs = today.next?.instant?.toEpochMilli()?.minus(nowMs)?.coerceAtLeast(0) ?: 0
        clockTick.value = ClockTick(nowMillis = nowMs, countdownMillis = countdownMs)

        ctx.uiState.update {
            it.copy(
                loading = false,
                settings = settings.copy(quran = quranSettings),
                snapshot = snapshot,
                today = today,
                history = history,
                recentHistory = recent,
                qada = qada,
                quran = quranSnapshot,
                quranSessionsToday = sessions,
                markedRukuKeys = markedRukus,
                zakatSnapshots = zakat,
                hijri = hijri,
                nowMillis = nowMs,
                countdownMillis = countdownMs,
                pendingCloudDeletesCount = pendingDeletes,
                exactAlarmAvailable = ctx.graph.alarmScheduler.canUseExactAlarms(),
                notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                adhanChannelEnabled = NotificationChannels.isChannelEnabled(context, PrayerChannel.ADHAN),
                locationPermissionGranted = ctx.graph.locationRepository.hasForegroundLocationPermission(),
                backgroundLocationGranted = ctx.graph.locationRepository.hasBackgroundLocationPermission(),
                locationServicesEnabled = ctx.graph.locationRepository.isLocationEnabled(),
                batteryOptimizationIgnored = batteryIgnored,
                bootReceiverEnabled = bootReceiverOk,
                dndPolicyAccessGranted = ctx.graph.silenceManager.hasPolicyAccess(),
                armedAlarmCount = futureAlarms.size,
                schedulingHorizonStartMillis = futureAlarms.minOfOrNull { a -> a.scheduledAtMillis },
                schedulingHorizonEndMillis = futureAlarms.maxOfOrNull { a -> a.scheduledAtMillis },
                nextArmedOccurrenceLabel = nextArmedLabel
            )
        }
        }
    }

    private fun isBootReceiverRegistered(context: Context): Boolean {
        return runCatching {
            val pm = context.packageManager
            val component = ComponentName(context, BootReceiver::class.java)
            val componentState = pm.getComponentEnabledSetting(component)
            if (componentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                componentState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
            ) {
                return@runCatching false
            }
            val intent = Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(context.packageName)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryBroadcastReceivers(intent, 0)
            }
            resolved.any { info -> info.activityInfo?.name == BootReceiver::class.java.name }
        }.getOrDefault(false)
    }
}
