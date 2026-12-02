package com.catfish.touchbooster.model

data class SensitivityProfile(
    val id: String,
    val gameName: String,
    val packageNames: List<String>,
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniperScope: Int,
    val freeLook: Int,
    val recommendedDpi: Int,
    val pointerSpeed: Int,
    val longPressTimeoutMs: Int,
    val notes: String
)

object PresetProfiles {
    val defaultProfiles: List<SensitivityProfile> = listOf(
        SensitivityProfile(
            id = "ff_max_ios",
            gameName = "Free Fire MAX (iOS Snap)",
            packageNames = listOf("com.dts.freefiremax"),
            general = 195,
            redDot = 188,
            scope2x = 176,
            scope4x = 165,
            sniperScope = 140,
            freeLook = 185,
            recommendedDpi = 480,
            pointerSpeed = 7,
            longPressTimeoutMs = 200,
            notes = "High-response drag profile tuned to mimic iPhone ProMotion swipe acceleration."
        ),
        SensitivityProfile(
            id = "ff_india_ios",
            gameName = "Free Fire India (iOS Snap)",
            packageNames = listOf("com.dts.freefireindia", "com.dts.freefireth"),
            general = 192,
            redDot = 185,
            scope2x = 172,
            scope4x = 160,
            sniperScope = 135,
            freeLook = 180,
            recommendedDpi = 460,
            pointerSpeed = 7,
            longPressTimeoutMs = 200,
            notes = "Balanced drag-headshot sensitivity with fast tap registration and controlled recoil."
        ),
        SensitivityProfile(
            id = "multi_fps_ios",
            gameName = "Multi-Game FPS (iOS Feel)",
            packageNames = emptyList(),
            general = 185,
            redDot = 175,
            scope2x = 165,
            scope4x = 155,
            sniperScope = 130,
            freeLook = 175,
            recommendedDpi = 440,
            pointerSpeed = 6,
            longPressTimeoutMs = 220,
            notes = "General-purpose high-refresh touch tuning for fast-paced shooters."
        )
    )
}
