plugins {
    id("dev.brahmkshatriya.echo.wasm") version "1.1.1"
}

echoExtensionRepo {
    packageId = "dev.brahmkshatriya.echo.extension.echo_lyrics_binilyrics"
    version = "1.1.2"
    versionCode = 3
    minEchoVersion = "0.1.0"
    author("ram22002", "https://github.com/ram22002")
    repoUrl = "https://github.com/ram22002/Echo-Lyrics-BiniLyrics"
    license = "GPL-3.0"

    extension("echo_lyrics_binilyrics") {
        name = "BiniLyrics (Binimum)"
        description = "BiniLyrics / LyricsPlus TTML with syllable timing."
        icon = "icon.png"
        tags("lyrics")

        permissions {
            http("lyricsplus.binimum.org", "lyricsplus.prjktla.my.id", "lyricsplus.prjktla.workers.dev")
        }
    }
}
