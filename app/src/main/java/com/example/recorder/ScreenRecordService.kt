package com.example.recorder

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecorderState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val currentFilePath: String? = null,
    val activeResolution: String = "1080p",
    val activeFps: Int = 60,
    val activeAudioMode: String = "NO_AUDIO",
    val errorMessage: String? = null,
    val lastSavedMessage: String? = null
)

object ScreenRecordBus {
    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    internal fun update(transform: (RecorderState) -> RecorderState) {
        _state.update(transform)
    }

    fun clearMessages() {
        _state.update { it.copy(errorMessage = null, lastSavedMessage = null) }
    }
}

class ScreenRecordService : Service() {
    companion object {
        const val CHANNEL_ID = "lush_screen_record"
        const val NOTIF_ID = 7401
        const val ACTION_START = "com.example.recorder.START"
        const val ACTION_PAUSE = "com.example.recorder.PAUSE"
        const val ACTION_RESUME = "com.example.recorder.RESUME"
        const val ACTION_STOP = "com.example.recorder.STOP"

        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "result_data"
        const val EXTRA_RESOLUTION = "resolution"
        const val EXTRA_FPS = "fps"
        const val EXTRA_AUDIO_MODE = "audio_mode"
        const val EXTRA_BITRATE_MBPS = "bitrate_mbps"

        fun recordingsDir(context: Context): File = File(context.filesDir, "recordings").apply { mkdirs() }
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var isPaused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecordingFromIntent(intent)
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_STOP -> stopRecordingAndSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingFromIntent(intent: Intent) {
        createNotificationChannel()
        val notif = buildNotification("Recording active…")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIF_ID, notif)
        }

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_DATA)
        }
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            ScreenRecordBus.update { it.copy(errorMessage = "Screen capture permission was not granted.") }
            stopSelf()
            return
        }

        val resLabel = intent.getStringExtra(EXTRA_RESOLUTION) ?: "1080p"
        val fps = intent.getIntExtra(EXTRA_FPS, 60).coerceIn(24, 60)
        val audioMode = intent.getStringExtra(EXTRA_AUDIO_MODE) ?: "NO_AUDIO"
        val bitrateMbps = intent.getIntExtra(EXTRA_BITRATE_MBPS, 8).coerceIn(2, 24)

        val (width, height) = when (resLabel) {
            "720p" -> 720 to 1280
            "1440p" -> 1080 to 1920 // Safe hardware H.264 bound on most phones
            else -> 1080 to 1920
        }
        val densityDpi = resources.displayMetrics.densityDpi

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(recordingsDir(this), "LUSH_$stamp.mp4")
        outputFile = file

        try {
            val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, resultData)
                ?: throw IllegalStateException("Could not create MediaProjection session.")
            mediaProjection = projection
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopRecordingAndSelf()
                }
            }, null)

            val useMic = audioMode == "MIC_ONLY" || audioMode == "MIC_AND_INTERNAL"
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                if (useMic) {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                }
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(file.absolutePath)
                setVideoSize(width, height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (useMic) {
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(128_000)
                    setAudioSamplingRate(44_100)
                }
                setVideoEncodingBitRate(bitrateMbps * 1_000_000)
                setVideoFrameRate(fps)
                prepare()
            }
            mediaRecorder = recorder

            virtualDisplay = projection.createVirtualDisplay(
                "LushRecorderDisplay",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null
            )
            recorder.start()
            isPaused = false
            ScreenRecordBus.update {
                RecorderState(
                    isRecording = true,
                    isPaused = false,
                    elapsedSeconds = 0L,
                    currentFilePath = file.absolutePath,
                    activeResolution = resLabel,
                    activeFps = fps,
                    activeAudioMode = audioMode
                )
            }
            startTimer()
        } catch (ex: Exception) {
            releaseResources()
            file.delete()
            ScreenRecordBus.update {
                it.copy(
                    isRecording = false,
                    isPaused = false,
                    errorMessage = "Recorder error: ${ex.localizedMessage ?: "Hardware encoder unavailable"}"
                )
            }
            stopSelf()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (!isPaused) {
                    ScreenRecordBus.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                }
            }
        }
    }

    private fun pauseRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { mediaRecorder?.pause() }
            isPaused = true
            ScreenRecordBus.update { it.copy(isPaused = true) }
        }
    }

    private fun resumeRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { mediaRecorder?.resume() }
            isPaused = false
            ScreenRecordBus.update { it.copy(isPaused = false) }
        }
    }

    private fun stopRecordingAndSelf() {
        timerJob?.cancel()
        val file = outputFile
        val savedName = file?.name
        val savedExists = file?.exists() == true && (file?.length() ?: 0L) > 0L
        runCatching { mediaRecorder?.stop() }
        releaseResources()
        var galleryMessage: String? = null
        if (savedExists && file != null) {
            val savedUri = com.example.domain.LushMediaStore.saveVideoToGallery(this, file)
            galleryMessage = if (savedUri != null) {
                "RECORDING SAVED! Location: Movies/LUSH LAUNCHER ($savedName)"
            } else {
                "Saved internally: $savedName"
            }
        }
        ScreenRecordBus.update {
            it.copy(
                isRecording = false,
                isPaused = false,
                elapsedSeconds = 0L,
                lastSavedMessage = galleryMessage
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseResources() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.record_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.record_notification_channel_desc)
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lush_icon_src)
            .setContentTitle(getString(R.string.record_notification_title))
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        releaseResources()
        super.onDestroy()
    }
}
