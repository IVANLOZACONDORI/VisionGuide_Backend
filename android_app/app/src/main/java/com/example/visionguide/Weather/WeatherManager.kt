package com.example.visionguide.weather

class WeatherManager {

    suspend fun getCurrentWeather(lat: Double, lon: Double): WeatherInfo {
        return WeatherInfo(
            temperature = 18.0,
            condition = "nublado",
            city = "Tu ciudad"
        )
    }
}