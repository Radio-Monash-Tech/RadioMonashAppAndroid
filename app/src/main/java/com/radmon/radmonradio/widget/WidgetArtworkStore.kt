/** Saves the song's cover for the home screen widget, so it's there when the app isn't; mirrors iOS's WidgetArtworkStore. */
package com.radmon.radmonradio.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

internal object WidgetArtworkStore {
    // enough for the small widget, where the cover fills it, and well inside what a widget may be sent
    private const val PIXEL_SIZE = 400
    private const val DIRECTORY = "widget_artwork"

    /** The cover as a square bitmap, from the saved copy or the network; null if neither has it. */
    suspend fun load(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, DIRECTORY)
        val file = File(directory, fileName(url))
        if (file.exists()) {
            BitmapFactory.decodeFile(file.path)?.let { return@withContext it }
        }

        val request = ImageRequest.Builder(context)
            .data(url)
            .size(PIXEL_SIZE)
            .allowHardware(false)
            .build()
        val loaded = (context.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
            ?: return@withContext null
        val cover = squared(loaded)

        runCatching {
            directory.mkdirs()
            file.outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            // only the current cover is shown, so older ones are deleted
            directory.listFiles()?.forEach { if (it != file) it.delete() }
        }
        cover
    }

    // a centre-cropped square copy; Coil's own bitmap is never changed or recycled
    private fun squared(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val cropped = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        return if (side == PIXEL_SIZE) cropped else Bitmap.createScaledBitmap(cropped, PIXEL_SIZE, PIXEL_SIZE, true)
    }

    // a short name made from the url, the same every time for the same cover
    private fun fileName(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) } + ".jpg"
    }
}
