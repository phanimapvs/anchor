package app.anchor

import app.anchor.detect.RuleSet
import app.anchor.detect.ScreenProbe
import app.anchor.detect.ShortsDetector
import app.anchor.detect.Verdict
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FakeProbe(
    private val ids: Set<String> = emptySet(),
    private val descriptions: List<String> = emptyList(),
    private val texts: Map<String, String> = emptyMap(),
) : ScreenProbe {
    override fun hasVisibleViewId(fullId: String) = fullId in ids
    override fun anyVisibleDescription(match: (String) -> Boolean) = descriptions.any(match)
    override fun textOfViewId(names: List<String>): String? = names.firstNotNullOfOrNull { texts[it] }
}

class DetectorTest {
    private val rules = RuleSet.parse(File("src/main/assets/rules.json").readText())
    private val detector = ShortsDetector(rules, browserPackages = setOf("com.android.chrome", "com.google.android.youtube"))

    @Test fun `bundled rules parse and ids are unique`() {
        assertEquals(rules.allIds.size, rules.allIds.toSet().size)
        assertTrue(rules.apps.all { it.packages.isNotEmpty() })
    }

    @Test fun `youtube shorts player is detected`() {
        val v = detector.detect("com.google.android.youtube", FakeProbe(ids = setOf("com.google.android.youtube:id/reel_player_underlay")))
        assertEquals(Verdict.Shorts("youtube", leaveApp = false), v)
    }

    @Test fun `youtube home feed is clear`() {
        assertEquals(Verdict.Clear, detector.detect("com.google.android.youtube", FakeProbe(ids = setOf("com.google.android.youtube:id/results"))))
    }

    @Test fun `revanced uses its own package prefix`() {
        val v = detector.detect("app.revanced.android.youtube", FakeProbe(ids = setOf("app.revanced.android.youtube:id/reel_watch_player")))
        assertTrue(v is Verdict.Shorts)
    }

    @Test fun `instagram reels detected, feed clear`() {
        assertTrue(detector.detect("com.instagram.android", FakeProbe(ids = setOf("com.instagram.android:id/clips_video_container"))) is Verdict.Shorts)
        assertEquals(Verdict.Clear, detector.detect("com.instagram.android", FakeProbe()))
    }

    @Test fun `facebook matches description prefix case-insensitively`() {
        assertTrue(detector.detect("com.facebook.katana", FakeProbe(descriptions = listOf("reel by Someone"))) is Verdict.Shorts)
        assertEquals(Verdict.Clear, detector.detect("com.facebook.katana", FakeProbe(descriptions = listOf("Reels tab"))))
    }

    @Test fun `whole-app rules leave the app`() {
        assertEquals(Verdict.Shorts("moj", leaveApp = true), detector.detect("in.mohalla.video", FakeProbe()))
    }

    @Test fun `browser shorts url is caught on any subdomain`() {
        val v = detector.detect("com.android.chrome", FakeProbe(texts = mapOf("url_bar" to "m.YouTube.com/shorts/abc123")))
        assertEquals(Verdict.Shorts("browser", leaveApp = false), v)
    }

    @Test fun `browser normal video is clear`() {
        assertEquals(Verdict.Clear, detector.detect("com.android.chrome", FakeProbe(texts = mapOf("url_bar" to "youtube.com/watch?v=abc"))))
        assertEquals(Verdict.Clear, detector.detect("com.android.chrome", FakeProbe()))
    }

    @Test fun `an app with its own rule is never treated as a browser`() {
        assertEquals("youtube", detector.idFor("com.google.android.youtube"))
        assertEquals("browser", detector.idFor("com.android.chrome"))
        assertNull(detector.idFor("com.whatsapp"))
        assertEquals(Verdict.Clear, detector.detect("com.whatsapp", FakeProbe()))
    }
}
