package com.example.visionguide.model

data class AssistiveResponse(
    val speech: String,
    val priority: Int,
    val hapticCommand: String? = null
)