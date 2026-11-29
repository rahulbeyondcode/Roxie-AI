package dev.roxie.chat

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class VoiceTurnServicesTest {
    @Test
    fun `recording goes to STT then transcript goes to AI and the reply goes to TTS`() = runTest {
        val recording = VoiceClip(byteArrayOf(1, 2), WAV_MIME_TYPE)
        val speech = VoiceClip(byteArrayOf(3, 4), "audio/mpeg")
        val progress = mutableListOf<VoiceTurnProgress>()
        val services = VoiceTurnServices(
            speechToText = SpeechToText {
                assertSame(recording, it)
                assertArrayEquals(byteArrayOf(1, 2), it.bytes)
                "  What time is it?  "
            },
            replyService = VoiceReplyService {
                assertEquals("What time is it?", it)
                assertArrayEquals(ByteArray(2), recording.bytes)
                "It's noon."
            },
            textToSpeech = TextToSpeech {
                assertEquals("It's noon.", it)
                speech
            },
        )

        services.run(recording, play = {
            assertSame(speech, it)
            assertArrayEquals(byteArrayOf(3, 4), it.bytes)
        }, onProgress = { progress.add(it) })

        assertEquals(VoiceTurnStep.entries, progress.map { it.step })
        assertEquals("What time is it?", progress.last().transcript)
        assertEquals("It's noon.", progress.last().reply)
        assertArrayEquals(ByteArray(2), speech.bytes)
    }

    @Test
    fun `a blank transcript skips the rest of the turn and clears the recording`() = runTest {
        val recording = VoiceClip(byteArrayOf(1, 2), WAV_MIME_TYPE)
        val services = VoiceTurnServices(
            speechToText = SpeechToText { " " },
            replyService = VoiceReplyService { error("AI should not be called") },
            textToSpeech = TextToSpeech { error("TTS should not be called") },
        )

        val failure = runCatching {
            services.run(recording, play = { error("Nothing should play") }, onProgress = {})
        }.exceptionOrNull()

        assertEquals(NoVoiceTranscript::class.java, failure?.javaClass)
        assertArrayEquals(ByteArray(2), recording.bytes)
    }

    @Test
    fun `cancel during STT clears the recording without calling AI or TTS`() = runTest {
        val recording = VoiceClip(byteArrayOf(1, 2), WAV_MIME_TYPE)
        val transcribing = CompletableDeferred<Unit>()
        val services = VoiceTurnServices(
            speechToText = SpeechToText {
                transcribing.complete(Unit)
                awaitCancellation()
            },
            replyService = VoiceReplyService { error("AI should not be called") },
            textToSpeech = TextToSpeech { error("TTS should not be called") },
        )
        val turn = launch {
            services.run(recording, play = { error("Nothing should play") }, onProgress = {})
        }

        transcribing.await()
        turn.cancelAndJoin()

        assertArrayEquals(ByteArray(2), recording.bytes)
    }

    @Test
    fun `playback failure clears reply audio and leaves the text available`() = runTest {
        val recording = VoiceClip(byteArrayOf(1, 2), WAV_MIME_TYPE)
        val speech = VoiceClip(byteArrayOf(3, 4), WAV_MIME_TYPE)
        val playbackFailure = IOException("Playback failed")
        val services = VoiceTurnServices(
            speechToText = SpeechToText { "Hello" },
            replyService = VoiceReplyService { "Hi there" },
            textToSpeech = TextToSpeech { speech },
        )
        val progress = mutableListOf<VoiceTurnProgress>()

        val failure = runCatching {
            services.run(recording, play = { throw playbackFailure }, onProgress = { progress.add(it) })
        }.exceptionOrNull()

        assertSame(playbackFailure, failure)
        assertEquals("Hi there", progress.last().reply)
        assertArrayEquals(ByteArray(2), speech.bytes)
    }
}
