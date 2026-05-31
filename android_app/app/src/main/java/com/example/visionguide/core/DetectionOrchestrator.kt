package com.example.visionguide.core

import com.example.visionguide.NaturalLanguageGenerator
import com.example.visionguide.SceneSummary
import com.example.visionguide.model.AssistiveResponse

class DetectionOrchestrator(
    private val contextManager: SceneContextManager,
    private val riskEngine: RiskEngine,
    private val nlg: NaturalLanguageGenerator
) {

    private var lastText: String = ""
    private var lastTraffic: String = ""

    fun onSceneDetected(summary: SceneSummary) {
        contextManager.update(summary.objects)
        lastText = summary.recognizedText
        lastTraffic = summary.trafficLightState
    }

    fun buildResponse(force: Boolean = false): AssistiveResponse {
        val stableObjects = contextManager.getStableObjects()
        val (riskLevel, riskMessage) = riskEngine.evaluate(stableObjects)

        val speech = when {
            riskLevel >= 3 && riskMessage != null -> riskMessage
            else -> nlg.generate(
                objects = stableObjects,
                text = lastText,
                traffic = lastTraffic
            )
        }

        return AssistiveResponse(
            speech = speech,
            priority = riskLevel,
            hapticCommand = when {
                riskLevel >= 3 -> "VIBRATE_STRONG"
                riskLevel == 2 -> "VIBRATE_SOFT"
                else -> null
            }
        )
    }

    fun clear() {
        contextManager.clear()
        lastText = ""
        lastTraffic = ""
    }
}