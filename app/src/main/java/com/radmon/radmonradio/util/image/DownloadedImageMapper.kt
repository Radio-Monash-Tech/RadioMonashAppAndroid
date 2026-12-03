/** Makes Coil load an article photo from its downloaded copy, when there is one, instead of the network. */
package com.radmon.radmonradio.util.image

import android.content.Context
import coil.map.Mapper
import coil.request.Options
import com.radmon.radmonradio.data.repository.ArticleDownloads
import java.io.File

class DownloadedImageMapper(private val context: Context) : Mapper<String, File> {
    // null means "not downloaded", so Coil carries on and loads the link as normal
    override fun map(data: String, options: Options): File? =
        if (data.startsWith("http")) ArticleDownloads.savedFile(context, data) else null
}
