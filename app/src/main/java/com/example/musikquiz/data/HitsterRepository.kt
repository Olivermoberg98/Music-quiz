package com.example.musikquiz.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class TrackDetails(val name: String, val artists: String, val year: String?)

/** The saved current card: everything on the screen except the cover image itself. */
data class SavedCard(
    val uri: String,
    val name: String?,
    val artists: String?,
    val year: String?,
    /** Spotify image URI of the cover, used to load it again. */
    val imageUri: String?,
    val isRevealed: Boolean
)

/**
 * Looks up a scanned track with the Web API (the App Remote SDK doesn't give the release year)
 * and saves the current card, so it is still there after leaving the screen or the app.
 */
class HitsterRepository(context: Context) {
    private val http = OkHttpClient()
    private val prefs = context.applicationContext.getSharedPreferences(
        "HitsterPrefs",
        Context.MODE_PRIVATE
    )

    fun loadCard(): SavedCard? {
        val json = prefs.getString(KEY_CARD, null) ?: return null
        return try {
            val o = JSONObject(json)
            SavedCard(
                uri = o.getString("uri"),
                name = o.optStringOrNull("name"),
                artists = o.optStringOrNull("artists"),
                year = o.optStringOrNull("year"),
                imageUri = o.optStringOrNull("imageUri"),
                isRevealed = o.optBoolean("isRevealed")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Could not read the saved card", e)
            null
        }
    }

    /** Saves [card], or forgets the saved card if it is null. */
    fun saveCard(card: SavedCard?) {
        val json =
            card?.let {
                JSONObject()
                    .put("uri", it.uri)
                    .put("name", it.name)
                    .put("artists", it.artists)
                    .put("year", it.year)
                    .put("imageUri", it.imageUri)
                    .put("isRevealed", it.isRevealed)
                    .toString()
            }
        prefs.edit().putString(KEY_CARD, json).apply()
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else getString(key)

    /** Name, artists and album release year for a spotify:track: URI, or null on any error. */
    suspend fun fetchTrack(trackUri: String, accessToken: String): TrackDetails? =
        withContext(Dispatchers.IO) {
            val trackId = trackUri.substringAfterLast(":")
            val request =
                Request
                    .Builder()
                    .url("https://api.spotify.com/v1/tracks/$trackId")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .build()
            try {
                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "HTTP ${response.code} fetching track $trackId")
                        return@withContext null
                    }
                    val json = JSONObject(response.body?.string().orEmpty())
                    val artistArray = json.getJSONArray("artists")
                    val artists =
                        (0 until artistArray.length()).joinToString(", ") {
                            artistArray.getJSONObject(it).getString("name")
                        }
                    TrackDetails(
                        name = json.getString("name"),
                        artists = artists,
                        year =
                        json
                            .getJSONObject("album")
                            .optString("release_date")
                            .take(4)
                            .takeIf { it.length == 4 }
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching track $trackId", e)
                null
            }
        }

    private companion object {
        const val TAG = "HitsterRepository"
        const val KEY_CARD = "current_card"
    }
}
