package com.example.musikquiz.data

/** Converts an open.spotify.com track link (or a spotify:track: URI) to a spotify:track: URI. */
fun toSpotifyTrackUri(link: String): String? {
    val trimmed = link.trim()
    return when {
        trimmed.startsWith("spotify:track:") -> trimmed
        // Also handles localized links like open.spotify.com/intl-sv/track/<id>
        trimmed.contains("open.spotify.com/") && trimmed.contains("/track/") ->
            trimmed
                .substringAfter("/track/")
                .substringBefore("?")
                .takeIf { it.isNotBlank() }
                ?.let { "spotify:track:$it" }
        else -> null
    }
}

/** Extracts the playlist ID from an open.spotify.com playlist link or a spotify:playlist: URI. */
fun parsePlaylistId(link: String): String? =
    Regex("playlist[/:]([a-zA-Z0-9]+)").find(link.trim())?.groupValues?.get(1)
