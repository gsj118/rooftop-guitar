package studio.rooftop.guitar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.media3.common.C

internal class StageWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, content(context))
        PlaybackService.onWidgetsChanged()
    }

    override fun onDisabled(context: Context) {
        PlaybackService.onWidgetsChanged()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val player = PlaybackService.active
        when (intent.action) {
            Intent.ACTION_MY_PACKAGE_REPLACED -> refresh(context)
            TOGGLE -> {
                if (player?.wantsPlayback() == true) {
                    player.pause()
                } else {
                    context.startForegroundService(
                        Intent(context, PlaybackService::class.java).setAction(PlaybackService.PLAY),
                    )
                }
            }
            NEXT -> {
                if (player != null) {
                    if (player.mediaItemCount > 1) {
                        // Media3 follows the active shuffle order. In one-song mode a manual skip
                        // still wraps past the last song in the catalog.
                        val next = player.nextMediaItemIndex.takeUnless { it == C.INDEX_UNSET } ?: 0
                        player.seekTo(next, 0L)
                    }
                } else {
                    val store = ProgressStore(context)
                    val progress = store.read()
                    val available = Tracks.all.filter(progress::isUnlocked)
                    if (available.size > 1) {
                        val order = if (PlaybackMode.saved(context) == PlaybackMode.SHUFFLE) {
                            PlaybackMode.shuffleOrder(context, available).map { available[it] }
                        } else {
                            available
                        }
                        val current = order.indexOfFirst { it.id == progress.selectedTrackId }
                        store.select(order[(current + 1) % order.size])
                        refresh(context)
                    }
                }
            }
        }
    }

    companion object {
        private const val OPEN_STAGE = "studio.rooftop.guitar.WIDGET_OPEN_STAGE"
        private const val TOGGLE = "studio.rooftop.guitar.WIDGET_TOGGLE"
        private const val NEXT = "studio.rooftop.guitar.WIDGET_NEXT"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StageWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, content(context))
        }

        fun showExpression(context: Context, expression: WidgetExpression): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StageWidget::class.java))
            if (ids.isEmpty()) return false
            val update = RemoteViews(context.packageName, R.layout.widget_playing)
            update.setExpression(expression)
            manager.partiallyUpdateAppWidget(ids, update)
            return true
        }

        fun expressionsEnabled(context: Context): Boolean =
            !StudioOptions(context).reducedMotion &&
                context.getSystemService(PowerManager::class.java)?.isInteractive == true &&
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

        private fun content(context: Context): RemoteViews {
            val player = PlaybackService.active
            val store = ProgressStore(context)
            val progress = store.read()
            val appearance = StudioAppearance.read(store.preferences)
            val track = Tracks.byId(player?.currentMediaItem?.mediaId ?: progress.selectedTrackId)
            val hasNext = Tracks.all.count(progress::isUnlocked) > 1
            val moving = player?.isPlaying == true && !StudioOptions(context).reducedMotion &&
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            val canPause = player?.wantsPlayback() == true
            val layout = if (moving) R.layout.widget_playing else R.layout.widget_idle
            return RemoteViews(context.packageName, layout).apply {
                val artId = if (moving) R.id.stage_playing else R.id.stage_idle
                if (moving) {
                    WidgetArt.showStrumming(this, context.resources, track.artIndex, appearance)
                    val expression = if (expressionsEnabled(context)) {
                        WidgetExpression.at(track.id, player.currentPosition)
                    } else {
                        WidgetExpression.NEUTRAL
                    }
                    setExpression(expression)
                } else {
                    setImageViewBitmap(artId, WidgetArt.frame(context.resources, track.artIndex, appearance))
                }
                setTextViewText(R.id.track_title, context.getString(track.titleRes))
                setImageViewResource(R.id.toggle, if (canPause) R.drawable.ic_pause else R.drawable.ic_play)
                setContentDescription(R.id.toggle, context.getString(if (canPause) R.string.pause else R.string.play))
                setOnClickPendingIntent(
                    artId,
                    PendingIntent.getActivity(
                        context, 0,
                        Intent(context, StageActivity::class.java).setAction(OPEN_STAGE)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        FLAGS,
                    ),
                )
                setOnClickPendingIntent(R.id.toggle, action(context, TOGGLE))
                setViewVisibility(R.id.next, if (hasNext) View.VISIBLE else View.GONE)
                if (hasNext) setOnClickPendingIntent(R.id.next, action(context, NEXT))
            }
        }

        private fun RemoteViews.setExpression(expression: WidgetExpression) {
            setViewVisibility(
                R.id.stage_eyes_closed,
                if (expression == WidgetExpression.EYES_CLOSED) View.VISIBLE else View.GONE,
            )
            setViewVisibility(
                R.id.stage_smile,
                if (expression == WidgetExpression.SMILE) View.VISIBLE else View.GONE,
            )
        }

        private fun action(context: Context, action: String): PendingIntent =
            PendingIntent.getBroadcast(context, 0, Intent(context, StageWidget::class.java).setAction(action), FLAGS)
    }
}
