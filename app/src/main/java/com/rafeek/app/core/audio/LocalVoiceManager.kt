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

        val ts = System.currentTimeMillis()
        val m4aFile = File(voiceDir(), "${prefix}_${ts}.m4a")
        return try {
            val mr = createRecorder()
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(m4aFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeRecordingPath = m4aFile.absolutePath
            Result.success(m4aFile.absolutePath)
        } catch (t: Throwable) {
            // Safe fallback for older/OEM audio HALs that reject 44.1kHz AAC
            runCatching { recorder?.release() }
            recorder = null
            runCatching { if (m4aFile.exists()) m4aFile.delete() }
            val fallbackFile = File(voiceDir(), "${prefix}_${ts}.3gp")
            try {
                val fallback = createRecorder()
                fallback.setAudioSource(MediaRecorder.AudioSource.MIC)
                fallback.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                fallback.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                fallback.setOutputFile(fallbackFile.absolutePath)
                fallback.prepare()
                fallback.start()
                recorder = fallback
                activeRecordingPath = fallbackFile.absolutePath
                Result.success(fallbackFile.absolutePath)
            } catch (e: Throwable) {
                runCatching { recorder?.release() }
                recorder = null
                activeRecordingPath = null
                runCatching { if (fallbackFile.exists()) fallbackFile.delete() }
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
