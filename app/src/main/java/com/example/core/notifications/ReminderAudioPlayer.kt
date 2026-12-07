package com.example.core.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Plays the user's own imported Adhan audio (no bundled recordings) and optional local TTS.
 * Any failure is reported so the caller can fall back to the system notification tone.
 */
class ReminderAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val lock = Any()
    private var player: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var pendingAnnouncement: String? = null
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun playCustomAudio(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        var localPlayer: MediaPlayer? = null
        return try {
            stop()
            val parsed = Uri.parse(uriString)
            localPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(appContext, parsed)
                setOnCompletionListener { stop() }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
            }
            synchronized(lock) {
                player = localPlayer
                _isPlaying.value = true
            }
            localPlayer.start()
            true
        } catch (error: Throwable) {
            Log.w(TAG, "Imported Adhan audio could not be played; falling back to the system tone.", error)
            runCatching { localPlayer?.release() }
            stop()
            false
        }
    }

    fun playShortTone() {
        try {
            stop()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
            val ringtone = RingtoneManager.getRingtone(appContext, uri) ?: return
            synchronized(lock) {
                activeRingtone = ringtone
            }
            ringtone.play()
        } catch (error: Throwable) {
            Log.w(TAG, "Default notification tone unavailable.", error)
        }
    }

    fun speak(announcement: String) {
        if (announcement.isBlank()) return
        try {
            synchronized(lock) {
                val existing = textToSpeech
                if (existing == null) {
                    ttsReady = false
                    pendingAnnouncement = announcement
                    var createdRef: TextToSpeech? = null
                    val created = TextToSpeech(appContext) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            synchronized(lock) {
                                val active = createdRef
                                if (active != null && textToSpeech === active) {
                                    ttsReady = true
                                    val textToSpeak = pendingAnnouncement ?: announcement
                                    pendingAnnouncement = null
                                    runCatching {
                                        active.language = Locale.getDefault()
                                        active.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
                                    }
                                }
                            }
                        } else {
                            shutdown()
                        }
                    }
                    createdRef = created
                    created.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) = shutdown()
                        override fun onError(utteranceId: String?, errorCode: Int) = shutdown()
                        @Deprecated("Deprecated by Android")
                        override fun onError(utteranceId: String?) = shutdown()
                    })
                    textToSpeech = created
                } else if (ttsReady) {
                    existing.speak(announcement, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
                } else {
                    pendingAnnouncement = announcement
                }
            }
        } catch (error: Throwable) {
            Log.w(TAG, "Text-to-speech unavailable; skipping spoken announcement.", error)
            shutdown()
        }
    }

    fun stop() {
        synchronized(lock) {
            try {
                activeRingtone?.stop()
            } catch (error: Throwable) {
                Log.w(TAG, "Ringtone stop failed.", error)
            } finally {
                activeRingtone = null
            }
            try {
                player?.let { mp ->
                    if (runCatching { mp.isPlaying }.getOrDefault(false)) {
                        runCatching { mp.stop() }
                    }
                    mp.release()
                }
            } catch (error: Throwable) {
                Log.w(TAG, "Media player release failed.", error)
            } finally {
                player = null
                _isPlaying.value = false
            }
        }
    }

    private fun shutdown() {
        synchronized(lock) {
            ttsReady = false
            pendingAnnouncement = null
            try {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            } catch (error: Throwable) {
                Log.w(TAG, "TTS shutdown failed.", error)
            } finally {
                textToSpeech = null
            }
        }
    }

    companion object {
        private const val TAG = "ReminderAudioPlayer"
        private const val UTTERANCE_ID = "namaz-prayer-announcement"
    }
}
