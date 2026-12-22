package com.rafeek.app.core.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class LocalVoiceManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activeRecordingPath: String? = null

    private fun voiceDir(): File {
        return File(context.filesDir, "voice").apply { mkdirs() }
    }

    fun startRecording(prefix: String): Result<String> {
        stopRecording()
        stopPlaying()

        val file = File(voiceDir(), "${prefix}_${System.currentTimeMillis()}.m4a")
        return try {
            val mr = createRecorder()
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeRecordingPath = file.absolutePath
            Result.success(file.absolutePath)
        } catch (t: Throwable) {
            // Safe fallback for older/OEM audio HALs that reject 44.1kHz AAC
            runCatching { recorder?.release() }
            recorder = null
            runCatching { if (file.exists()) file.delete() }
            try {
                val fallback = createRecorder()
                fallback.setAudioSource(MediaRecorder.AudioSource.MIC)
                fallback.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                fallback.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                fallback.setOutputFile(file.absolutePath)
                fallback.prepare()
                fallback.start()
                recorder = fallback
                activeRecordingPath = file.absolutePath
                Result.success(file.absolutePath)
            } catch (e: Throwable) {
                runCatching { recorder?.release() }
                recorder = null
                activeRecordingPath = null
                runCatching { if (file.exists()) file.delete() }
                Result.failure(e)
            }
        }
    }

    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    fun stopRecording(): String? {
        val path = activeRecordingPath
        val mr = recorder
        recorder = null
        activeRecordingPath = null
        if (mr != null) {
            runCatching { mr.stop() }
                .onFailure {
                    // Recording too short or failed: remove empty file safely
                    path?.let { runCatching { File(it).delete() } }
                }
            runCatching { mr.release() }
        }
        return path?.takeIf { File(it).let { f -> f.exists() && f.length() > 0L } }
    }

    fun play(path: String, onComplete: () -> Unit = {}) {
        stopPlaying()
        if (!File(path).exists()) {
            onComplete()
            return
        }
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    stopPlaying()
                    onComplete()
                }
                start()
            }
        }.onFailure {
            stopPlaying()
            onComplete()
        }
    }

    fun stopPlaying() {
        val p = player
        player = null
        if (p != null) {
            runCatching { p.stop() }
            runCatching { p.release() }
        }
    }

    fun deleteAll() {
        stopRecording()
        stopPlaying()
        voiceDir().listFiles()?.forEach { runCatching { it.delete() } }
    }
}
