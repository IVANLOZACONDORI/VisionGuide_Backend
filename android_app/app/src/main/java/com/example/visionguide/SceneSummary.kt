package com.example.visionguide

data class SceneSummary(
    val objects: List<String>,
    val recognizedText: String,
    val dominantColor: String,
    val trafficLightState: String = ""
)