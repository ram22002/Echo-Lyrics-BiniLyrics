package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.Extension
import dev.brahmkshatriya.echo.dsl.extension
import dev.brahmkshatriya.echo.models.toFeedPage

/**
 * Echo Wasm entry point for BiniLyrics (Binimum).
 */
@Extension("echo_lyrics_binilyrics")
val echo_lyrics_binilyrics = extension {
    val endpoint by settings.text(
        key = BiniLyricsSource.KEY_ENDPOINT,
        title = "API host",
        default = "",
        summary = "Leave blank to try the three public mirrors in order.",
    )
    val lyricsSettings = LyricsSettings(
        strings = mapOf(BiniLyricsSource.KEY_ENDPOINT to { endpoint.value }),
        booleans = emptyMap(),
        ints = emptyMap(),
    )
    val source: LyricsSource = BiniLyricsSource()

    lyrics {
        forTrack { track, _ ->
            source.search(http, track, lyricsSettings).toFeedPage()
        }
        load { lyrics ->
            val loaded = source.load(http, lyrics, lyricsSettings)
            if (loaded.content == null) throw LyricsException("No lyrics available for this candidate")
            loaded
        }
    }
}
