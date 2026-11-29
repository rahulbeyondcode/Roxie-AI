package dev.roxie.chat

import android.content.Context
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal const val WAV_MIME_TYPE = "audio/wav"

internal class VoiceClip(val bytes: ByteArray, val mimeType: String)

internal fun interface SpeechToText {
    // The audio is valid only for this call. An adapter must finish reading it before returning.
    suspend fun transcribe(recording: VoiceClip): String
}

internal fun interface VoiceReplyService {
    suspend fun reply(transcript: String): String
}

internal fun interface TextToSpeech {
    // Return the encoded audio and transfer ownership of its byte array to the voice turn.
    suspend fun synthesize(reply: String): VoiceClip
}

internal enum class VoiceTurnStep { Transcribing, GettingReply, Synthesizing, Playing }

internal data class VoiceTurnProgress(
    val step: VoiceTurnStep,
    val transcript: String? = null,
    val reply: String? = null,
)

internal class NoVoiceTranscript : IOException()

internal class VoiceTurnServices(
    private val speechToText: SpeechToText,
    private val replyService: VoiceReplyService,
    private val textToSpeech: TextToSpeech,
    val preview: Boolean = false,
) {
    suspend fun run(
        recording: VoiceClip,
        play: suspend (VoiceClip) -> Unit,
        onProgress: (VoiceTurnProgress) -> Unit,
    ) {
        val turn = currentCoroutineContext()
        var progress = VoiceTurnProgress(VoiceTurnStep.Transcribing)
        val transcript = try {
            turn.ensureActive()
            onProgress(progress)
            speechToText.transcribe(recording).trim()
        } finally {
            recording.bytes.fill(0)
        }
        turn.ensureActive()
        if (transcript.isBlank()) throw NoVoiceTranscript()

        progress = progress.copy(step = VoiceTurnStep.GettingReply, transcript = transcript)
        onProgress(progress)
        val reply = replyService.reply(transcript).trim()
        turn.ensureActive()
        if (reply.isBlank()) throw IOException("The reply service returned no text")

        progress = progress.copy(step = VoiceTurnStep.Synthesizing, reply = reply)
        onProgress(progress)
        val speech = textToSpeech.synthesize(reply)
        try {
            turn.ensureActive()
            if (speech.bytes.isEmpty()) throw IOException("Text-to-speech returned no audio")
            onProgress(progress.copy(step = VoiceTurnStep.Playing))
            play(speech)
        } finally {
            speech.bytes.fill(0)
        }
    }
}

internal fun previewVoiceServices(context: Context): VoiceTurnServices {
    val sampleTranscript = "Hello Roxie, this is a voice test."
    val scriptedReply = ScriptedReply.Acknowledged
    val sampleReply = scriptedReply.text.replace("**", "")
    return VoiceTurnServices(
        speechToText = SpeechToText { recording ->
            check(recording.mimeType == WAV_MIME_TYPE && recording.bytes.size > 44)
            delay(250)
            sampleTranscript
        },
        replyService = VoiceReplyService { transcript ->
            check(transcript == sampleTranscript)
            delay(250)
            sampleReply
        },
        textToSpeech = TextToSpeech { reply ->
            check(reply == sampleReply)
            delay(250)
            withContext(Dispatchers.IO) {
                val bytes = context.resources.openRawResource(scriptedReply.audio).use { it.readBytes() }
                VoiceClip(bytes, WAV_MIME_TYPE)
            }
        },
        preview = true,
    )
}
