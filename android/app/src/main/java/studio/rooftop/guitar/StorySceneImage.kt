package studio.rooftop.guitar

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView

internal fun Context.storySceneImage(image: Int, description: CharSequence): ImageView =
    ImageView(this).apply {
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val density = resources.displayMetrics.density
        adjustViewBounds = true
        maxHeight = ((if (landscape) 168 else 256) * density).toInt()
        scaleType = ImageView.ScaleType.FIT_CENTER
        setImageResource(image)
        contentDescription = description
        background = GradientDrawable().apply {
            setColor(0xff322634.toInt())
            cornerRadius = 14f * density
        }
        clipToOutline = true
    }
