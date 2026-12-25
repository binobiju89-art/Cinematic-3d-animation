package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.MusicLoopPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "StudioAudioEngine"

class StudioAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)

    private var tts: TextToSpeech? = null
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var currentRecordingFile: File? = null
    private var recordingStartMs: Long = 0L

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { _isSpeaking.value = true }
                    override fun onDone(utteranceId: String?) { _isSpeaking.value = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { _isSpeaking.value = false }
                })
                _ttsReady.value = true
            } else {
                Log.w(TAG, "TextToSpeech init failed with status=$status")
            }
        }
    }

    fun speak(text: String, locale: Locale, pitch: Float, speechRate: Float): Boolean {
        val engine = tts ?: return false
        if (!_ttsReady.value || text.isBlank()) return false
        stopAllPlayback()
        engine.language = locale
        engine.setPitch(pitch.coerceIn(0.6f, 1.8f))
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        val id = "vo_${UUID.randomUUID().toString().take(6)}"
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (result == TextToSpeech.SUCCESS) {
            _isSpeaking.value = true
            return true
        }
        return false
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startRecording(): Result<File> {
        return runCatching {
            stopAllPlayback()
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            currentRecordingFile = file
            recordingStartMs = System.currentTimeMillis()
            _isRecording.value = true
            file
        }.onFailure {
            Log.e(TAG, "Failed to start MediaRecorder", it)
            releaseRecorder()
        }
    }

    fun stopRecording(): Pair<File, Long>? {
        val file = currentRecordingFile ?: return null
        val elapsed = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(500L)
        return try {
            mediaRecorder?.stop()
            file to elapsed
        } catch (e: Exception) {
            Log.e(TAG, "MediaRecorder stop error", e)
            null
        } finally {
            releaseRecorder()
        }
    }

    private fun releaseRecorder() {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        currentRecordingFile = null
        _isRecording.value = false
    }

    fun playAudioPath(id: String, pathOrUri: String, volume: Float = 1f) {
        stopAllPlayback()
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                player.setDataSource(context, Uri.parse(pathOrUri))
            } else {
                player.setDataSource(pathOrUri)
            }
            player.setVolume(volume, volume)
            player.setOnPreparedListener {
                it.start()
                _playingId.value = id
            }
            player.setOnCompletionListener { stopMediaPlayer() }
            player.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                stopMediaPlayer()
                true
            }
            mediaPlayer = player
            player.prepareAsync()
        }.onFailure {
            Log.e(TAG, "Unable to play audio: $pathOrUri", it)
            stopMediaPlayer()
        }
    }

    fun playSynthPreset(preset: MusicLoopPreset, volume: Float = 0.65f) {
        if (_playingId.value == preset.id) {
            stopSynth()
            return
        }
        stopAllPlayback()
        _playingId.value = preset.id
        synthJob = scope.launch {
            val sampleRate = 22050
            val chunkSamples = sampleRate / 4
            val buffer = ShortArray(chunkSamples)
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            val beatSec = 60.0 / preset.bpm.coerceIn(60, 160)
            var t = 0.0
            val maxSec = 8.0
            runCatching {
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                while (isActive && t < maxSec) {
                    for (i in buffer.indices) {
                        val time = t + i.toDouble() / sampleRate
                        val beatPos = (time % beatSec) / beatSec
                        val env = when (preset.pattern) {
                            "pad" -> 0.45 + 0.35 * sin(2.0 * PI * 0.25 * time)
                            "arp" -> (1.0 - beatPos).coerceAtLeast(0.15)
                            "drive" -> if (beatPos < 0.25) 0.95 else 0.35
                            else -> 0.65 - 0.3 * beatPos
                        }
                        val stepIndex = (time / beatSec).toInt() % 4
                        val freq = when (stepIndex) {
                            0 -> preset.baseFreqHz.toDouble()
                            1 -> preset.accentFreqHz.toDouble()
                            2 -> preset.baseFreqHz.toDouble() * 1.25
                            else -> preset.accentFreqHz.toDouble() * 1.125
                        }
                        val sample = (
                            0.55 * sin(2.0 * PI * freq * time) +
                                0.25 * sin(2.0 * PI * (freq * 0.5) * time) +
                                0.15 * sin(2.0 * PI * (freq * 2.0) * time)
                            ) * env * 0.4
                        buffer[i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                    t += chunkSamples.toDouble() / sampleRate
                }
            }.onFailure {
                Log.w(TAG, "Synth loop error", it)
            }
            stopSynth()
        }
    }

    private fun stopMediaPlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        if (_playingId.value?.startsWith("m") != true) {
            _playingId.value = null
        }
    }

    private fun stopSynth() {
        synthJob?.cancel()
        synthJob = null
        runCatching { audioTrack?.pause() }
        runCatching { audioTrack?.flush() }
        runCatching { audioTrack?.release() }
        audioTrack = null
        _playingId.value = null
    }

    fun stopAllPlayback() {
        stopSpeaking()
        stopMediaPlayer()
        stopSynth()
    }

    fun release() {
        stopAllPlayback()
        releaseRecorder()
        tts?.shutdown()
        tts = null
    }
}
