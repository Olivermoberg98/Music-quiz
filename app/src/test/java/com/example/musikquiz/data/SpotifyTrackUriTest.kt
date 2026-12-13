package com.example.musikquiz.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyTrackUriTest {
    @Test
    fun `plain track link`() {
        assertEquals(
            "spotify:track:4hBH0Ss3nTeOP7NnkyePd7",
            toSpotifyTrackUri("https://open.spotify.com/track/4hBH0Ss3nTeOP7NnkyePd7")
        )
    }

    @Test
    fun `track link with share query`() {
        assertEquals(
            "spotify:track:4hBH0Ss3nTeOP7NnkyePd7",
            toSpotifyTrackUri("https://open.spotify.com/track/4hBH0Ss3nTeOP7NnkyePd7?si=abc123")
        )
    }

    @Test
    fun `localized track link`() {
        assertEquals(
            "spotify:track:4hBH0Ss3nTeOP7NnkyePd7",
            toSpotifyTrackUri("https://open.spotify.com/intl-sv/track/4hBH0Ss3nTeOP7NnkyePd7")
        )
    }

    @Test
    fun `scanned text with surrounding whitespace`() {
        assertEquals(
            "spotify:track:4hBH0Ss3nTeOP7NnkyePd7",
            toSpotifyTrackUri(" https://open.spotify.com/track/4hBH0Ss3nTeOP7NnkyePd7\n")
        )
    }

    @Test
    fun `spotify uri is returned unchanged`() {
        assertEquals("spotify:track:abc", toSpotifyTrackUri("spotify:track:abc"))
    }

    @Test
    fun `non-track links are rejected`() {
        assertNull(toSpotifyTrackUri("https://open.spotify.com/playlist/3vTOyIODEpC95tQEVt0Q0D"))
        assertNull(toSpotifyTrackUri("https://open.spotify.com/track/"))
        assertNull(toSpotifyTrackUri("not a link"))
    }
}
