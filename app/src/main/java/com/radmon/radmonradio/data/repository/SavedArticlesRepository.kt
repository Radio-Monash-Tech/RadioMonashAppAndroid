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
import kotlinx.coroutines.flow.map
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

    /** Saves [article], or removes it if it's already saved. */
    suspend fun toggleSaved(article: Article) {
        edit { list ->
            val index = list.indexOfFirst { it.article.id == article.id }
            if (index >= 0) list.removeAt(index) else list.add(SavedArticle(article))
        }
    }

    suspend fun unsave(articleId: String) {
        edit { list -> list.removeAll { it.article.id == articleId } }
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
