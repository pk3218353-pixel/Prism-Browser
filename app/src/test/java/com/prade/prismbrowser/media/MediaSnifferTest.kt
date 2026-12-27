package com.prade.prismbrowser.media

import com.prade.prismbrowser.model.MediaKind
import com.prade.prismbrowser.model.TrackRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSnifferTest {

    @Test
    fun `when chunked videoplayback url is analyzed then strips range for dedup and sets full range for download`() {
        val chunk1 = "https://rr3.googlevideo.com/videoplayback?itag=137&clen=52428800&mime=video%2Fmp4&range=0-65535&rn=1"
        val chunk2 = "https://rr3.googlevideo.com/videoplayback?itag=137&clen=52428800&mime=video%2Fmp4&range=65536-131071&rn=2"

        val m1 = MediaSniffer.classify(chunk1, source = "network", pageUrl = "https://www.youtube.com/watch?v=test")
        val m2 = MediaSniffer.classify(chunk2, source = "network", pageUrl = "https://www.youtube.com/watch?v=test")

        assertNotNull(m1)
        assertNotNull(m2)
        assertEquals(m1?.dedupKey, m2?.dedupKey)
        assertEquals("1080p", m1?.quality)
        assertEquals(TrackRole.VIDEO_ONLY, m1?.trackRole)
        assertEquals(52428800L, m1?.sizeBytes)
        assertTrue(m1!!.downloadUrl.contains("range=0-52428799"))
        assertTrue(m1.downloadUrl.contains("ratebypass=yes"))
    }

    @Test
    fun `when m3u8 manifest url is classified then returns HLS manifest`() {
        val media = MediaSniffer.classify("https://cdn.example.com/live/master.m3u8?token=abc")
        assertNotNull(media)
        assertEquals(MediaKind.HLS, media?.kind)
        assertEquals("HLS", media?.formatLabel)
        assertEquals(TrackRole.MANIFEST, media?.trackRole)
    }

    @Test
    fun `when media segment ts or m4s is checked then returns null`() {
        assertNull(MediaSniffer.classify("https://cdn.example.com/seg-12.m4s"))
        assertNull(MediaSniffer.classify("https://cdn.example.com/chunk_04.ts", contentTypeHeader = "video/mp2t"))
    }

    @Test
    fun `when audio itag 140 is classified then marks role as AUDIO`() {
        val audioUrl = "https://rr1.googlevideo.com/videoplayback?itag=140&clen=3145728&mime=audio%2Fmp4&range=0-1000"
        val media = MediaSniffer.classify(audioUrl)
        assertNotNull(media)
        assertEquals(MediaKind.AUDIO, media?.kind)
        assertEquals("128k AAC", media?.quality)
        assertEquals(TrackRole.AUDIO, media?.trackRole)
    }

    @Test
    fun `when hls master playlist has multiple variants then extracts sorted resolutions and expected sizes`() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
            360p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=4000000,RESOLUTION=1920x1080,FRAME-RATE=60
            1080p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720
            720p/index.m3u8
        """.trimIndent()

        val variants = MediaSniffer.parseHlsMasterVariants(
            playlistText = master,
            baseUrl = "https://cdn.example.com/videos/master.m3u8",
            durationSec = 100,
        )

        assertEquals(3, variants.size)
        assertEquals("1080p60", variants[0].label)
        assertEquals("https://cdn.example.com/videos/1080p/index.m3u8", variants[0].url)
        assertEquals(50_000_000L, variants[0].estimatedSizeBytes)
        assertEquals("720p", variants[1].label)
        assertEquals(25_000_000L, variants[1].estimatedSizeBytes)
        assertEquals("360p", variants[2].label)
    }

    @Test
    fun `when hls media playlist has extinf tags then computes total duration`() {
        val mediaPlaylist = """
            #EXTM3U
            #EXTINF:4.000,
            seg0.ts
            #EXTINF:6.500,
            seg1.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        assertEquals(11, MediaSniffer.computeHlsPlaylistDurationSec(mediaPlaylist))
        assertEquals("~1.0 MB", MediaSniffer.formatExpectedSize(1024L * 1024L, approximate = true))
        assertEquals("1.0 MB", MediaSniffer.formatExpectedSize(1024L * 1024L, approximate = false))
    }
}
