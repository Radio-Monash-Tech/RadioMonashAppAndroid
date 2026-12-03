/** App-wide setup: loads saved settings, and Coil's image loader checks downloaded article photos before the network. */
package com.radmon.radmonradio

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.radmon.radmonradio.settings.AppSettings
import com.radmon.radmonradio.util.image.DownloadedImageMapper

class RadmonApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(DownloadedImageMapper(this@RadmonApplication)) }
            .build()
}
