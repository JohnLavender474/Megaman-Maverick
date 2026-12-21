package com.megaman.maverick.game.weather

class StormDebrisDef(
    val capacity: Int,
    val size: Float,
    val frameTime: Float,
    val frames: Int,
    val minSpeed: Float = 0f,
    val maxSpeed: Float = 0f,
    val minFall: Float = 0f,
    val maxFall: Float = 0f,
    val hopHeight: Float = 0f,
    val hopTime: Float = 0f,
    val reach: Float = 0f,
    val stepUp: Float = 0f
) {
    val gravity = if (hopTime > 0f) 8f * hopHeight / (hopTime * hopTime) else 0f
    val hopSpeed = gravity * hopTime / 2f
}
