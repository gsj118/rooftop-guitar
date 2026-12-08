package studio.rooftop.guitar

import android.content.Context

internal class StudioOptions(context: Context) {
    val preferences = context.applicationContext.getSharedPreferences("studio_options", Context.MODE_PRIVATE)

    var volume: Int
        get() = preferences.getInt(VOLUME, 100).coerceIn(0, 100)
        set(value) {
            preferences.edit().putInt(VOLUME, value.coerceIn(0, 100)).apply()
        }

    var reducedMotion: Boolean
        get() = preferences.getBoolean(MOTION, false)
        set(value) {
            preferences.edit().putBoolean(MOTION, value).apply()
        }

    companion object {
        const val VOLUME = "volume"
        const val MOTION = "reducedMotion"
    }
}
