package com.radmon.radmonradio.data.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackNameTest {
    @Test fun cleansTitle() {
        assertEquals("song", TrackName.title("Song (feat. X) - 2011 Remaster"))
        assertEquals("don't stop", TrackName.title("Don’t Stop ft. Someone"))
    }

    @Test fun cleansArtist() {
        assertEquals("beyonce and jay z", TrackName.artist("Beyoncé & JAY-Z"))
        assertEquals("kaytranada", TrackName.primaryArtist("Kaytranada, H.E.R. feat. X"))
        assertEquals("fred again", TrackName.primaryArtist("Fred again.. x Skrillex"))
    }

    @Test fun searchTerm() {
        assertEquals("kaytranada intimidated", TrackName.searchTerm("Intimidated (feat. H.E.R.)", "Kaytranada, H.E.R."))
    }

    @Test fun picksSameSongClosestToBroadcastLength() {
        val results = listOf(
            SongCredit("Other Song", "Kaytranada", 200.0),
            SongCredit("Intimidated", "KAYTRANADA & H.E.R.", 300.0),
            SongCredit("Intimidated (Remix)", "KAYTRANADA", 215.0)
        )
        val match = TrackName.bestMatch(results, "Intimidated", "Kaytranada", 214.0) { it }
        assertEquals(results[2], match)
    }

    @Test fun wholeWordsOnly() {
        val results = listOf(SongCredit("Hi", "Ashnikko", null))
        assertNull(TrackName.bestMatch(results, "Hi", "Ash", null) { it })
    }
}
