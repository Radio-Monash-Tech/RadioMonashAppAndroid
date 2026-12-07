package com.radmon.radmonradio.playback

import android.content.Context
import android.graphics.Bitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.radmon.radmonradio.R
import java.io.ByteArrayOutputStream

/** The white-on-blue station logo as artwork, for notifications and the media player when there's no cover to show. */
object AppIconArtwork {
    private const val SIZE_PX = 512

    @Volatile
    private var bitmap: Bitmap? = null

    fun bitmap(context: Context): Bitmap =
        bitmap ?: requireNotNull(ContextCompat.getDrawable(context, R.drawable.notification_logo))
            .toBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
            .also { bitmap = it }

    fun pngBytes(context: Context): ByteArray =
        ByteArrayOutputStream().use { out ->
            bitmap(context).compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
}
