package studio.rooftop.guitar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import kotlin.math.ceil

@OptIn(UnstableApi::class)
internal class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private lateinit var store: ProgressStore
    private lateinit var options: StudioOptions
    private val optionsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            StudioOptions.VOLUME -> player.volume = options.volume / 100f
            StudioOptions.MOTION -> {
                StageWidget.refresh(this)
                updateWidgetExpression()
            }
        }
    }
    private var roundValid = true
    private var roundPlayed = false
    private val widgetHandler = Handler(Looper.getMainLooper())
    private val widgetExpressionTick = Runnable { updateWidgetExpression() }
    private val debutAudienceTick = Runnable { updateDebutAudience() }
    private val widgetScreenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateWidgetExpression()
    }
    private val widgetMotionObserver = object : ContentObserver(widgetHandler) {
        override fun onChange(selfChange: Boolean) = updateWidgetExpression()
    }

    override fun onCreate() {
        super.onCreate()
        store = ProgressStore(this)
        options = StudioOptions(this)
        val progress = store.read()
        val available = Tracks.all.filter(progress::isUnlocked)
        val mode = PlaybackMode.saved(this)
        player = ExoPlayer.Builder(this).build().apply {
            volume = options.volume / 100f
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            setMediaItems(
                available.map { it.mediaItem(this@PlaybackService) },
                available.indexOfFirst { it.id == progress.selectedTrackId },
                0L,
            )
        }
        applyMode(mode, available)
        active = player
        options.preferences.registerOnSharedPreferenceChangeListener(optionsListener)
        widgetChangedCallback = ::updateWidgetExpression
        val screenEvents = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(widgetScreenReceiver, screenEvents, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(widgetScreenReceiver, screenEvents)
        }
        contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            widgetMotionObserver,
        )
        val openStage = PendingIntent.getActivity(
            this, 0, Intent(this, StageActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openStage)
            .setSessionExtras(modeExtras(mode))
            .setCallback(SessionCallback())
            .build()
        addSession(session)
        player.addListener(object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                val oldId = oldPosition.mediaItem?.mediaId
                val newId = newPosition.mediaItem?.mediaId
                when (reason) {
                    Player.DISCONTINUITY_REASON_AUTO_TRANSITION -> {
                        if (oldId != null && roundValid && roundPlayed) {
                            store.recordCompletion(oldId, COMPLETION_REWARD)
                        }
                        resetRound()
                    }
                    Player.DISCONTINUITY_REASON_SEEK -> resetRound(newPosition.positionMs == 0L)
                    else -> if (oldId != newId) resetRound(newPosition.positionMs == 0L)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) roundPlayed = true
            }

            override fun onPlayerError(error: PlaybackException) {
                resetRound(valid = false)
            }

            override fun onEvents(player: Player, events: Player.Events) {
                val track = Tracks.byId(player.currentMediaItem?.mediaId)
                val changedTrack = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) &&
                    track.id != store.read().selectedTrackId
                if (changedTrack) store.select(track)
                val refreshWidget = changedTrack || events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_PLAYER_ERROR,
                )
                if (refreshWidget) {
                    StageWidget.refresh(this@PlaybackService)
                }
                if (refreshWidget || events.containsAny(
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
                    )
                ) {
                    updateWidgetExpression()
                    updateDebutAudience()
                }
            }
        })
    }

    private fun updateDebutAudience() {
        widgetHandler.removeCallbacks(debutAudienceTick)
        if (!player.isPlaying || !roundValid || !roundPlayed) return
        val sampledAt = SystemClock.uptimeMillis()
        val position = player.currentPosition
        val nextPosition = store.advanceDebutAudience(position) ?: return
        val delay = ceil((nextPosition - position) / player.playbackParameters.speed.toDouble()).toLong()
        widgetHandler.postAtTime(debutAudienceTick, sampledAt + delay.coerceAtLeast(10L))
    }

    private fun updateWidgetExpression() {
        widgetHandler.removeCallbacks(widgetExpressionTick)
        if (active !== player || !player.isPlaying) return
        val trackId = player.currentMediaItem?.mediaId
        val sampledAt = SystemClock.uptimeMillis()
        val positionMs = player.currentPosition
        val enabled = StageWidget.expressionsEnabled(this)
        val expression = if (enabled) WidgetExpression.at(trackId, positionMs) else WidgetExpression.NEUTRAL
        if (!StageWidget.showExpression(this, expression) || !enabled) return
        // Read the player again at each boundary so delayed ticks cannot show an expired cue.
        val next = WidgetExpression.nextBoundary(trackId, positionMs) ?: return
        val delayMs = ceil((next - positionMs) / player.playbackParameters.speed.toDouble()).toLong()
        widgetHandler.postAtTime(widgetExpressionTick, sampledAt + delayMs.coerceAtLeast(10L))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo):
            MediaSession.ConnectionResult {
            val connection = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailablePlayerCommands(
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                        .removeAll(
                            Player.COMMAND_CHANGE_MEDIA_ITEMS,
                            Player.COMMAND_SET_MEDIA_ITEM,
                            Player.COMMAND_SET_REPEAT_MODE,
                            Player.COMMAND_SET_SHUFFLE_MODE,
                        )
                        .build(),
                )
            if (controller.uid == applicationInfo.uid) {
                connection.setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(SessionCommand(UNLOCK, Bundle.EMPTY))
                        .add(SessionCommand(SELECT, Bundle.EMPTY))
                        .add(SessionCommand(SET_MODE, Bundle.EMPTY))
                        .build(),
                )
            }
            return connection.build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ) = Futures.immediateFuture(
            SessionResult(
                when (customCommand.customAction) {
                    UNLOCK -> unlock(Tracks.find(args.getString(TRACK_ID)))
                    SELECT -> select(Tracks.find(args.getString(TRACK_ID)))
                    SET_MODE -> changeMode(PlaybackMode.fromName(args.getString(MODE)))
                    else -> SessionResult.RESULT_ERROR_NOT_SUPPORTED
                },
            ),
        )
    }

    private fun unlock(track: Track?): Int {
        if (track == null) return SessionResult.RESULT_ERROR_BAD_VALUE
        if (!store.unlock(track)) return SessionResult.RESULT_ERROR_INVALID_STATE
        val progress = store.read()
        val insertIndex = Tracks.all.takeWhile { it.id != track.id }.count(progress::isUnlocked)
        player.addMediaItem(insertIndex, track.mediaItem(this))
        if (player.shuffleModeEnabled) setShuffleOrder(Tracks.all.filter(progress::isUnlocked))
        StageWidget.refresh(this)
        return SessionResult.RESULT_SUCCESS
    }

    private fun select(track: Track?): Int {
        if (track == null) return SessionResult.RESULT_ERROR_BAD_VALUE
        val index = (0 until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == track.id }
            ?: return SessionResult.RESULT_ERROR_INVALID_STATE
        player.seekTo(index, 0L)
        player.startOrRetry()
        return SessionResult.RESULT_SUCCESS
    }

    private fun changeMode(mode: PlaybackMode?): Int {
        if (mode == null) return SessionResult.RESULT_ERROR_BAD_VALUE
        if (mode != PlaybackMode.fromPlayer(player)) {
            mode.save(this)
            applyMode(mode, Tracks.all.filter(store.read()::isUnlocked))
            session.setSessionExtras(modeExtras(mode))
        }
        return SessionResult.RESULT_SUCCESS
    }

    private fun applyMode(mode: PlaybackMode, available: List<Track>) {
        if (mode == PlaybackMode.SHUFFLE) setShuffleOrder(available)
        player.repeatMode = if (mode == PlaybackMode.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_ALL
        player.shuffleModeEnabled = mode == PlaybackMode.SHUFFLE
    }

    private fun setShuffleOrder(available: List<Track>) {
        val order = PlaybackMode.shuffleOrder(this, available)
        player.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(order, 0L))
    }

    private fun modeExtras(mode: PlaybackMode) = Bundle().apply { putString(MODE, mode.name) }

    private fun resetRound(valid: Boolean = true) {
        roundValid = valid
        roundPlayed = player.isPlaying
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == PLAY) {
            showStartingNotification()
            player.startOrRetry()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun showStartingNotification() {
        // A widget can launch the service before Media3 connects its notification controller.
        // Satisfy Android's foreground-service deadline using Media3's notification slot.
        val channel = DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW),
        )
        val notification = Notification.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_play)
            .setContentTitle(getString(Tracks.byId(player.currentMediaItem?.mediaId).titleRes))
            .setContentText(getString(R.string.player_loading))
            .setContentIntent(session.sessionActivity)
            .setOnlyAlertOnce(true)
            .build()
        startForeground(
            DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    override fun onDestroy() {
        options.preferences.unregisterOnSharedPreferenceChangeListener(optionsListener)
        widgetChangedCallback = null
        widgetHandler.removeCallbacks(widgetExpressionTick)
        widgetHandler.removeCallbacks(debutAudienceTick)
        unregisterReceiver(widgetScreenReceiver)
        contentResolver.unregisterContentObserver(widgetMotionObserver)
        active = null
        session.release()
        player.release()
        StageWidget.refresh(this)
        super.onDestroy()
    }

    companion object {
        const val PLAY = "studio.rooftop.guitar.PLAY"
        const val UNLOCK = "studio.rooftop.guitar.UNLOCK"
        const val SELECT = "studio.rooftop.guitar.SELECT"
        const val SET_MODE = "studio.rooftop.guitar.SET_MODE"
        const val TRACK_ID = "trackId"
        const val MODE = "mode"
        const val COMPLETION_REWARD = 6L

        var active: ExoPlayer? = null
            private set

        private var widgetChangedCallback: (() -> Unit)? = null

        fun onWidgetsChanged() {
            widgetChangedCallback?.invoke()
        }
    }
}

internal fun Player.wantsPlayback(): Boolean = playWhenReady && playbackState != Player.STATE_IDLE

internal fun Player.startOrRetry() {
    if (playbackState == Player.STATE_IDLE) prepare()
    play()
}
