package com.piboh.why1time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolTest {
    @Test
    fun parsesHelloLine() {
        val hello = Protocol.parseHello("HELLO 1 0.1.0")
        assertEquals(Protocol.Hello(1, "0.1.0"), hello)
    }

    @Test
    fun rejectsMalformedHello() {
        assertNull(Protocol.parseHello("HELLO"))
        assertNull(Protocol.parseHello("HELLO abc 0.1.0"))
        assertNull(Protocol.parseHello("PONG 1 0.1.0"))
    }

    @Test
    fun parsesEventsOnlyFromEventLines() {
        assertEquals("RECENTS_LONG_PRESS", Protocol.parseEvent("EVENT RECENTS_LONG_PRESS"))
        assertEquals("SCREEN_OFF", Protocol.parseEvent("EVENT SCREEN_OFF"))
        assertNull(Protocol.parseEvent("PONG"))
    }

    @Test
    fun buildsCommandsWithStableTokensAndScale() {
        assertEquals("START_VIDEO auto 1.00", Protocol.startVideoCommand(Protocol.AudioSource.AUTO, 1f))
        assertEquals("START_AUDIO auto", Protocol.startAudioCommand(Protocol.AudioSource.AUTO))
        assertEquals("START_VIDEO system 1.00", Protocol.startVideoCommand(Protocol.AudioSource.SYSTEM, 1f))
        assertEquals("START_VIDEO call 0.50", Protocol.startVideoCommand(Protocol.AudioSource.CALL, 0.5f))
        assertEquals("START_VIDEO mic 0.25", Protocol.startVideoCommand(Protocol.AudioSource.MIC, 0.01f))
        assertEquals("START_AUDIO call", Protocol.startAudioCommand(Protocol.AudioSource.CALL))
    }

    @Test
    fun mapsUnknownSourceToAuto() {
        assertEquals(Protocol.AudioSource.AUTO, Protocol.AudioSource.fromToken("other"))
        assertEquals(Protocol.AudioSource.AUTO, Protocol.AudioSource.fromToken(null))
        assertEquals(Protocol.AudioSource.AUTO, Protocol.AudioSource.fromToken("auto"))
        assertEquals(Protocol.AudioSource.MIC, Protocol.AudioSource.fromToken("mic"))
    }

    @Test
    fun buildsMediaFileNames() {
        val name = Protocol.mediaFileName("png", 1_700_000_000_000L)
        assertTrue(name.matches(Regex("^Why1Time_\\d{8}_\\d{6}\\.png$")))
        assertTrue(Protocol.mediaFileName("mp4", 0L).endsWith(".mp4"))
    }
}
