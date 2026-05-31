package com.example.visionguide.core

class RiskEngine {

    data class DetectedItem(
        val name: String,
        val position: String,
        val distance: String
    )

    fun evaluate(objects: List<String>): Pair<Int, String?> {
        val items = objects.mapNotNull { parseItem(it) }
        val normalized = objects.map { it.lowercase().trim() }

        val vehicleAhead = items.any {
            it.position == "delante" && isVehicle(it.name) && isNear(it.distance)
        }

        if (vehicleAhead) {
            return 4 to "Alto. Vehículo delante. No avances. Espera y busca ayuda si estás en una calle."
        }

        val closeAhead = items.firstOrNull {
            it.position == "delante" && isObstacleCandidate(it.name) && isNear(it.distance)
        }

        if (closeAhead != null || normalized.any { it.contains("obstaculo_cercano:delante") }) {
            val item = closeAhead ?: DetectedItem("obstáculo", "delante", "cerca")
            val direction = safestDirection(items, blockOnly = true)
            return 4 to "Alto. ${item.name.replaceFirstChar { it.uppercase() }} delante, ${item.distance}. $direction"
        }

        val visibleAhead = items.firstOrNull {
            it.position == "delante" && isObstacleCandidate(it.name)
        }

        if (visibleAhead != null) {
            val direction = safestDirection(items, blockOnly = false)
            return 1 to "Veo ${visibleAhead.name} delante. Avanza lento y verifica con el bastón. $direction"
        }

        val leftBlocked = items.any { it.position == "izquierda" && isObstacleCandidate(it.name) && isNear(it.distance) }
        val rightBlocked = items.any { it.position == "derecha" && isObstacleCandidate(it.name) && isNear(it.distance) }

        if (leftBlocked && !rightBlocked) {
            return 2 to "Hay obstáculo a la izquierda. Mantente hacia la derecha con cuidado."
        }

        if (rightBlocked && !leftBlocked) {
            return 2 to "Hay obstáculo a la derecha. Mantente hacia la izquierda con cuidado."
        }

        val vehicle = items.any { isVehicle(it.name) }
        if (vehicle) {
            return 3 to "Cuidado. Vehículo cerca. Detente y confirma el entorno antes de avanzar."
        }

        return 0 to null
    }

    private fun parseItem(raw: String): DetectedItem? {
        val parts = raw.lowercase().trim().split(":")
        val name = parts.getOrNull(0)?.trim().orEmpty()
        if (name.isBlank() || name.contains("obstaculo_cercano")) return null
        val position = parts.getOrNull(1)?.trim().orEmpty()
        val distance = parts.getOrNull(2)?.trim().orEmpty()
        return DetectedItem(name, position, distance)
    }

    private fun isNear(distance: String): Boolean {
        return distance.contains("muy cerca") || distance == "cerca"
    }

    private fun safestDirection(items: List<DetectedItem>, blockOnly: Boolean = true): String {
        val leftBlocked = items.any { it.position == "izquierda" && isObstacleCandidate(it.name) && isNear(it.distance) }
        val rightBlocked = items.any { it.position == "derecha" && isObstacleCandidate(it.name) && isNear(it.distance) }

        return when {
            leftBlocked && !rightBlocked -> "Gira a la derecha con cuidado."
            rightBlocked && !leftBlocked -> "Gira a la izquierda con cuidado."
            leftBlocked && rightBlocked -> "Detente. Hay obstáculos a ambos lados. Confirma con el bastón."
            blockOnly -> "Detente un momento y avanza solo si el bastón confirma espacio libre."
            else -> "Mantén el bastón adelante y corrige tu dirección si sientes bloqueo."
        }
    }

    private fun isVehicle(name: String): Boolean {
        return name.contains("coche") || name.contains("moto") || name.contains("camión") ||
                name.contains("autobús") || name.contains("bicicleta") || name.contains("tren")
    }

    private fun isObstacleCandidate(label: String): Boolean {
        return label in setOf(
            "persona", "silla", "mesa", "puerta", "coche", "camión", "autobús",
            "bicicleta", "moto", "perro", "gato", "poste", "árbol", "semáforo", "banco",
            "mochila", "bolso", "sofá", "cama", "maceta", "maleta", "botella",
            "señal de alto", "cartel", "tren", "inodoro", "lavamanos", "refrigerador",
            "televisor", "portátil", "microondas", "horno"
        )
    }
}
