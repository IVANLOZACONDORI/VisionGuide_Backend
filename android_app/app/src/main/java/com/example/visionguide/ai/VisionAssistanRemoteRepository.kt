package com.example.visionguide.ai

class VisionAssistantRemoteRepository(
    private val api: VisionAssistantApi
) {
    suspend fun analyzeImage(
        imageBase64: String,
        prompt: String
    ): AiAssistResponse {
        return api.analyze(
            VisionAnalyzeRequest(
                imageBase64 = imageBase64,
                prompt = prompt
            )
        )
    }

    suspend fun chat(
        question: String,
        locationText: String,
        recentContext: List<String>
    ): AiAssistResponse {
        return api.chat(
            TextChatRequest(
                question = question,
                locationText = locationText,
                recentContext = recentContext
            )
        )
    }
}
