package com.example.visionguide.ai

data class AiAssistResponse(
    val summary: String,
    val dangerLevel: Int,
    val recommendedAction: String,
    val importantObjects: List<String>,
    val canMoveForward: Boolean
)