/** Persists articles the user has bookmarked. Mirrors iOS's SavedArticle / modelContext.save(). */
package com.radmon.radmonradio.data.repository

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.data.model.ArticleTopic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

@SuppressLint("StaticFieldLeak")
class SavedArticlesRepository private constructor(private val context: Context) {

    private val instantAdapter = object : JsonSerializer<Instant>, JsonDeserializer<Instant> {
        override fun serialize(src: Instant, typeOfSrc: java.lang.reflect.Type, ctx: com.google.gson.JsonSerializationContext) =
            JsonPrimitive(src.toString())
        override fun deserialize(json: com.google.gson.JsonElement, typeOfT: java.lang.reflect.Type, ctx: com.google.gson.JsonDeserializationContext): Instant =
            Instant.parse(json.asString)
    }

    private val gson = GsonBuilder()
        .registerTypeAdapter(Instant::class.java, instantAdapter)
        .create()

    private val listType = TypeToken.getParameterized(List::class.java, Article::class.java).type

    val savedArticles: Flow<List<Article>> = context.savedArticlesDataStore.data.map { prefs ->
        val json = prefs[KEY_SAVED_JSON] ?: return@map emptyList<Article>()
        runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(json, listType) as? List<Article> ?: emptyList()
        }.getOrElse { emptyList() }
    }

    suspend fun toggleSave(article: Article) {
        context.savedArticlesDataStore.edit { prefs ->
            val current: List<Article> = prefs[KEY_SAVED_JSON]?.let { json ->
                runCatching {
                    @Suppress("UNCHECKED_CAST")
                    gson.fromJson(json, listType) as? List<Article>
                }.getOrNull()
            } ?: emptyList()

            val updated = if (current.any { it.id == article.id }) {
                current.filter { it.id != article.id }
            } else {
                listOf(article) + current
            }
            prefs[KEY_SAVED_JSON] = gson.toJson(updated)
        }
    }

    suspend fun isSaved(articleId: String): Boolean =
        savedArticles.map { list -> list.any { it.id == articleId } }.first()

    companion object {
        private val Context.savedArticlesDataStore: DataStore<Preferences> by preferencesDataStore(name = "saved_articles_store")
        private val KEY_SAVED_JSON = stringPreferencesKey("saved_articles_json")

        @Volatile
        private var INSTANCE: SavedArticlesRepository? = null
        fun getInstance(context: Context): SavedArticlesRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SavedArticlesRepository(context.applicationContext).also { INSTANCE = it }
            }
    }
}
