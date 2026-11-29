package dev.roxie.chat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer

private const val SAMPLE_RATE = 16_000
private const val MAX_RECORDING_SECONDS = 90
private const val MAX_RECORDING_SAMPLES = SAMPLE_RATE * MAX_RECORDING_SECONDS
private const val MODEL_ASSET = "vosk-model-small-en-us-0.15"

internal class VoiceRecordingLimit : IOException()

internal class VoiceAudio(private val context: Context) {
    suspend fun record(finishRequested: () -> Boolean): ShortArray = withContext(Dispatchers.IO) {
        recordingLock.withLock {
            if (finishRequested()) return@withLock ShortArray(0)
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException("Microphone permission is missing")
            }
            val channel = AudioFormat.CHANNEL_IN_MONO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, encoding)
            if (bufferSize <= 0) throw IOException("Microphone audio format is unavailable")
            val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, channel, encoding, bufferSize)
            try {
                check(recorder.state == AudioRecord.STATE_INITIALIZED)
                recorder.startRecording()
                check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                readSamples(recorder, finishRequested)
            } finally {
                try {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
                } finally {
                    recorder.release()
                }
            }
        }
    }

    private suspend fun readSamples(recorder: AudioRecord, finishRequested: () -> Boolean): ShortArray {
        val samples = ShortArray(MAX_RECORDING_SAMPLES)
        try {
            val deadline = SystemClock.elapsedRealtime() + MAX_RECORDING_SECONDS * 1_000L
            var length = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val finishing = finishRequested()
                if (length == samples.size || SystemClock.elapsedRealtime() >= deadline) throw VoiceRecordingLimit()
                val read = recorder.read(samples, length, minOf(2_048, samples.size - length), AudioRecord.READ_NON_BLOCKING)
                if (read < 0) throw IOException("Microphone read failed ($read)")
                length += read
                if (finishing) return samples.copyOf(length)
                if (read == 0) delay(20)
            }
        } finally {
            samples.fill(0)
        }
    }

    fun encodeRecording(samples: ShortArray): VoiceClip =
        try {
            VoiceClip(encodeWave(samples), WAV_MIME_TYPE)
        } finally {
            samples.fill(0)
        }

    suspend fun play(clip: VoiceClip) {
        MemoryAudioSource(clip.bytes).use { source ->
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(speechAttributes)
                player.setDataSource(source)
                awaitPlayback(player, prepare = true)
            } finally {
                player.release()
            }
        }
    }

    suspend fun transcribe(samples: ShortArray): String = withContext(Dispatchers.IO) {
        if (samples.size < SAMPLE_RATE / 4) return@withContext ""
        val modelDir = modelLock.withLock { installModel() }
        val segments = mutableListOf<String>()
        Model(modelDir.path).use { model ->
            Recognizer(model, SAMPLE_RATE.toFloat()).use { recognizer ->
                val frame = ShortArray(4_000)
                for (offset in samples.indices step frame.size) {
                    ensureActive()
                    val length = minOf(frame.size, samples.size - offset)
                    samples.copyInto(frame, endIndex = offset + length, startIndex = offset)
                    if (recognizer.acceptWaveForm(frame, length)) segments += JSONObject(recognizer.result).getString("text")
                }
                segments += JSONObject(recognizer.finalResult).getString("text")
            }
        }
        segments.filter { it.isNotBlank() }.joinToString(" ")
    }

    private suspend fun installModel(): File {
        val directory = File(context.noBackupFilesDir, MODEL_ASSET)
        if (directory.isDirectory) return directory
        val staging = File(directory.parentFile, "$MODEL_ASSET.staging")
        try {
            copyAsset(MODEL_ASSET, staging)
            if (!staging.renameTo(directory)) throw IOException("Could not install the speech model")
            return directory
        } finally {
            staging.deleteRecursively()
        }
    }

    private suspend fun copyAsset(path: String, target: File) {
        currentCoroutineContext().ensureActive()
        val children = context.assets.list(path).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(path).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        } else {
            if (!target.isDirectory && !target.mkdir()) throw IOException("Could not create ${target.name}")
            for (child in children) copyAsset("$path/$child", File(target, child))
        }
    }

    suspend fun speak(reply: ScriptedReply) {
        val player = MediaPlayer.create(context, reply.audio, speechAttributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
            ?: throw IOException("Could not open scripted reply audio")
        try {
            awaitPlayback(player)
        } finally {
            player.release()
        }
    }

    private suspend fun awaitPlayback(player: MediaPlayer, prepare: Boolean = false) =
        suspendCancellableCoroutine { playback ->
            player.setOnCompletionListener {
                if (playback.isActive) playback.resume(Unit)
            }
            player.setOnErrorListener { _, error, detail ->
                if (playback.isActive) {
                    playback.resumeWithException(IOException("Audio playback failed ($error, $detail)"))
                }
                true
            }
            if (prepare) {
                player.setOnPreparedListener {
                    if (playback.isActive) {
                        try {
                            it.start()
                        } catch (error: IllegalStateException) {
                            playback.resumeWithException(error)
                        }
                    }
                }
                player.prepareAsync()
            } else {
                player.start()
            }
        }

    private companion object {
        val recordingLock = Mutex()
        val modelLock = Mutex()
        val speechAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}

private fun encodeWave(samples: ShortArray): ByteArray =
    ByteBuffer.allocate(44 + samples.size * Short.SIZE_BYTES)
        .order(ByteOrder.LITTLE_ENDIAN)
        .apply {
            // WAVE stores the recorder's mono 16-bit PCM as little-endian samples.
            val audioBytes = samples.size * Short.SIZE_BYTES
            put("RIFF".toByteArray())
            putInt(36 + audioBytes)
            put("WAVEfmt ".toByteArray())
            putInt(16) // Size of the PCM format block.
            putShort(1) // PCM format.
            putShort(1) // Mono.
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * Short.SIZE_BYTES)
            putShort(Short.SIZE_BYTES.toShort())
            putShort(Short.SIZE_BITS.toShort())
            put("data".toByteArray())
            putInt(audioBytes)
            asShortBuffer().put(samples)
        }.array()

private class MemoryAudioSource(private val bytes: ByteArray) : MediaDataSource() {
    override fun getSize(): Long = bytes.size.toLong()

    @Synchronized
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (size == 0) return 0
        if (position >= bytes.size) return -1
        val start = position.toInt()
        val length = minOf(size, bytes.size - start)
        bytes.copyInto(buffer, offset, start, start + length)
        return length
    }

    @Synchronized
    override fun close() {
        bytes.fill(0)
    }
}
