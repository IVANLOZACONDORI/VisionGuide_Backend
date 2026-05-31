package com.example.visionguide.ai

import retrofit2.http.Body
import retrofit2.http.POST

interface VisionAssistantApi {
    @POST("vision/analyze")
    suspend fun analyze(
        @Body request: VisionAnalyzeRequest
    ): AiAssistResponse

    @POST("assistant/chat")
    suspend fun chat(
        @Body request: TextChatRequest
    ): AiAssistResponse
}

data class VisionAnalyzeRequest(
    val imageBase64: String,
    val prompt: String
)

data class TextChatRequest(
    val question: String,
    val locationText: String,
    val recentContext: List<String>
)
