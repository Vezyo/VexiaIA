package fr.vexia.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat

class VoiceService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var restarting = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sendError("La reconnaissance vocale n’est pas disponible sur ce téléphone.")
            stopSelf()
            return
        }
        listening = true
        createRecognizer()
        startRecognition()
    }

    private fun createRecognizer() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) { }
                override fun onBeginningOfSpeech() { }
                override fun onRmsChanged(rmsdB: Float) { }
                override fun onBufferReceived(buffer: ByteArray?) { }
                override fun onEndOf שאSpeech() { }
                override fun onError(error: Int) { scheduleRestart() }
                override fun onResults(results: android.os.Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        sendBroadcast(Intent(ACTION_TRANSCRIPT).setPackage(packageName).putExtra(EXTRA_TRANSCRIPT, text))
                    }
                    scheduleRestart()
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) { }
                override fun onEvent(eventType: Int, params: android.os.Bundle?) { }
            })
        }
    }

    private fun startRecognition() {
        if (!listening || restarting) return
        if (recognizer == null) createRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
        }
        try { recognizer?.startListening(intent) } catch (_: Exception) { scheduleRestart() }
    }

    private fun scheduleRestart() {
        if (!listening || restarting) return
        restarting = true
        handler.postDelayed({
            restarting = false
            if (listening) {
                try { recognizer?.cancel() } catch (_: Exception) { }
                startRecognition()
            }
        }, 450)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) { }
        recognizer = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Écoute Vexia", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Indique quand Vexia écoute le mot de réveil."
            })
        }
    }

    private fun buildNotification(): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setContentTitle("Vexia écoute")
        .setContentText("Dis « Vexia » pour lui parler. Touche Arrêter pour couper le microphone.")
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .addAction(android.R.drawable.ic_media_pause, "Arrêter", android.app.PendingIntent.getService(
            this, 1, Intent(this, StopVoiceService::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) android.app.PendingIntent.FLAG_IMMUTABLE else 0
        ))
        .build()

    private fun sendError(message: String) {
        sendBroadcast(Intent(ACTION_ERROR).setPackage(packageName).putExtra(EXTRA_ERROR, message))
    }

    companion object {
        const val ACTION_TRANSCRIPT = "fr.vexia.app.TRANSCRIPT"
        const val ACTION_ERROR = "fr.vexia.app.ERROR"
        const val EXTRA_TRANSCRIPT = "transcript"
        const val EXTRA_ERROR = "error"
        private const val CHANNEL_ID = "vexia_voice"
        private const val NOTIFICATION_ID = 17
    }
}

class StopVoiceService : android.app.IntentService("VexiaStopVoice") {
    override fun onHandleIntent(intent: Intent?) {
        stopService(Intent(this, VoiceService::class.java))
        getSharedPreferences("vexia", MODE_PRIVATE).edit().putBoolean("wake_enabled", false).apply()
    }
}
