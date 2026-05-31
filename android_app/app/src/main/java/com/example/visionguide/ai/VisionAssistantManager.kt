package com.example.visionguide.ai

class VisionAssistantManager(
    private val repository: VisionAssistantRemoteRepository
) {

    suspend fun ask(
        imageBase64: String,
        queryType: VisionQueryType,
        locationText: String,
        recentContext: List<String>
    ): AiAssistResponse {
        val prompt = buildPrompt(
            queryType = queryType,
            customQuestion = null,
            locationText = locationText,
            recentContext = recentContext
        )

        return repository.analyzeImage(
            imageBase64 = imageBase64,
            prompt = prompt
        )
    }

    suspend fun askCustom(
        imageBase64: String,
        userQuestion: String,
        locationText: String,
        recentContext: List<String>
    ): AiAssistResponse {
        val prompt = buildPrompt(
            queryType = VisionQueryType.DESCRIBE_SCENE,
            customQuestion = userQuestion,
            locationText = locationText,
            recentContext = recentContext
        )

        return repository.analyzeImage(
            imageBase64 = imageBase64,
            prompt = prompt
        )
    }


    suspend fun askText(
        question: String,
        locationText: String,
        recentContext: List<String>
    ): AiAssistResponse {
        return repository.chat(
            question = question,
            locationText = locationText,
            recentContext = recentContext
        )
    }

    private fun buildPrompt(
        queryType: VisionQueryType,
        customQuestion: String?,
        locationText: String,
        recentContext: List<String>
    ): String {
        val location = if (locationText.isNotBlank()) {
            "Ubicación aproximada: $locationText."
        } else {
            ""
        }

        val context = if (recentContext.isNotEmpty()) {
            "Contexto reciente: ${recentContext.joinToString(", ")}."
        } else {
            ""
        }

        val task = customQuestion?.takeIf { it.isNotBlank() }?.let {
            "Pregunta del usuario: $it. Responde usando la imagen como contexto y da una acción segura."
        } ?: when (queryType) {
            VisionQueryType.WHAT_IS_AHEAD ->
                "Describe qué hay delante, a la izquierda y a la derecha. Indica hacia qué lado conviene moverse si hay obstáculo."
            VisionQueryType.CAN_I_MOVE ->
                "Indica si es seguro avanzar ahora y da una instrucción concreta: avanzar, detenerse, girar izquierda o girar derecha."
            VisionQueryType.FIND_DOOR ->
                "Indica si hay una puerta visible, hacia qué lado está y cómo acercarse con cuidado."
            VisionQueryType.READ_SIGN ->
                "Lee y resume el texto útil visible."
            VisionQueryType.DESCRIBE_SCENE ->
                "Describe el entorno completo para una persona ciega."
        }

        return """
            Eres Lulu Eye, un asistente visual para una persona no vidente.
            Responde como un asistente conversacional natural, tipo Alexa, pero especializado en orientación con cámara.
            Responde en español claro, breve y útil.
            Prioriza personas, autos, motos, perros, sillas, puertas, postes, árboles, escaleras, huecos, calles, avenidas, veredas, carteles y obstáculos.
            Si existe riesgo real y cercano, primero indica la alerta: Alto, cuidado, gira a la izquierda o gira a la derecha.
            No digas "no avances" por defecto. Solo úsalo con vehículo, escalera, hueco, cruce de calle u obstáculo muy cercano al centro.
            Si el camino parece libre o solo hay objetos visibles, indica avanzar lento con bastón.
            $location
            $context
            $task

            Responde SOLO con JSON válido:
            {
              "summary": "texto corto y útil",
              "dangerLevel": 0,
              "recommendedAction": "acción breve",
              "importantObjects": ["objeto1", "objeto2"],
              "canMoveForward": true
            }
        """.trimIndent()
    }
}
