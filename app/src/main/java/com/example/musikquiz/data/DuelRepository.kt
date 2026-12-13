package com.example.musikquiz.data

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class TrackInfo(val id: String, val name: String, val uri: String, val artists: List<String>)

sealed interface PlaylistResult {
    data class Success(val name: String?, val tracks: List<TrackInfo>) : PlaylistResult

    /** [httpCode] is null for network errors. */
    data class Failure(val httpCode: Int?) : PlaylistResult
}

/**
 * The saved Duel screen: the setup and the game in progress (or its results). Gson fills these
 * in without Kotlin's null checks, so every field is nullable and checked when restoring.
 */
data class SavedDuel(
    val phase: String?,
    val playlistId: String?,
    val playlistName: String?,
    val teams: List<SavedTeam>?,
    val songCount: Int?,
    val songsPlayed: Int?,
    val currentTrack: SavedTrack?,
    val isRevealed: Boolean?
)

data class SavedTeam(val id: Long?, val name: String?, val score: Int?)

data class SavedTrack(
    val id: String?,
    val name: String?,
    val uri: String?,
    val artists: List<String>?
) {
    fun toTrackInfo(): TrackInfo? = if (id != null &&
        name != null &&
        uri != null
    ) {
        TrackInfo(id, name, uri, artists.orEmpty())
    } else {
        null
    }
}

/**
 * Loads Duel playlists from the Spotify Web API, remembers which songs have been played and saves
 * the current game, so it is still there after leaving the screen or the app.
 */
class DuelRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "DuelPlayedSongsPrefs",
        Context.MODE_PRIVATE
    )
    private val http = OkHttpClient()
    private val gson = Gson()

    suspend fun loadPlaylist(playlistId: String, accessToken: String): PlaylistResult =
        withContext(Dispatchers.IO) {
            try {
                val name = fetchPlaylistName(playlistId, accessToken)
                val tracks = mutableListOf<TrackInfo>()
                var url: String? = "$API/playlists/$playlistId/tracks?limit=100"
                while (url != null) {
                    val json = get(url, accessToken)
                    val items = json.getJSONArray("items")
                    for (i in 0 until items.length()) {
                        // Skip removed/unavailable items, podcast episodes and local files
                        val track = items.getJSONObject(i).optJSONObject("track") ?: continue
                        if (track.optString("type") != "track" || track.isNull("id")) continue
                        val artists = track.getJSONArray("artists")
                        tracks +=
                            TrackInfo(
                                id = track.getString("id"),
                                name = track.getString("name"),
                                uri = track.getString("uri"),
                                artists = List(artists.length()) {
                                    artists.getJSONObject(it).getString("name")
                                }
                            )
                    }
                    url = if (json.isNull("next")) null else json.getString("next")
                }
                PlaylistResult.Success(name, tracks)
            } catch (e: HttpException) {
                PlaylistResult.Failure(e.code)
            } catch (e: IOException) {
                Log.e(TAG, "Network error loading playlist $playlistId", e)
                PlaylistResult.Failure(null)
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing playlist $playlistId", e)
                PlaylistResult.Failure(null)
            }
        }

    fun loadPlayed(): Set<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return prefs.getString(KEY_PLAYED, null)?.let {
            gson.fromJson<List<String>>(it, type)?.toSet()
        }.orEmpty()
    }

    fun loadGame(): SavedDuel? = try {
        prefs.getString(KEY_GAME, null)?.let { gson.fromJson(it, SavedDuel::class.java) }
    } catch (e: Exception) {
        Log.e(TAG, "Could not read the saved game", e)
        null
    }

    fun saveGame(game: SavedDuel) {
        prefs.edit().putString(KEY_GAME, gson.toJson(game)).apply()
    }

    fun savePlayed(played: Set<String>) {
        prefs.edit().putString(KEY_PLAYED, gson.toJson(played.toList())).apply()
    }

    // The name is only for display, so a failure here doesn't fail the whole load
    private fun fetchPlaylistName(playlistId: String, accessToken: String): String? {
        val url =
            "$API/playlists/$playlistId"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("fields", "name")
                .build()
                .toString()
        return try {
            get(url, accessToken).optString("name").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch playlist name", e)
            null
        }
    }

    private class HttpException(val code: Int) : IOException("HTTP $code")

    /** GET a Web API URL and parse the JSON body. Throws [HttpException] on HTTP errors. */
    private fun get(url: String, accessToken: String): JSONObject {
        val request =
            Request
                .Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $accessToken")
                .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "HTTP ${response.code} for $url")
                throw HttpException(response.code)
            }
            return JSONObject(response.body?.string().orEmpty())
        }
    }

    private companion object {
        const val TAG = "DuelRepository"
        const val API = "https://api.spotify.com/v1"
        const val KEY_PLAYED = "playedSongs"
        const val KEY_GAME = "current_game"
    }
}
