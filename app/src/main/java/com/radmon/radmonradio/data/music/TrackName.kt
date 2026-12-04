/** Tidies song titles and artists so RadioCult and iTunes can be compared (port of iOS's TrackName). */
package com.radmon.radmonradio.data.music

import java.text.Normalizer
import kotlin.math.abs

/** One search result's title, artist and length in seconds. */
data class SongCredit(val title: String, val artist: String, val length: Double?)

object TrackName {

    // ---- Matching ----

    /** The search result that is the same song, closest to the broadcast length. */
    fun <T> bestMatch(
        candidates: List<T>,
        title: String,
        artist: String,
        duration: Double?,
        credit: (T) -> SongCredit?
    ): T? {
        val wantedTitle = title(title)
        val wantedArtist = primaryArtist(artist)
        if (wantedTitle.isEmpty() || wantedArtist.isEmpty()) return null

        val matches = candidates
            .mapNotNull { candidate -> credit(candidate)?.let { candidate to it } }
            .filter { (_, songCredit) -> isSameSong(songCredit, wantedTitle, wantedArtist) }

        // no broadcast length to compare, take the first
        if (duration == null || duration <= 0) return matches.firstOrNull()?.first

        // seconds between a result's length and the broadcast, unknown lengths go last
        return matches.minByOrNull { (_, songCredit) ->
            songCredit.length?.let { abs(it - duration) } ?: Double.POSITIVE_INFINITY
        }?.first
    }

    // ---- Cleaning names ----

    /** Lead artist and bare title, finds the song better than the full credit. */
    fun searchTerm(title: String, artist: String): String {
        val cleanTitle = title(title)
        if (cleanTitle.isEmpty()) return ""
        return listOf(primaryArtist(artist), cleanTitle).filter { it.isNotEmpty() }.joinToString(" ")
    }

    /** "Song (feat. X) - 2011 Remaster" becomes "song". */
    fun title(raw: String): String {
        var text = folded(raw)
        // drop anything in brackets, e.g. (feat. X) or [Live]
        text = text.replace(BRACKETS, "")
        // drop everything after " - ", e.g. "- 2011 Remaster"
        val dash = text.indexOf(" - ")
        if (dash >= 0) text = text.substring(0, dash)
        // drop a feat. credit without brackets
        text = text.replace(FEAT_TAIL, "")
        return words(text)
    }

    /** "Beyoncé & JAY-Z" becomes "beyonce and jay z". */
    fun artist(raw: String): String = words(folded(raw).replace("&", " and "))

    /** "Kaytranada, H.E.R. feat. X" becomes "kaytranada". */
    fun primaryArtist(raw: String): String {
        // split once at the first , ; & x feat. ft. featuring with vs.
        val lead = folded(raw).split(ARTIST_SEPARATOR, limit = 2).firstOrNull().orEmpty()
        return artist(lead)
    }

    /** Whole words only, so "ash" doesn't match "ashnikko". */
    fun containsWords(needle: String, haystack: String): Boolean =
        needle.isNotEmpty() && " $haystack ".contains(" $needle ")

    // ---- Private helpers ----

    private fun isSameSong(credit: SongCredit, wantedTitle: String, wantedArtist: String): Boolean {
        if (title(credit.title) != wantedTitle) return false
        // either side may leave out collaborators, so one lead artist in the other's credit is enough
        return containsWords(wantedArtist, artist(credit.artist)) ||
            containsWords(primaryArtist(credit.artist), artist(wantedArtist))
    }

    /** Lowercase, no accents, no full-width forms, straight apostrophes. */
    private fun folded(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFKD)
            .replace(COMBINING_MARKS, "")
            .lowercase()
            .replace('’', '\'')

    /** Letters, digits and apostrophes, single spaced; iTunes can't find "don t" without the apostrophe. */
    private fun words(text: String): String =
        text.split(NON_WORD)
            .map { it.trim('\'') }
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    private val BRACKETS = Regex("""\s*[(\[][^)\]]*[)\]]""")
    private val FEAT_TAIL = Regex("""\s+(feat\.?|ft\.?|featuring)\s.*$""")
    private val ARTIST_SEPARATOR = Regex(""",|;|\s&\s|\s+x\s+|\s+(feat\.?|ft\.?|featuring|with|vs\.?)\s+""")
    private val COMBINING_MARKS = Regex("""\p{Mn}+""")
    private val NON_WORD = Regex("""[^\p{L}\p{N}']+""")
}
