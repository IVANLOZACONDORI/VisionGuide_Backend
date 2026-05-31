package com.example.visionguide

class NaturalLanguageGenerator {

    fun generate(
        objects: List<String>,
        text: String,
        traffic: String
    ): String {
        if (traffic.contains("rojo", ignoreCase = true)) {
            return "Atención. El semáforo está en rojo. No avances."
        }

        if (traffic.contains("verde", ignoreCase = true)) {
            return "El semáforo está en verde. Avanza solo si el camino está despejado."
        }

        val clean = objects
            .filterNot { it.contains("obstaculo_cercano", ignoreCase = true) }
            .map { item ->
                val parts = item.split(":")
                val name = parts.getOrNull(0)?.trim()?.lowercase().orEmpty()
                val pos = parts.getOrNull(1)?.trim()?.lowercase().orEmpty()
                val dist = parts.getOrNull(2)?.trim()?.lowercase().orEmpty()
                when {
                    name.isBlank() -> ""
                    pos == "delante" && dist.isNotBlank() -> "$name $dist delante"
                    pos.isNotBlank() && dist.isNotBlank() -> "$name $dist a la $pos"
                    pos == "delante" -> "$name delante"
                    pos.isNotBlank() -> "$name a la $pos"
                    else -> name
                }
            }
            .filter { it.isNotBlank() }
            .distinct()

        if (clean.isNotEmpty()) {
            return when (clean.size) {
                1 -> "Veo ${clean[0]}."
                2 -> "Veo ${clean[0]} y ${clean[1]}."
                else -> "Veo ${clean[0]}, ${clean[1]} y ${clean[2]}."
            }
        }

        if (text.isNotBlank()) {
            return "Texto visible: $text."
        }

        return "No detecto obstáculos importantes delante. Avanza con cuidado."
    }
}
