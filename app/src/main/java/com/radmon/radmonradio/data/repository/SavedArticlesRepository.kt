/** Bookmarked articles, saved in DataStore as one JSON list. */
package com.radmon.radmonradio.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.data.model.SavedArticle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import java.time.Instant

@SuppressLint("StaticFieldLeak")
class SavedArticlesRepository private constructor(private val context: Context) {

    private val instantAdapter = object : JsonSerializer<Instant>, JsonDeserializer<Instant> {
        override fun serialize(src: Instant, typeOfSrc: Type, context: JsonSerializationContext) =
            JsonPrimitive(src.toString())

        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): Instant =
            Instant.parse(json.asString)
    }
    private val gson = GsonBuilder()
        .registerTypeAdapter(Instant::class.java, instantAdapter)
        .create()
    private val listType = TypeToken.getParameterized(List::class.java, SavedArticle::class.java).type

    /** Every saved article, newest save first. */
    val savedArticles: Flow<List<SavedArticle>> = context.savedArticlesDataStore.data
        .map { prefs -> decode(prefs[KEY_SAVED_JSON]).sortedByDescending { it.savedAt } }

    /** Saves [article], or removes it (and any downloaded photos) if it's already saved. */
    suspend fun toggleSaved(article: Article) {
        edit { list ->
            val index = list.indexOfFirst { it.article.id == article.id }
            if (index >= 0) {
                removeDownloadedPhotos(list[index])
                list.removeAt(index)
            } else {
                list.add(SavedArticle(article))
            }
        }
    }

    /** Removes the bookmark and any downloaded photos. */
    suspend fun unsave(articleId: String) {
        edit { list ->
            list.filter { it.article.id == articleId }.forEach(::removeDownloadedPhotos)
            list.removeAll { it.article.id == articleId }
        }
    }

    /** Saves the photos, bookmarking first if needed; false if it failed. */
    suspend fun download(article: Article): Boolean {
        // bookmark first, so the text is kept even if the photos fail
        edit { list ->
            if (list.none { it.article.id == article.id }) list.add(SavedArticle(article))
        }
        // parsing the body for its photos is real work, so keep it off the main thread
        val urls = withContext(Dispatchers.Default) { ArticleDownloads.imageUrls(article) }
        val succeeded = ArticleDownloads.download(context, urls)
        if (succeeded) {
            setDownloaded(article.id, true)
        } else {
            // don't keep half a download
            ArticleDownloads.remove(context, urls)
        }
        return succeeded
    }

    /** Deletes the photos but keeps the bookmark. */
    suspend fun removeDownload(articleId: String) {
        edit { list ->
            list.filter { it.article.id == articleId }.forEach(::removeDownloadedPhotos)
        }
        setDownloaded(articleId, false)
    }

    private suspend fun setDownloaded(articleId: String, downloaded: Boolean) {
        edit { list ->
            list.replaceAll { if (it.article.id == articleId) it.copy(isDownloaded = downloaded) else it }
        }
    }

    private fun removeDownloadedPhotos(saved: SavedArticle) {
        if (saved.isDownloaded) ArticleDownloads.remove(context, ArticleDownloads.imageUrls(saved.article))
    }

    private suspend fun edit(change: (MutableList<SavedArticle>) -> Unit) {
        context.savedArticlesDataStore.edit { prefs ->
            val list = decode(prefs[KEY_SAVED_JSON]).toMutableList()
            change(list)
            prefs[KEY_SAVED_JSON] = gson.toJson(list)
        }
    }

    private fun decode(json: String?): List<SavedArticle> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            gson.fromJson<List<SavedArticle>>(json, listType).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse saved articles", e)
            emptyList()
        }
    }

    companion object {
        private const val TAG = "SavedArticlesRepository"
        private const val DATASTORE_NAME = "saved_articles_store"
        private val Context.savedArticlesDataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)
        private val KEY_SAVED_JSON = stringPreferencesKey("saved_articles_json")

        @Volatile
        private var INSTANCE: SavedArticlesRepository? = null

        fun getInstance(context: Context): SavedArticlesRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SavedArticlesRepository(context.applicationContext).also { INSTANCE = it }
            }
    }
}
