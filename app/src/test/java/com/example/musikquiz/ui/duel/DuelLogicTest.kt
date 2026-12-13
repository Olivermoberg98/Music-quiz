package com.example.musikquiz.ui.duel

import com.example.musikquiz.data.parsePlaylistId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DuelLogicTest {
    @Test
    fun `playlist id from share link`() {
        assertEquals(
            "3vTOyIODEpC95tQEVt0Q0D",
            parsePlaylistId("https://open.spotify.com/playlist/3vTOyIODEpC95tQEVt0Q0D?si=abc")
        )
    }

    @Test
    fun `playlist id from uri and with whitespace`() {
        assertEquals(
            "37i9dQZF1DXcBWIGoYBM5M",
            parsePlaylistId("  spotify:playlist:37i9dQZF1DXcBWIGoYBM5M ")
        )
    }

    @Test
    fun `non-playlist links are rejected`() {
        assertNull(parsePlaylistId("https://open.spotify.com/track/4hBH0Ss3nTeOP7NnkyePd7"))
        assertNull(parsePlaylistId("hello"))
    }

    @Test
    fun `tied teams share a rank`() {
        val a = Team(1, "A", 5)
        val b = Team(2, "B", 7)
        val c = Team(3, "C", 7)
        val d = Team(4, "D", 1)
        val ranked = rankTeams(listOf(a, b, c, d))
        assertEquals(listOf(b, c, a, d), ranked.map { it.team })
        assertEquals(listOf(1, 1, 3, 4), ranked.map { it.rank })
    }
}
