package studio.rooftop.guitar

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/** Alpha for the performer, guitar and stool in the original greenhouse illustration's coordinates. */
internal fun venuePerformerMask(resources: Resources, width: Int, height: Int): Bitmap {
    val mask = BitmapFactory.decodeResource(resources, R.drawable.haeon_venue_mask)
    if (mask.width == width && mask.height == height) return mask
    return Bitmap.createScaledBitmap(mask, width, height, true).also { mask.recycle() }
}
