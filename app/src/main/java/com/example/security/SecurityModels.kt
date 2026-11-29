package com.example.security

enum class DisguiseMode {
    SIM_SERVICE,
    CALCULATOR,
    NOTES,
    WEATHER,
    CLOCK
}

data class IntruderLog(
    val timestamp: Long,
    val attemptedPinLength: Int,
    val failedCount: Int
)
