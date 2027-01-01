package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.models.Capability
import dev.brahmkshatriya.echo.testing.EchoTestConfig
import dev.brahmkshatriya.echo.testing.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ExtensionTest {
    private fun EchoTestConfig.configure() {
        id = "echo_lyrics_binilyrics"
        packageId = "dev.brahmkshatriya.echo.extension.echo_lyrics_binilyrics"
        name = "BiniLyrics (Binimum)"
        version = "1.1.0"
        permissions { http("lyricsplus.binimum.org", "lyricsplus.prjktla.my.id", "lyricsplus.prjktla.workers.dev") }
    }

    @Test
    fun registersLyricsCapabilities() = runTest(timeout = 30.seconds) {
        echo_lyrics_binilyrics.test(start = true, configure = { configure() }) {
            assertTrue(Capability.LyricsForTrack in extension.capabilities)
            assertTrue(Capability.LyricsLoad in extension.capabilities)
        }
    }
}
