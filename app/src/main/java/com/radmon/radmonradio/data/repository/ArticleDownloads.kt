/**
 * Saves downloaded articles' photos on the device so they read fully offline (mirrors iOS's ArticleDownloads).
 * Files live in the app's private storage, named by a hash of their link; Android never clears this folder.
 */
package com.radmon.radmonradio.data.repository

import android.content.Context
import android.util.Log
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.util.html.ArticleBlock
import com.radmon.radmonradio.util.html.ArticleHtmlParser
import com.radmon.radmonradio.util.squarespaceSized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object ArticleDownloads {
    private const val TAG = "ArticleDownloads"
    private const val FOLDER = "ArticleImages"
    private const val TIMEOUT_MILLIS = 15_000

    // Which images

    /** Every image an article shows, at the sizes the app asks for, without repeats. */
    fun imageUrls(article: Article): List<String> {
        val urls = mutableSetOf<String>()
        article.imageUrl?.let { cover ->
            // the lead card uses 1000px, list rows 300px
            urls += cover.squarespaceSized(1000)
            urls += cover.squarespaceSized(300)
        }
        ArticleHtmlParser.blocks(article.bodyHtml)
            .filterIsInstance<ArticleBlock.Image>()
            .forEach { urls += it.url.squarespaceSized(1000) }
        return urls.toList()
    }

    // Downloading and removing

    /** Downloads every image at the same time; false if any failed. */
    suspend fun download(context: Context, urls: List<String>): Boolean = withContext(Dispatchers.IO) {
        folder(context).mkdirs()
        coroutineScope {
            urls.map { url -> async { downloadOne(context, url) } }.awaitAll().all { it }
        }
    }

    fun remove(context: Context, urls: List<String>) {
        urls.forEach { file(context, it).delete() }
    }

    /** The saved copy of an image, if there is one. */
    fun savedFile(context: Context, url: String): File? = file(context, url).takeIf { it.exists() }

    private fun downloadOne(context: Context, url: String): Boolean {
        val target = file(context, url)
        // already saved
        if (target.exists()) return true
        return try {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MILLIS
                readTimeout = TIMEOUT_MILLIS
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return false
                // write to a temp file first so a failed download never leaves half an image
                val temp = File(target.parentFile, "${target.name}.part")
                connection.inputStream.use { input -> temp.outputStream().use { input.copyTo(it) } }
                temp.renameTo(target)
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't download $url", e)
            false
        }
    }

    // Saved files

    private fun folder(context: Context) = File(context.filesDir, FOLDER)

    // image links are long, so each file is named by a hash of its link
    private fun file(context: Context, url: String): File {
        val hash = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return File(folder(context), hash.joinToString("") { "%02x".format(it) })
    }
}
