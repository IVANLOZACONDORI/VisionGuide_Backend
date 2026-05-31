package com.example.visionguide.voice

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.ArrayDeque
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Gestor profesional de voz para un asistente visual.
 *
 * Objetivo:
 * - Evitar que dos frases se monten una encima de otra.
 * - Respetar el final de cada frase antes de iniciar la siguiente.
 * - Permitir alertas urgentes de seguridad sin solapamiento de audio.
 */
class VoiceManager(context: Context) : TextToSpeech.OnInitListener {

    private data class SpeechItem(
        val id: String,
        val text: String,
        val urgent: Boolean,
        val createdAt: Long
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val speechQueue = ArrayDeque<SpeechItem>()
    private val speaking = AtomicBoolean(false)

    private var tts: TextToSpeech = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var currentUtteranceId: String? = null
    private var lastSpokenText = ""
    private var lastSpokenTime = 0L

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("es", "ES")
            tts.setSpeechRate(0.88f)
            tts.setPitch(1.0f)

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    speaking.set(true)
                }

                override fun onDone(utteranceId: String?) {
                    finishCurrentUtterance(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finishCurrentUtterance(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finishCurrentUtterance(utteranceId)
                }
            })

            ready = true
            mainHandler.post { speakNextIfIdle() }
        }
    }

    fun isSpeakingNow(): Boolean = speaking.get() || tts.isSpeaking

    fun hasPendingSpeech(): Boolean = synchronized(speechQueue) { speechQueue.isNotEmpty() }

    /**
     * Voz normal. Si otra frase está sonando, esta queda en cola.
     * El parámetro force ahora significa: "debe hablarse sí o sí",
     * pero sin cortar ni solapar la frase actual.
     */
    fun speak(text: String, force: Boolean = false): Boolean {
        val clean = normalize(text)
        if (clean.isBlank()) return false

        val now = SystemClock.elapsedRealtime()
        if (!force && isDuplicated(clean, now)) return false

        synchronized(speechQueue) {
            if (!force && speechQueue.any { it.text == clean }) return false

            // Evita que avisos no urgentes formen una cola enorme mientras el usuario camina.
            if (!force && speechQueue.size >= 3) return false

            speechQueue.addLast(
                SpeechItem(
                    id = newUtteranceId(),
                    text = clean,
                    urgent = false,
                    createdAt = now
                )
            )
        }

        lastSpokenText = clean
        lastSpokenTime = now
        mainHandler.post { speakNextIfIdle() }
        return true
    }

    /**
     * Voz urgente para seguridad: ALTO, peligro, llamada de emergencia.
     * Limpia mensajes pendientes e interrumpe la frase actual solo cuando es necesario.
     * Nunca solapa dos audios; detiene y luego reproduce la alerta.
     */
    fun speakUrgent(text: String): Boolean {
        val clean = normalize(text)
        if (clean.isBlank()) return false

        val item = SpeechItem(
            id = newUtteranceId(),
            text = clean,
            urgent = true,
            createdAt = SystemClock.elapsedRealtime()
        )

        synchronized(speechQueue) {
            speechQueue.clear()
            speechQueue.addFirst(item)
        }

        if (isSpeakingNow()) {
            tts.stop()
            speaking.set(false)
            currentUtteranceId = null
            mainHandler.postDelayed({ speakNextIfIdle() }, 180L)
        } else {
            mainHandler.post { speakNextIfIdle() }
        }

        return true
    }

    fun stopSpeaking() {
        synchronized(speechQueue) { speechQueue.clear() }
        currentUtteranceId = null
        tts.stop()
        speaking.set(false)
    }

    fun shutdown() {
        synchronized(speechQueue) { speechQueue.clear() }
        mainHandler.removeCallbacksAndMessages(null)
        tts.stop()
        tts.shutdown()
        speaking.set(false)
        ready = false
    }

    private fun speakNextIfIdle() {
        if (!ready || speaking.get() || tts.isSpeaking) return

        val item = synchronized(speechQueue) {
            speechQueue.pollFirst()
        } ?: return

        currentUtteranceId = item.id
        speaking.set(true)

        val bundle = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        tts.speak(item.text, TextToSpeech.QUEUE_FLUSH, bundle, item.id)
    }

    private fun finishCurrentUtterance(utteranceId: String?) {
        if (utteranceId == null || utteranceId == currentUtteranceId) {
            currentUtteranceId = null
            speaking.set(false)
            // Pequeña pausa para que la voz suene natural y no parezca pegada.
            mainHandler.postDelayed({ speakNextIfIdle() }, 260L)
        }
    }

    private fun normalize(text: String): String {
        return text
            .replace("\\s+".toRegex(), " ")
            .replace("..", ".")
            .trim()
            .take(420)
    }

    private fun isDuplicated(clean: String, now: Long): Boolean {
        return clean == lastSpokenText && now - lastSpokenTime < 6500L
    }

    private fun newUtteranceId(): String = "utt_${SystemClock.elapsedRealtime()}_${UUID.randomUUID()}"
}
