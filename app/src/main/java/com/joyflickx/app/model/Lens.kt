package com.joyflickx.app.model

enum class LensCategory(val label: String) {
    BEAUTY("Beauty & Glow"),
    FACE_3D("3D Masks & Face"),
    COMPANION("3D Companion"),
    VOICE_SFX("Voice & SFX"),
    LIVE_FRAME("Live Frames")
}

data class ARLensItem(
    val id: String,
    val name: String,
    val category: LensCategory,
    val emoji: String,
    val description: String,
    val expressionTrigger: String = "Always Active",
    val voiceFilter: String = "None",
    val sfxPreset: String = "None",
    val colorHex: String = "#258BFA"
)
