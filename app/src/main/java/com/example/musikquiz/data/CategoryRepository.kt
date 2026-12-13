package com.example.musikquiz.data

import android.content.Context
import android.util.Log
import com.example.musikquiz.Category
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.json.JSONObject

/**
 * Category definitions (assets/categories.json), their .xlsx song files in assets and the
 * saved state: which categories are enabled and which songs have been played.
 *
 * The SharedPreferences names and keys are the same as before the Compose migration, so
 * existing progress on the device is kept.
 */
class CategoryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val enabledPrefs = appContext.getSharedPreferences(
        "CategoriesPrefs",
        Context.MODE_PRIVATE
    )
    private val playedPrefs = appContext.getSharedPreferences(
        "PlayedSongsPrefs",
        Context.MODE_PRIVATE
    )
    private val gson = Gson()

    suspend fun loadCategories(): List<Category> = withContext(Dispatchers.IO) {
        try {
            val json = appContext.assets.open("categories.json").bufferedReader().use {
                it.readText()
            }
            val type = object : TypeToken<List<Category>>() {}.type
            gson.fromJson<List<Category>>(json, type).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load categories.json", e)
            emptyList()
        }
    }

    /** Song URL (key column) to answer (value column) for one category. Empty on error. */
    suspend fun loadSongs(category: Category): Map<String, String> = withContext(Dispatchers.IO) {
        val songs = LinkedHashMap<String, String>()
        try {
            appContext.assets.open(category.fileName).use { input ->
                WorkbookFactory.create(input).use { workbook ->
                    val formatter = DataFormatter()
                    for (row in workbook.getSheetAt(0)) {
                        if (row.rowNum == 0) continue // header
                        val key = formatter.formatCellValue(row.getCell(category.keyColumn)).trim()
                        val value = formatter.formatCellValue(
                            row.getCell(category.valueColumn)
                        ).trim()
                        if (key.isNotEmpty() && value.isNotEmpty()) songs[key] = value
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading song file ${category.fileName}", e)
        }
        songs
    }

    /** Saved enabled categories, or the first [count] categories if nothing is saved yet. */
    fun loadEnabled(all: List<Category>, count: Int): Set<String> {
        val names = all.map { it.name }.toSet()
        val saved = enabledPrefs.getStringSet(KEY_ENABLED, null).orEmpty().filter {
            it in names
        }.toSet()
        return saved.ifEmpty { all.take(count).map { it.name }.toSet() }
    }

    fun saveEnabled(enabled: Set<String>) {
        enabledPrefs.edit().putStringSet(KEY_ENABLED, enabled).apply()
    }

    fun loadPlayed(categoryNames: List<String>): Map<String, Set<String>> {
        val type = object : TypeToken<List<String>>() {}.type
        return categoryNames.associateWith { name ->
            val json = playedPrefs.getString(playedKey(name), null)
            json?.let { gson.fromJson<List<String>>(it, type)?.toSet() }.orEmpty()
        }
    }

    /** The answer bar's last song: category name, its tile color index and the answer. */
    fun loadNowPlaying(): Triple<String, Int, String>? = try {
        enabledPrefs.getString(KEY_NOW_PLAYING, null)?.let {
            val json = JSONObject(it)
            Triple(json.getString("category"), json.getInt("colorIndex"), json.getString("answer"))
        }
    } catch (e: Exception) {
        Log.e(TAG, "Could not read the saved answer", e)
        null
    }

    fun saveNowPlaying(categoryName: String, colorIndex: Int, answer: String) {
        val json =
            JSONObject()
                .put("category", categoryName)
                .put("colorIndex", colorIndex)
                .put("answer", answer)
        enabledPrefs.edit().putString(KEY_NOW_PLAYING, json.toString()).apply()
    }

    fun savePlayed(played: Map<String, Set<String>>) {
        val editor = playedPrefs.edit()
        played.forEach { (name, urls) ->
            editor.putString(playedKey(name), gson.toJson(urls.toList()))
        }
        editor.apply()
    }

    private fun playedKey(categoryName: String) = "played_$categoryName"

    private companion object {
        const val TAG = "CategoryRepository"
        const val KEY_ENABLED = "enabled_categories"
        const val KEY_NOW_PLAYING = "now_playing"
    }
}
