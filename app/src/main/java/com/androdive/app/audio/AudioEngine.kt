package com.androdive.app.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Handles bidirectional raw PCM audio streaming:
 * - Mic capture at 16 kHz mono 16-bit PCM (for Gemini Live input)
 * - Speaker playback at 24 kHz mono 16-bit PCM (for Gemini Live output)
 */
class AudioEngine(
    private val onMicChunk: (ByteArray) -> Unit
) {
    private val running = AtomicBoolean(false)
    private val muted = AtomicBoolean(false)
    private val playbackQueue = LinkedBlockingQueue<ByteArray>()

    private var recordThread: Thread? = null
    private var playThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var audioTrack: AudioTrack? = null

    var isMuted: Boolean
        get() = muted.get()
        set(value) {
            muted.set(value)
        }

    @SuppressLint("MissingPermission")
    fun start() {
        if (running.getAndSet(true)) return

        startPlayback()
        startRecording()
    }

    @SuppressLint("MissingPermission")
    private fun startRecording() {
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
        audioRecord = record

        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = AcousticEchoCanceler.create(record.audioSessionId)?.apply {
                enabled = true
            }
        }

        record.startRecording()

        recordThread = Thread({
            val buffer = ByteArray(1600) // 50 ms at 16kHz 16-bit mono
            while (running.get()) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0 && !muted.get()) {
                    onMicChunk(buffer.copyOf(read))
                }
            }
        }, "AndrodiveAudioRecord").apply { start() }
    }

    private fun startPlayback() {
        val sampleRate = 24000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        playThread = Thread({
            while (running.get()) {
                val chunk = try {
                    playbackQueue.take()
                } catch (_: InterruptedException) {
                    break
                }
                if (!running.get()) break
                track.write(chunk, 0, chunk.size)
            }
        }, "AndrodiveAudioPlay").apply { start() }
    }

    /**
     * Enqueues a 24 kHz mono 16-bit PCM audio chunk for speaker playback.
     */
    fun enqueueOutputPcm(pcm24k: ByteArray) {
        if (running.get() && pcm24k.isNotEmpty()) {
            playbackQueue.offer(pcm24k)
        }
    }

    /**
     * Immediately flushes queued AI audio output when the user interrupts (barge-in).
     */
    fun clearPlayback() {
        playbackQueue.clear()
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.play()
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        playbackQueue.clear()
        playThread?.interrupt()
        recordThread?.interrupt()
        runCatching { echoCanceler?.release() }
        echoCanceler = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        playThread = null
        recordThread = null
    }
}
