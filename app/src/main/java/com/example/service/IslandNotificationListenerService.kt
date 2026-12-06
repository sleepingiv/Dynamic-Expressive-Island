package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.scale
import com.example.IslandApplication
import com.example.model.AlertType
import com.example.model.LiveActivity
import java.util.Locale
import java.util.concurrent.TimeUnit

class IslandNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeMediaController: MediaController? = null
    private var latestLyricHint: String? = null
    private var cachedArtKey: String? = null
    private var cachedArtBitmap: Bitmap? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaState(activeMediaController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaState(activeMediaController)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachController(controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val app = applicationContext as? IslandApplication ?: return
        app.stateCoordinator.refreshReadiness()

        runCatching {
            mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val comp = ComponentName(this, IslandNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, comp)
            val current = mediaSessionManager?.getActiveSessions(comp)
            attachController(current?.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: current?.firstOrNull())
        }

        runCatching {
            activeNotifications?.forEach { sbn -> processNotification(sbn, isInitialSync = true) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        detachController()
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
        (applicationContext as? IslandApplication)?.stateCoordinator?.refreshReadiness()
    }

    private fun attachController(controller: MediaController?) {
        if (activeMediaController?.sessionToken == controller?.sessionToken) {
            pushMediaState(controller)
            return
        }
        detachController()
        activeMediaController = controller
        controller?.registerCallback(mediaCallback)
        pushMediaState(controller)
    }

    private fun detachController() {
        runCatching { activeMediaController?.unregisterCallback(mediaCallback) }
        activeMediaController = null
    }

    private fun pushMediaState(controller: MediaController?) {
        val app = applicationContext as? IslandApplication ?: return
        val coordinator = app.stateCoordinator
        if (controller == null) {
            coordinator.removeActivity("media_live")
            return
        }
        val metadata = controller.metadata ?: return
        val playback = controller.playbackState
        val stateCode = playback?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_STOPPED || stateCode == PlaybackState.STATE_NONE) {
            coordinator.removeActivity("media_live")
            return
        }

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val rawArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val artKey = "$title|$artist|$album"
        val art = if (rawArt == null) {
            cachedArtKey = null
            cachedArtBitmap = null
            null
        } else if (cachedArtKey == artKey && cachedArtBitmap != null) {
            cachedArtBitmap
        } else {
            val scaled = downsampleArtwork(rawArt, 128)
            cachedArtKey = artKey
            cachedArtBitmap = scaled
            scaled
        }
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val position = playback?.position?.coerceAtLeast(0L) ?: 0L
        val lyric = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?.takeIf { it.isNotBlank() && it != artist && it != album }
            ?: latestLyricHint

        val pkg = controller.packageName
        val appLabel = app.appDiscoveryRepository.loadAppLabel(pkg)

        coordinator.upsertActivity(
            LiveActivity.Media(
                id = "media_live",
                packageName = pkg,
                appName = appLabel,
                title = title,
                artist = artist,
                album = album,
                lyricLine = lyric,
                isPlaying = stateCode == PlaybackState.STATE_PLAYING,
                positionMs = position,
                durationMs = duration,
                artwork = art,
                contentIntent = controller.sessionActivity
            )
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn == null) return
        processNotification(sbn, rankingMap, isInitialSync = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val coordinator = (applicationContext as? IslandApplication)?.stateCoordinator ?: return
        val pkg = sbn.packageName
        coordinator.removeActivity("notif_${sbn.key}")
        coordinator.removeActivity("progress_${sbn.key}")
        when (pkg) {
            "com.google.android.deskclock", "com.android.deskclock" -> coordinator.removeActivity("timer_${sbn.key}")
            "com.gravl.app", "com.gains.gravl" -> coordinator.removeActivity("gravl_${sbn.key}")
            "com.google.android.apps.maps" -> coordinator.removeActivity("nav_live")
            "com.google.android.apps.recorder", "com.android.soundrecorder", "com.miui.voicerecorder" ->
                coordinator.removeActivity("rec_live")
        }
    }

    private fun processNotification(
        sbn: StatusBarNotification,
        rankingMap: RankingMap? = null,
        isInitialSync: Boolean
    ) {
        val app = applicationContext as? IslandApplication ?: return
        val coordinator = app.stateCoordinator
        val settings = coordinator.settingsState.value
        val pkg = sbn.packageName
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        // Capture synced lyrics when music players post ticker/subtext lyrics
        if (notification.category == Notification.CATEGORY_TRANSPORT && !notification.tickerText.isNullOrBlank()) {
            latestLyricHint = notification.tickerText.toString()
            pushMediaState(activeMediaController)
        }

        // 1. Gravl Workout Rest Timer
        if (pkg == "com.gravl.app" || pkg == "com.gains.gravl") {
            coordinator.upsertActivity(
                LiveActivity.TimerActivity(
                    id = "gravl_${sbn.key}",
                    label = title.ifBlank { "Rest Timer" },
                    remainingText = text.ifBlank { formatChrono(notification) },
                    isGravlRest = true,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 2. Clock Timers, Stopwatches & Alarms
        if (pkg == "com.google.android.deskclock" || pkg == "com.android.deskclock") {
            if (notification.category == Notification.CATEGORY_ALARM && !isInitialSync) {
                coordinator.emitSystemAlert(AlertType.ALARM_UPCOMING, title.ifBlank { "Alarm" }, text)
            } else if (extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) ||
                title.contains("Timer", true) || title.contains("Stopwatch", true)
            ) {
                val isStopwatch = title.contains("Stopwatch", true)
                coordinator.upsertActivity(
                    LiveActivity.TimerActivity(
                        id = "timer_${sbn.key}",
                        label = title.ifBlank { "Clock" },
                        remainingText = text.ifBlank { formatChrono(notification) },
                        isStopwatch = isStopwatch,
                        contentIntent = notification.contentIntent
                    )
                )
                return
            }
        }

        // 3. Google Maps Navigation
        if (pkg == "com.google.android.apps.maps" && notification.category == Notification.CATEGORY_NAVIGATION) {
            coordinator.upsertActivity(
                LiveActivity.Navigation(
                    id = "nav_live",
                    instruction = title.ifBlank { "Navigating" },
                    distanceText = subText.ifBlank { "Next turn" },
                    etaText = text,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 4. Voice Recorder
        if (pkg == "com.google.android.apps.recorder" || pkg == "com.android.soundrecorder" || pkg == "com.miui.voicerecorder") {
            coordinator.upsertActivity(
                LiveActivity.VoiceRecorder(
                    id = "rec_live",
                    title = title.ifBlank { "Voice Recording" },
                    elapsedText = text.ifBlank { "Recording" },
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 5. Google Sports Scoreline
        if (pkg == "com.google.android.googlequicksearchbox" &&
            (subText.contains("Live", true) || text.contains(" - "))
        ) {
            val parts = title.split(" vs ", " - ", limit = 2)
            coordinator.upsertActivity(
                LiveActivity.SportsScore(
                    id = "sports_live",
                    league = subText.ifBlank { "Live Match" },
                    homeTeam = parts.getOrNull(0)?.take(6) ?: "HOME",
                    awayTeam = parts.getOrNull(1)?.take(6) ?: "AWAY",
                    scoreLine = text.take(10),
                    matchClock = "LIVE",
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 6. Rides & Deliveries
        if (pkg in listOf("com.ubercab", "com.olacabs.customer", "com.application.zomato", "in.swiggy.android", "com.rapido.passenger")) {
            coordinator.upsertActivity(
                LiveActivity.RideOrDelivery(
                    id = "ride_${sbn.key}",
                    serviceName = app.appDiscoveryRepository.loadAppLabel(pkg),
                    statusTitle = title.ifBlank { "Live Update" },
                    etaText = text.ifBlank { "On the way" },
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 7. Progress Indication (downloads, installs, copying, uploads)
        val progMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indet = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        if (progMax > 0 || indet || notification.category == Notification.CATEGORY_PROGRESS) {
            coordinator.upsertActivity(
                LiveActivity.ProgressTask(
                    id = "progress_${sbn.key}",
                    title = title.ifBlank { app.appDiscoveryRepository.loadAppLabel(pkg) },
                    detail = text,
                    progress = progVal,
                    max = progMax.coerceAtLeast(100),
                    indeterminate = indet,
                    contentIntent = notification.contentIntent
                )
            )
            return
        }

        // 8. Incoming Notifications (skip initial backlog & media transport)
        if (isInitialSync || !settings.notificationsEnabled) return
        if (notification.category == Notification.CATEGORY_TRANSPORT) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        if (settings.filterSilentNotifications && rankingMap != null) {
            val ranking = Ranking()
            if (rankingMap.getRanking(sbn.key, ranking)) {
                if (ranking.importance <= NotificationManager.IMPORTANCE_LOW) return
            }
        }

        if (!settings.allowAllNotificationApps && pkg !in settings.notificationAllowedPackages) {
            return
        }

        if (title.isBlank() && text.isBlank()) return

        val actions = notification.actions?.mapNotNull { action ->
            val label = action.title?.toString() ?: return@mapNotNull null
            val pending = action.actionIntent ?: return@mapNotNull null
            label to pending
        } ?: emptyList()

        val iconBitmap = app.appDiscoveryRepository.loadAppIconBitmap(pkg, 64)
        coordinator.upsertActivity(
            LiveActivity.IncomingNotification(
                id = "notif_${sbn.key}",
                packageName = pkg,
                appName = app.appDiscoveryRepository.loadAppLabel(pkg),
                title = title.ifBlank { app.appDiscoveryRepository.loadAppLabel(pkg) },
                text = text,
                timestampMs = sbn.postTime,
                appIcon = iconBitmap,
                contentIntent = notification.contentIntent,
                actionTitles = actions
            ),
            autoDismissMs = settings.collapsedNotificationDurationMs
        )
    }

    private fun downsampleArtwork(source: Bitmap, maxEdgePx: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxEdgePx && h <= maxEdgePx) return source
        val scaleFactor = maxEdgePx.toFloat() / maxOf(w, h).coerceAtLeast(1)
        val targetW = (w * scaleFactor).toInt().coerceAtLeast(1)
        val targetH = (h * scaleFactor).toInt().coerceAtLeast(1)
        return source.scale(targetW, targetH)
    }

    private fun formatChrono(notification: Notification): String {
        val diff = kotlin.math.abs(System.currentTimeMillis() - notification.`when`)
        val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
        val secs = TimeUnit.MILLISECONDS.toSeconds(diff) % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
