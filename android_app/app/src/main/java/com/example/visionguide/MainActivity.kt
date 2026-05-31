package com.example.visionguide

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.widget.Button
import android.provider.MediaStore
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.visionguide.ai.AiAssistResponse
import com.example.visionguide.ai.VisionAssistantApi
import com.example.visionguide.ai.VisionAssistantManager
import com.example.visionguide.ai.VisionAssistantRemoteRepository
import com.example.visionguide.ai.VisionQueryType
import com.example.visionguide.core.CommandRouter
import com.example.visionguide.core.DetectionOrchestrator
import com.example.visionguide.core.RiskEngine
import com.example.visionguide.core.SceneContextManager
import com.example.visionguide.device.BluetoothManager
import com.example.visionguide.emergency.EmergencyCallManager
import com.example.visionguide.location.LocationTracker
import com.example.visionguide.utils.TimeUtils
import com.example.visionguide.vision.MediaPipeAnalyzer
import com.example.visionguide.voice.SpeechInputManager
import com.example.visionguide.voice.VoiceManager
import com.example.visionguide.weather.WeatherManager
import com.example.visionguide.model.UserIntent
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var txtEstado: TextView
    private lateinit var txtUbicacion: TextView
    private lateinit var txtBaston: TextView
    private lateinit var btnHablar: Button
    private lateinit var btnEscanear: Button
    private lateinit var btnConectarBaston: Button
    private lateinit var btnAyuda: Button
    private lateinit var btnGuardarEscena: Button

    private lateinit var voiceManager: VoiceManager
    private lateinit var bluetoothManager: BluetoothManager
    private lateinit var speechInputManager: SpeechInputManager
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var analyzer: MediaPipeAnalyzer
    private lateinit var locationTracker: LocationTracker

    private lateinit var orchestrator: DetectionOrchestrator
    private lateinit var commandRouter: CommandRouter
    private lateinit var visionAssistantManager: VisionAssistantManager
    private lateinit var weatherManager: WeatherManager
    private lateinit var emergencyCallManager: EmergencyCallManager

    private var isContinuousMode = false
    private var loopRunning = false
    private var micEnabled = false
    private var isPressListening = false

    private var currentLocationText = "sin datos"
    private var latestBitmap: Bitmap? = null
    private var latestLocalObjects: List<String> = emptyList()
    private var currentLat = 0.0
    private var currentLon = 0.0

    private var pendingCallLabel: String? = null
    private var pendingCallNumber: String? = null
    private var speechTurn = 0L

    private var lastAiCallTime = 0L
    private val AI_COOLDOWN = 2500L
    private val AUTO_AI_COOLDOWN = 25000L

    private var lastSpoken = ""
    private var lastTime = 0L
    private var lastAutoAiCallTime = 0L

    private val CALL_PERMISSION_REQUEST = 2002

    private val uiScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        txtEstado = findViewById(R.id.txtEstado)
        txtUbicacion = findViewById(R.id.txtUbicacion)
        txtBaston = findViewById(R.id.txtBaston)
        btnHablar = findViewById(R.id.btnHablar)
        btnEscanear = findViewById(R.id.btnEscanear)
        btnConectarBaston = findViewById(R.id.btnConectarBaston)
        btnAyuda = findViewById(R.id.btnAyuda)
        btnGuardarEscena = findViewById(R.id.btnGuardarEscena)

        voiceManager = VoiceManager(this)
        cameraExecutor = Executors.newSingleThreadExecutor()
        weatherManager = WeatherManager()
        emergencyCallManager = EmergencyCallManager(this)

        orchestrator = DetectionOrchestrator(
            SceneContextManager(),
            RiskEngine(),
            NaturalLanguageGenerator()
        )

        commandRouter = CommandRouter()
        visionAssistantManager = createVisionAssistantManager()

        analyzer = MediaPipeAnalyzer(
            context = this,
            onSceneReady = { summary ->
                runOnUiThread {
                    latestLocalObjects = summary.objects
                    if (isContinuousMode) {
                        orchestrator.onSceneDetected(summary)
                        processLocalResult(false)
                    } else {
                        orchestrator.onSceneDetected(summary)
                    }
                }
            },
            onStatus = { status ->
                runOnUiThread { txtEstado.text = status }
            },
            onBitmapReady = { bitmap ->
                runOnUiThread {
                    latestBitmap = bitmap
                }
            }
        )

        bluetoothManager = BluetoothManager(
            context = this,
            onStatusChanged = { status ->
                runOnUiThread { txtBaston.text = status }
            },
            onCommandReceived = { command ->
                runOnUiThread { handleBluetoothCommand(command) }
            }
        )

        speechInputManager = SpeechInputManager(
            context = this,
            onResult = { text ->
                runOnUiThread { handleVoiceCommand(text) }
            },
            onStatus = { status ->
                runOnUiThread { txtEstado.text = status }
            },
            canListen = { !voiceManager.isSpeakingNow() }
        )

        locationTracker = LocationTracker(
            context = this,
            onLocationText = { locationText ->
                runOnUiThread {
                    currentLocationText = locationText
                    txtUbicacion.text = "Ubicación: $locationText"
                }
            },
            onCoordinates = { lat, lon ->
                currentLat = lat
                currentLon = lon
            }
        )

        btnHablar.setOnClickListener { startVoiceInteraction(source = "pantalla") }
        btnHablar.setOnLongClickListener {
            startVoiceInteraction(source = "pantalla")
            true
        }

        btnEscanear.setOnClickListener {
            scanThenAskCloud(VisionQueryType.WHAT_IS_AHEAD)
        }

        btnGuardarEscena.setOnClickListener {
            saveCurrentScene()
        }

        btnConectarBaston.setOnClickListener {
            txtBaston.text = "Reconectando bastón..."
            bluetoothManager.restart()
        }

        btnAyuda.setOnClickListener {
            val help = "Modo de uso. El usuario presiona una vez el botón físico del bastón y habla. También se puede tocar Hablar en pantalla. Puedes decir: qué hay delante, puedo avanzar, llama a mi mamá, llama a la policía, o hacer una pregunta general."
            txtEstado.text = help
            voiceManager.speak(help, true)
        }

        requestPermissionsIfNeeded()
    }

    private fun createVisionAssistantManager(): VisionAssistantManager {
        val client = OkHttpClient.Builder()
            // Cloud/Render puede tardar al despertar. Por eso se da más tiempo y reintento.
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .callTimeout(110, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()

        val backendUrl = normalizedBackendUrl()

        val retrofit = Retrofit.Builder()
            .baseUrl(backendUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()

        val api = retrofit.create(VisionAssistantApi::class.java)
        return VisionAssistantManager(VisionAssistantRemoteRepository(api))
    }



    /**
     * Normaliza el link del backend para evitar fallos comunes:
     * - pegar /health o /debug/openai como URL base,
     * - escribir https\:// por copiar de local.properties,
     * - olvidar el https://,
     * - olvidar la barra final requerida por Retrofit.
     */
    private fun normalizedBackendUrl(): String {
        var url = BuildConfig.VISION_BACKEND_URL
            .trim()
            .replace("\\:", ":")
            .replace("\\/", "/")
            .trim('"', '\'')

        if (url.isBlank()) return "http://10.0.2.2:3000/"

        url = url
            .removeSuffix("/debug/openai")
            .removeSuffix("debug/openai")
            .removeSuffix("/health")
            .removeSuffix("health")
            .removeSuffix("/status")
            .removeSuffix("status")

        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }

        return if (url.endsWith("/")) url else "$url/"
    }

    private fun checkBackendConnection() {
        val backendUrl = normalizedBackendUrl()
        uiScope.launch {
            txtEstado.text = "Verificando IA en internet..."
            val result = withContext(Dispatchers.IO) {
                checkCloudHealth(backendUrl)
            }
            txtEstado.text = result
        }
    }

    private fun checkCloudHealth(backendUrl: String): String {
        val client = OkHttpClient.Builder()
            .connectTimeout(18, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val endpoints = listOf("health", "status", "")
        var lastError = "sin detalle"

        repeat(2) { attempt ->
            for (endpoint in endpoints) {
                try {
                    val request = Request.Builder().url(backendUrl + endpoint).build()
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            return "IA internet conectada. Bastón en conexión automática."
                        }
                        lastError = "HTTP ${response.code}"
                    }
                } catch (e: Exception) {
                    lastError = friendlyNetworkError(e)
                }
            }
            if (attempt == 0) Thread.sleep(2500)
        }

        return "IA internet no conectada: $lastError. Revisa el enlace público y las variables OPENAI_API_KEY en el servidor."
    }

    private fun friendlyNetworkError(e: Exception): String {
        val raw = e.message ?: "sin detalle"
        return when (e) {
            is UnknownHostException -> "IP o dirección incorrecta"
            is ConnectException -> "no llega al servidor. Revisa que el link público esté activo"
            is SocketTimeoutException -> "el servidor cloud tardó demasiado; puede estar despertando"
            else -> raw.take(120)
        }
    }


    private fun welcomeUser() {
        val greeting = TimeUtils.greetingByHour()
        val timeText = TimeUtils.currentTimeText()

        val welcome = when (TimeUtils.currentHour()) {
            in 6..11 -> "$greeting. Soy Lulu Eye. Tu asistente visual inteligente. Son las $timeText. Escaneo el entorno automáticamente. Presiona una vez el botón del bastón y háblame natural. Puedes preguntarme cosas, pedirme orientación o decir: llama a mi mamá."
            in 12..19 -> "$greeting. Soy Lulu Eye. Tu asistente visual inteligente. Son las $timeText. Estoy escaneando el entorno. Presiona una vez el botón del bastón y dime qué necesitas. También puedo responder preguntas generales."
            else -> "$greeting. Soy Lulu Eye. Tu asistente visual inteligente. Son las $timeText. Estoy lista. Presiona una vez el botón del bastón y háblame natural. Si hay emergencia, di: llama a mi papá, llama a mi mamá o llama a la policía."
        }

        txtEstado.text = "Lulu Eye iniciado"
        voiceManager.speak(welcome, true)
    }

    private fun askCloudVision(type: VisionQueryType, customQuestion: String? = null, force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastAiCallTime < AI_COOLDOWN) return
        lastAiCallTime = now
        val requestTurn = speechTurn

        val bitmap = latestBitmap ?: run {
            txtEstado.text = "No hay imagen disponible"
            return
        }

        if (!force && voiceManager.isSpeakingNow()) return

        txtEstado.text = "Analizando entorno con IA..."

        uiScope.launch {
            try {
                val imageBase64 = withContext(Dispatchers.Default) {
                    bitmapToBase64(bitmap)
                }

                val response = withContext(Dispatchers.IO) {
                    if (customQuestion.isNullOrBlank()) {
                        visionAssistantManager.ask(
                            imageBase64 = imageBase64,
                            queryType = type,
                            locationText = currentLocationText,
                            recentContext = latestLocalObjects.take(8)
                        )
                    } else {
                        visionAssistantManager.askCustom(
                            imageBase64 = imageBase64,
                            userQuestion = customQuestion,
                            locationText = currentLocationText,
                            recentContext = latestLocalObjects.take(8)
                        )
                    }
                }

                if (requestTurn != speechTurn) return@launch

                val speech = buildAiSpeech(response).trim()
                if (speech.isBlank()) {
                    txtEstado.text = "Respuesta IA vacía"
                    return@launch
                }

                txtEstado.text = speech
                voiceManager.speak(speech, true)

            } catch (e: Exception) {
                if (requestTurn != speechTurn) return@launch
                val fallback = buildLocalFallbackForAiError(e)
                txtEstado.text = fallback
                voiceManager.speak(fallback, true)
            }
        }
    }

    private fun askGeneralAssistant(question: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAiCallTime < AI_COOLDOWN) return
        lastAiCallTime = now
        val requestTurn = speechTurn

        txtEstado.text = "Consultando a la IA..."

        uiScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    visionAssistantManager.askText(
                        question = question,
                        locationText = currentLocationText,
                        recentContext = latestLocalObjects.take(8)
                    )
                }

                if (requestTurn != speechTurn) return@launch

                val speech = buildAiSpeech(response).trim()
                val finalSpeech = speech.ifBlank { "No pude responder esa pregunta con claridad." }
                txtEstado.text = finalSpeech
                voiceManager.speak(finalSpeech, true)
            } catch (e: Exception) {
                if (requestTurn != speechTurn) return@launch
                val fallback = buildLocalFallbackForAiError(e)
                txtEstado.text = fallback
                voiceManager.speak(fallback, true)
            }
        }
    }

    private fun callEmergencyContact(label: String, number: String) {
        val cleanNumber = number.trim()
        if (cleanNumber.isBlank()) {
            val message = "No tengo configurado el número de $label. Configúralo en local.properties."
            txtEstado.text = message
            voiceManager.speak(message, true)
            return
        }

        // LLAMADA DIRECTA: el asistente no abre el marcador si ya tiene permiso CALL_PHONE.
        // Si el permiso no está concedido, lo solicita una vez y luego llama automáticamente.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendingCallLabel = label
            pendingCallNumber = cleanNumber
            txtEstado.text = "Autoriza el permiso de teléfono para llamar directamente a $label."
            voiceManager.speakUrgent("Autoriza el permiso de teléfono. Después llamaré directamente a $label.")
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CALL_PHONE), CALL_PERMISSION_REQUEST)
            return
        }

        txtEstado.text = "Llamando directamente a $label..."
        // Se detiene la voz para que el audio de la llamada inicie limpio.
        voiceManager.stopSpeaking()
        val started = emergencyCallManager.callDirect(cleanNumber)

        if (!started) {
            val message = "No pude iniciar la llamada directa a $label. Revisa el número y el permiso de teléfono."
            txtEstado.text = message
            voiceManager.speakUrgent(message)
        }
    }

    private fun callDefaultEmergency() {
        val configuredDefault = BuildConfig.EMERGENCY_DEFAULT_PHONE.trim()

        if (configuredDefault.isNotBlank()) {
            callEmergencyContact("tu contacto de emergencia", configuredDefault)
            return
        }

        val fallback = listOf(
            "mamá" to BuildConfig.EMERGENCY_MOM_PHONE,
            "papá" to BuildConfig.EMERGENCY_DAD_PHONE,
            "hermano o hermana" to BuildConfig.EMERGENCY_BROTHER_PHONE,
            "hospital o seguro" to BuildConfig.EMERGENCY_HOSPITAL_PHONE,
            "la policía" to BuildConfig.EMERGENCY_POLICE_PHONE
        ).firstOrNull { it.second.trim().isNotBlank() }

        if (fallback != null) {
            callEmergencyContact(fallback.first, fallback.second)
        } else {
            voiceManager.speak("No hay números de emergencia configurados.", true)
        }
    }

    private fun buildAiSpeech(response: AiAssistResponse): String {
        val summary = response.summary.trim()
        val action = response.recommendedAction.trim()

        return when {
            summary.isBlank() && action.isBlank() -> "No tengo una descripción clara del entorno."
            summary.isNotBlank() && action.isNotBlank() -> "$summary. $action"
            summary.isNotBlank() -> summary
            else -> action
        }
    }

    private fun handleVoiceCommand(command: String) {
        isPressListening = false
        val spokenCommand = command.trim()
        if (spokenCommand.isBlank()) {
            voiceManager.speak("No entendí. Presiona el botón y repite.", true)
            return
        }

        when (commandRouter.resolve(spokenCommand)) {
            UserIntent.ASK_TIME -> {
                voiceManager.speak("Son las ${TimeUtils.currentTimeText()}", true)
            }

            UserIntent.ASK_LOCATION -> {
                voiceManager.speak("Estás en $currentLocationText", true)
            }

            UserIntent.ASK_WEATHER -> {
                uiScope.launch {
                    val weather = withContext(Dispatchers.IO) {
                        weatherManager.getCurrentWeather(currentLat, currentLon)
                    }
                    val text = "El clima actual está ${weather.condition} con ${weather.temperature.toInt()} grados."
                    txtEstado.text = text
                    voiceManager.speak(text, true)
                }
            }

            UserIntent.CALL_MOM -> callEmergencyContact("mamá", BuildConfig.EMERGENCY_MOM_PHONE)
            UserIntent.CALL_DAD -> callEmergencyContact("papá", BuildConfig.EMERGENCY_DAD_PHONE)
            UserIntent.CALL_BROTHER -> callEmergencyContact("tu hermano o hermana", BuildConfig.EMERGENCY_BROTHER_PHONE)
            UserIntent.CALL_HOSPITAL -> callEmergencyContact("tu hospital o seguro", BuildConfig.EMERGENCY_HOSPITAL_PHONE)
            UserIntent.CALL_POLICE -> callEmergencyContact("la policía", BuildConfig.EMERGENCY_POLICE_PHONE)
            UserIntent.CALL_DEFAULT_EMERGENCY -> callDefaultEmergency()

            UserIntent.ASK_SCENE -> scanThenAskCloud(VisionQueryType.DESCRIBE_SCENE)
            UserIntent.ASK_WHAT_IS_AHEAD -> scanThenAskCloud(VisionQueryType.WHAT_IS_AHEAD)
            UserIntent.ASK_CAN_I_MOVE -> scanThenAskCloud(VisionQueryType.CAN_I_MOVE)
            UserIntent.ASK_FIND_DOOR -> scanThenAskCloud(VisionQueryType.FIND_DOOR)
            UserIntent.ASK_READ_SIGN -> scanThenAskCloud(VisionQueryType.READ_SIGN)
            UserIntent.ASK_DESCRIBE_SCENE -> scanThenAskCloud(VisionQueryType.DESCRIBE_SCENE)

            UserIntent.START_ASSISTANT -> {
                if (!isContinuousMode) {
                    isContinuousMode = true
                    runLoop()
                }
                voiceManager.speak("Asistente visual activo. Estoy escaneando y te avisaré de obstáculos.", true)
            }

            UserIntent.STOP_ASSISTANT -> {
                isContinuousMode = false
                loopRunning = false
                speechInputManager.stopListening()
                voiceManager.speak("Asistente detenido. Para volver a hablar, presiona el botón.", true)
            }

            UserIntent.SAVE_SCENE -> saveCurrentScene()

            UserIntent.ASK_HELP -> {
                voiceManager.speak(
                    "Presiona una vez el botón del bastón y háblame natural. Puedes decir: qué hay delante, puedo avanzar, lee el cartel, busca una puerta, llama a mi mamá, llama a la policía, o también hacerme preguntas como ChatGPT.",
                    true
                )
            }

            UserIntent.ASK_GENERAL_AI, UserIntent.UNKNOWN -> {
                askGeneralAssistant(spokenCommand)
            }
        }
    }

    private fun scanThenAskCloud(type: VisionQueryType, customQuestion: String? = null) {
        txtEstado.text = "Escaneando para responder..."

        repeat(4) { i ->
            previewView.postDelayed({ analyzer.requestOneScan() }, i * 250L)
        }

        previewView.postDelayed({
            processLocalResult(true)
        }, 900L)

        previewView.postDelayed({
            askCloudVision(type, customQuestion, force = true)
        }, 1300L)
    }

    private fun startVoiceInteraction(source: String = "bastón") {
        if (!micEnabled) {
            voiceManager.speak("Falta permiso de micrófono.", true)
            return
        }

        speechTurn++
        isPressListening = true

        // Regla principal del bastón: al presionar, todo se calla y el celular escucha.
        voiceManager.stopSpeaking()
        speechInputManager.stopListening()

        txtEstado.text = if (source == "bastón") {
            "Botón del bastón detectado. Te escucho."
        } else {
            "Te escucho. Habla natural."
        }
        txtBaston.text = if (source == "bastón") "VOICE recibido desde ESP32_BASTON" else txtBaston.text

        // Tomamos imágenes recientes antes de enviar la pregunta a la IA.
        repeat(3) { i ->
            previewView.postDelayed({ analyzer.requestOneScan() }, i * 250L)
        }

        previewView.postDelayed({
            if (isPressListening) {
                speechInputManager.startListening()
            }
        }, 420L)

        // Si el bastón manda solo un pulso, cerramos la escucha después de unos segundos.
        previewView.postDelayed({
            if (isPressListening && speechInputManager.isListening()) {
                speechInputManager.stopListening()
            }
            isPressListening = false
        }, 10000L)
    }

    private fun runLoop() {
        if (!isContinuousMode || loopRunning) return

        loopRunning = true
        orchestrator.clear()
        analyzer.requestOneScan()

        previewView.postDelayed({
            loopRunning = false
            if (isContinuousMode) {
                previewView.postDelayed({ runLoop() }, 550L)
            }
        }, 650L)
    }

    private fun processLocalResult(force: Boolean) {
        val response = orchestrator.buildResponse(force)
        val now = SystemClock.elapsedRealtime()

        if (!force && response.speech == lastSpoken && now - lastTime < 9000L) return
        if (!force && response.priority == 0 && response.speech.startsWith("No detecto")) return

        lastSpoken = response.speech
        lastTime = now
        txtEstado.text = response.speech

        if (isPressListening || speechInputManager.isListening()) {
            return
        }

        if (response.priority >= 3) {
            voiceManager.speakUrgent(response.speech)
        } else if (!voiceManager.isSpeakingNow()) {
            voiceManager.speak(response.speech)
        }
        // Sin vibrador: el bastón solo activa voz; las alertas salen por audio. 
    }

    private fun handleBluetoothCommand(data: String) {
        val command = data.trim().uppercase()
        if (command.isBlank()) return

        txtBaston.text = "Bastón envió: $command"

        when {
            command == "READY" -> {
                txtBaston.text = "Bastón listo. Presiona el botón físico y habla."
            }

            command == "SCAN" || command.contains("SCAN") -> {
                txtEstado.text = "Escaneo solicitado desde el bastón."
                repeat(4) { i ->
                    previewView.postDelayed({ analyzer.requestOneScan() }, i * 250L)
                }
                previewView.postDelayed({ processLocalResult(true) }, 1200L)
            }

            isVoiceButtonCommand(command) -> {
                startVoiceInteraction(source = "bastón")
            }

            command == "VOICE_END" || command == "END" || command == "RELEASE" -> {
                // No cortamos la escucha. El reconocimiento termina solo por silencio o tiempo máximo.
                txtBaston.text = "Botón liberado. Sigo escuchando hasta que termine la frase."
            }

            else -> {
                txtBaston.text = "Comando Bluetooth no reconocido: $command"
            }
        }
    }

    private fun isVoiceButtonCommand(command: String): Boolean {
        return command == "VOICE" ||
            command == "BTN" ||
            command == "BUTTON" ||
            command == "TALK" ||
            command == "HABLAR" ||
            command == "PRESS" ||
            command == "PUSH" ||
            command == "CLICK" ||
            command == "PRESSED" ||
            command == "B" ||
            command.contains("VOICE") ||
            command.contains("BOTON") ||
            command.contains("BOTÓN")
    }

    private fun requestPermissionsIfNeeded() {
        val perms = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.CAMERA)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.RECORD_AUDIO)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.CALL_PHONE)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
                perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            }

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED) {
                perms.add(Manifest.permission.BLUETOOTH_SCAN)
            }
        }

        if (perms.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, perms.toTypedArray(), 1001)
        } else {
            micEnabled = true
            startSystem()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CALL_PERMISSION_REQUEST) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val label = pendingCallLabel
            val number = pendingCallNumber
            pendingCallLabel = null
            pendingCallNumber = null

            if (granted && !label.isNullOrBlank() && !number.isNullOrBlank()) {
                txtEstado.text = "Permiso aceptado. Llamando directamente a $label..."
                voiceManager.stopSpeaking()
                emergencyCallManager.callDirect(number)
            } else {
                val message = "No se pudo llamar directamente porque el permiso de teléfono fue rechazado."
                txtEstado.text = message
                voiceManager.speakUrgent(message)
            }
            return
        }

        val hasCamera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        if (requestCode == 1001 && hasCamera && hasMic) {
            micEnabled = true
            startSystem()
        } else {
            txtEstado.text = "Faltan permisos de cámara o micrófono."
            voiceManager.speak("Faltan permisos de cámara o micrófono para funcionar correctamente.", true)
        }
    }

    private fun startSystem() {
        startCamera()
        locationTracker.start()
        txtBaston.text = "Buscando bastón Bluetooth automáticamente..."
        bluetoothManager.start()
        checkBackendConnection()

        previewView.postDelayed({
            welcomeUser()
            isContinuousMode = true
            runLoop()
        }, 1200L)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)

        future.addListener({
            val provider = future.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(cameraExecutor, analyzer) }

            provider.unbindAll()
            provider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        }, ContextCompat.getMainExecutor(this))
    }


    private fun buildLocalFallbackForAiError(e: Exception): String {
        val rawMessage = e.message ?: "sin detalle"
        val technical = when {
            rawMessage.contains("401") -> "clave de OpenAI inválida o no configurada"
            rawMessage.contains("403") -> "el servidor rechazó la solicitud"
            rawMessage.contains("429") -> "sin créditos o límite de uso en OpenAI"
            rawMessage.contains("500") || rawMessage.contains("502") || rawMessage.contains("503") -> "servidor de IA ocupado"
            else -> friendlyNetworkError(e)
        }

        val objects = latestLocalObjects
            .distinct()
            .take(4)
            .joinToString(", ")

        return if (objects.isNotBlank()) {
            "Servidor de IA no disponible por $technical. Modo local activo: detecto $objects. Avanza lento y verifica con el bastón."
        } else {
            "Servidor de IA no disponible por $technical. Revisa el link público, barra salud y debug OpenAI del servidor."
        }
    }

    private fun saveCurrentScene() {
        val bitmap = latestBitmap ?: run {
            val msg = "Aún no tengo imagen para guardar. Apunta la cámara y vuelve a intentar."
            txtEstado.text = msg
            voiceManager.speak(msg, true)
            return
        }

        uiScope.launch {
            val result = withContext(Dispatchers.IO) {
                saveBitmapToGallery(bitmap)
            }
            txtEstado.text = result
            voiceManager.speak(result, true)
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap): String {
        val filename = "LuluEye_escena_${System.currentTimeMillis()}.jpg"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LuluEye")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return "No pude crear el archivo de la escena."

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "LuluEye")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
            }
            "Escena guardada correctamente en la galería, carpeta LuluEye."
        } catch (e: Exception) {
            "No pude guardar la escena: ${(e.message ?: "error desconocido").take(80)}"
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, stream)
        return android.util.Base64.encodeToString(
            stream.toByteArray(),
            android.util.Base64.NO_WRAP
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        locationTracker.stop()
        bluetoothManager.stop()
        speechInputManager.destroy()
        voiceManager.shutdown()
        cameraExecutor.shutdown()
    }
}