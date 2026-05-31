package com.example.visionguide.core

class SceneContextManager {

    private val history = mutableListOf<List<String>>()

    fun update(objects: List<String>) {
        history.add(objects)
        if (history.size > 8) {
            history.removeAt(0)
        }
    }

    fun getStableObjects(): List<String> {
        return history
            .flatten()
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .filter { it.value >= 1 }
            .keys
            .toList()
    }

    fun clear() {
        history.clear()
    }
}