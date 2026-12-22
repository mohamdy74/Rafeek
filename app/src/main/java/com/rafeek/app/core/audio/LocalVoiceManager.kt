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

    fun startRecording(prefix: String): Result<String> = runCatching {
        stopRecording()
        val file = File(voiceDir(), "${prefix}_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(22_050)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        activeRecordingPath = file.absolutePath
        file.absolutePath
    }

    fun stopRecording(): String? {
        val path = activeRecordingPath
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        activeRecordingPath = null
        return path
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
            onComplete()
        }
    }

    fun stopPlaying() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun deleteAll() {
        stopRecording()
        stopPlaying()
        voiceDir().listFiles()?.forEach { it.delete() }
    }
}
