package app.fasaha

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import app.fasaha.listen.ListenState
import app.fasaha.listen.Listener
import app.fasaha.listen.SleepTimer
import app.fasaha.platform.refreshWidgets
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.theme.colorsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps Listen playing in the background: a foreground media service with a MediaSession
 * (notification, lock screen, headphone buttons), audio focus and "headphones unplugged".
 */
class ListenService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var listener: Listener
    private lateinit var session: MediaSessionCompat
    private lateinit var audio: AudioManager
    private var focus: AudioFocusRequest? = null
    private var wake: PowerManager.WakeLock? = null
    private var pausedByFocus = false

    private val noisy =
        object : BroadcastReceiver() {
            override fun onReceive(
                c: Context,
                i: Intent,
            ) {
                if (i.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) listener.pause()
            }
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        listener = RepoHolder.get(this).listener
        audio = getSystemService(AUDIO_SERVICE) as AudioManager
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Listening", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )
        session =
            MediaSessionCompat(this, "Fasaha").apply {
                setCallback(
                    object : MediaSessionCompat.Callback() {
                        override fun onPlay() = listener.resume()

                        override fun onPause() = listener.pause()

                        override fun onStop() = listener.close()

                        override fun onSkipToNext() = listener.next()

                        override fun onSkipToPrevious() = listener.previous()

                        override fun onRewind() = listener.back10()

                        override fun onCustomAction(
                            action: String?,
                            extras: android.os.Bundle?,
                        ) {
                            when (action) {
                                ACTION_BACK -> listener.back10()
                                ACTION_SLEEP -> cycleSleep()
                            }
                        }
                    },
                )
                isActive = true
            }
        ContextCompat.registerReceiver(
            this,
            noisy,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        wake = (getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "fasaha:listen")
        // Show the notification at once (required within seconds of starting a foreground service).
        ServiceCompat.startForeground(
            this,
            NOTIFICATION,
            notification(listener.state.value),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
        scope.launch { listener.state.collect { update(it) } }
        scope.launch {
            listener.state
                .map { Triple(it.active to it.playing, it.chapterIdx, it.sentence) }
                .distinctUntilChanged()
                .collect { updateListenWidget(this@ListenService) }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> listener.toggle()
            ACTION_NEXT -> listener.next()
            ACTION_PREV -> listener.previous()
            ACTION_BACK -> listener.back10()
            ACTION_CLOSE -> listener.close()
            ACTION_SLEEP -> cycleSleep()
        }
        return START_NOT_STICKY
    }

    /** The moon button: off → 10 → 20 → 30 min → end of chapter → off. */
    private fun cycleSleep() =
        listener.sleep(
            when (val s = listener.state.value.sleep) {
                SleepTimer.Off -> 10
                is SleepTimer.Until -> {
                    val left = ((s.atMillis - System.currentTimeMillis()) / 60_000L).toInt()
                    when {
                        left < 10 -> 20
                        left < 20 -> 30
                        else -> -1
                    }
                }
                SleepTimer.EndOfChapter -> 0
            },
        )

    /** The theme's illustration, redrawn only when the theme changes. */
    private var art: android.graphics.Bitmap? = null
    private var artTheme: Any? = null

    private fun art(): android.graphics.Bitmap {
        val id =
            ThemeState
                .fromPrefs()
                .id
        if (art == null || artTheme != id) {
            art =
                illustration(
                    colorsFor(id),
                    256,
                    256,
                )
            artTheme = id
        }
        return art!!
    }

    private fun update(s: ListenState) {
        if (!s.active) {
            stopSelf()
            return
        }
        if (s.playing) holdFocus() else releaseFocus()
        session.setMetadata(
            MediaMetadataCompat
                .Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, s.chapterTitle.ifBlank { s.scriptTitle })
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, s.scriptTitle)
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, s.sentenceText)
                .putBitmap(MediaMetadataCompat.METADATA_KEY_ART, art())
                .build(),
        )
        session.setPlaybackState(
            PlaybackStateCompat
                .Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_REWIND or PlaybackStateCompat.ACTION_STOP,
                ).addCustomAction(ACTION_BACK, "Back 10 seconds", R.drawable.ic_back10)
                .addCustomAction(ACTION_SLEEP, "Sleep timer", R.drawable.ic_moon)
                .setState(
                    if (s.playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                    s.rate,
                ).build(),
        )
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(s))
    }

    private fun action(
        a: String,
        code: Int,
    ): PendingIntent =
        PendingIntent.getService(
            this,
            code,
            Intent(this, ListenService::class.java).setAction(a),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun notification(s: ListenState) =
        NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_fasaha)
            .setLargeIcon(art())
            .setContentTitle(s.chapterTitle.ifBlank { s.scriptTitle.ifBlank { "Fasaha" } })
            .setContentText(s.scriptTitle)
            .setSubText(
                when (val t = s.sleep) {
                    SleepTimer.Off -> null
                    SleepTimer.EndOfChapter -> "Sleep: end of chapter"
                    is SleepTimer.Until -> "Sleep in ${((t.atMillis - System.currentTimeMillis()) / 60_000L + 1)} min"
                },
            ).setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    packageManager.getLaunchIntentForPackage(packageName),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            ).setDeleteIntent(action(ACTION_CLOSE, 5))
            .setOngoing(s.playing)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Android 12 and older draw these; 13+ draws the session's actions in the same order.
            .addAction(R.drawable.ic_back10, "Back 10 seconds", action(ACTION_BACK, 0))
            .addAction(R.drawable.ic_prev, "Previous sentence", action(ACTION_PREV, 1))
            .addAction(
                if (s.playing) R.drawable.ic_pause else R.drawable.ic_play,
                if (s.playing) "Pause" else "Play",
                action(ACTION_TOGGLE, 2),
            ).addAction(R.drawable.ic_next, "Next sentence", action(ACTION_NEXT, 3))
            .addAction(R.drawable.ic_moon, "Sleep timer", action(ACTION_SLEEP, 4))
            .setStyle(
                MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(1, 2, 3),
            ).build()

    private fun holdFocus() {
        if (wake?.isHeld == false) wake?.acquire(60 * 60 * 1000L)
        if (focus != null) return
        focus =
            AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                ).setOnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS -> {
                            pausedByFocus = false
                            listener.pause()
                        }
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                            if (listener.state.value.playing) {
                                pausedByFocus = true
                                listener.pause()
                            }
                        }
                        AudioManager.AUDIOFOCUS_GAIN ->
                            if (pausedByFocus) {
                                pausedByFocus = false
                                listener.resume()
                            }
                    }
                }.build()
        audio.requestAudioFocus(focus!!)
    }

    private fun releaseFocus() {
        if (wake?.isHeld == true) wake?.release()
        // Keep focus while paused by a call, so we get it back afterwards.
        if (pausedByFocus) return
        focus?.let { audio.abandonAudioFocusRequest(it) }
        focus = null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing when the app is swiped away; stop if paused.
        if (!listener.state.value.playing) listener.close()
    }

    override fun onDestroy() {
        running = false
        scope.cancel()
        // The listening widget goes back to its idle look.
        refreshWidgets()
        releaseFocus()
        focus?.let { audio.abandonAudioFocusRequest(it) }
        unregisterReceiver(noisy)
        session.release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        @Volatile var running = false
        private const val CHANNEL = "listen"
        private const val NOTIFICATION = 7
        const val ACTION_TOGGLE = "app.fasaha.listen.TOGGLE"
        const val ACTION_NEXT = "app.fasaha.listen.NEXT"
        const val ACTION_PREV = "app.fasaha.listen.PREV"
        const val ACTION_BACK = "app.fasaha.listen.BACK"
        const val ACTION_SLEEP = "app.fasaha.listen.SLEEP"
        const val ACTION_CLOSE = "app.fasaha.listen.CLOSE"
    }
}
