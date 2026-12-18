package com.example.game.model

import kotlin.math.pow

enum class Team(val id: String, val displayName: String) {
    HUMANS("humans", "Armed Humans Force"),
    ALIENS("aliens", "Alien Invaders");

    companion object {
        fun fromId(raw: String?): Team = entries.firstOrNull { it.id == raw } ?: HUMANS
    }
}

enum class WeaponCategory(val label: String, val alienLabel: String) {
    PISTOL("Pistols", "Sidearms"),
    SMG("SMGs", "Auto Sidearms"),
    RIFLE("Rifles", "Assault Rifles"),
    SNIPER("Sniper Rifles", "Rail Lances"),
    SHOTGUN("Shotguns", "Scatterguns"),
    MACHINE_GUN("Machine Guns", "Heavy Weapons"),
    SPECIAL("Special", "Special Tech"),
    MELEE("Knives", "Melee Blades")
}

enum class WeaponModelStyle {
    PISTOL, DUAL_PISTOL, REVOLVER, SMG, RIFLE, BULLPUP, SNIPER, SHOTGUN, LMG, TASER,
    KNIFE_STRAIGHT, KNIFE_CURVED, KNIFE_BUTTERFLY, KNIFE_DUAL, KNIFE_WHIP
}

data class WeaponSpec(
    val id: String,
    val index: Int, // 1..57 matching human <-> alien counterpart 1:1
    val team: Team,
    val name: String,
    val counterpartName: String,
    val category: WeaponCategory,
    val modelStyle: WeaponModelStyle,
    val damage: Int,
    val fireRateRpm: Int,
    val magazineSize: Int,
    val reserveAmmo: Int,
    val reloadSeconds: Float,
    val rangeMeters: Float,
    val pellets: Int = 1,
    val spreadDeg: Float = 1.5f,
    val recoilKick: Float = 0.025f,
    val isAutomatic: Boolean = false,
    val hasScope: Boolean = false,
    val movementMultiplier: Float = 1.0f,
    val reloadStyleDescription: String
)

enum class AbilityType(
    val title: String,
    val shortLabel: String,
    val durationSeconds: Float,
    val cooldownSeconds: Float
) {
    // Humans
    ENEMY_DETECTION("Enemy Detection", "SCAN", 3f, 16f),
    BLOOD_SACRIFICE("Blood Sacrifice", "SACRIFICE", 20f, 30f),
    BLINDING_LIGHT("Blinding Light", "FLASH", 5f, 18f),
    INVIS_WALL_CLIMB("Phantom Climb", "CLOAK", 30f, 40f),
    GIANT_FORM("Giant Transformation", "GIANT", 60f, 75f),
    // Aliens
    MICRO_SWARM("Microscopic Swarm", "SWARM", 4f, 20f),
    GRAVITY_SLAM("Gravity Slam", "SLAM", 3f, 18f),
    THORN_ARMOR("Thorn Armor", "THORNS", 15f, 26f),
    STATIC_TELEPORT("Static Teleport", "BLINK", 6f, 14f),
    BIO_SIPHON("Bio-Siphon", "SIPHON", 8f, 22f)
}

data class CharacterSpec(
    val id: String,
    val name: String,
    val team: Team,
    val age: String,
    val gender: String,
    val origin: String,
    val physique: String,
    val backstory: String,
    val visualNotes: String,
    val ability: AbilityType,
    val abilitySummary: String,
    val baseSpeedMultiplier: Float = 1.0f,
    // Visual 3D avatar properties
    val heightScale: Float = 1.0f,
    val widthScale: Float = 1.0f,
    val primaryColorRgb: Triple<Float, Float, Float>,
    val secondaryColorRgb: Triple<Float, Float, Float>,
    val accentColorRgb: Triple<Float, Float, Float>
)

enum class InvasionSite(
    val code: String,
    val title: String,
    val objectiveTitle: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float
) {
    SITE_A(
        code = "A",
        title = "Site A — The Solar Array",
        objectiveTitle = "Pulse Beacon (Central Control Pylon)",
        x = 30f,
        y = 2.0f,
        z = -2f,
        radius = 5.5f
    ),
    SITE_B(
        code = "B",
        title = "Site B — The Bio-Core Lab",
        objectiveTitle = "Main Power Core",
        x = -28f,
        y = 0.0f,
        z = 0f,
        radius = 5.5f
    ),
    SITE_C(
        code = "C",
        title = "Site C — The Cargo Hangar",
        objectiveTitle = "Supply Beacon (Beneath Ramp)",
        x = 24f,
        y = 0.0f,
        z = -28f,
        radius = 5.5f
    )
}

object ProgressionMath {
    const val MAX_LEVEL = 80

    /** Strictly increasing XP required to advance from [level] to [level + 1]. */
    fun xpRequiredForLevel(level: Int): Long {
        if (level >= MAX_LEVEL) return 0L
        val safe = level.coerceAtLeast(1).toDouble()
        return (250.0 * safe.pow(1.65) + 150.0 * safe).toLong()
    }

    /** Total cumulative XP needed to reach [level] starting from Level 1. */
    fun cumulativeXpForLevel(level: Int): Long {
        val target = level.coerceIn(1, MAX_LEVEL)
        var total = 0L
        for (l in 1 until target) {
            total += xpRequiredForLevel(l)
        }
        return total
    }

    fun computeLevel(totalXp: Long): Int {
        var remaining = totalXp.coerceAtLeast(0L)
        var level = 1
        while (level < MAX_LEVEL) {
            val need = xpRequiredForLevel(level)
            if (remaining < need) break
            remaining -= need
            level++
        }
        return level
    }

    fun progressFraction(totalXp: Long): Float {
        val level = computeLevel(totalXp)
        if (level >= MAX_LEVEL) return 1f
        val levelStart = cumulativeXpForLevel(level)
        val need = xpRequiredForLevel(level).coerceAtLeast(1L)
        return ((totalXp - levelStart).coerceAtLeast(0L).toFloat() / need.toFloat()).coerceIn(0f, 1f)
    }

    fun xpIntoCurrentLevel(totalXp: Long): Long {
        val level = computeLevel(totalXp)
        if (level >= MAX_LEVEL) return 0L
        return (totalXp - cumulativeXpForLevel(level)).coerceAtLeast(0L)
    }
}

enum class CrosshairStyle(val label: String) {
    CROSS("Classic Cross"),
    DOT("Center Dot"),
    CIRCLE("Tactical Circle"),
    T_SHAPE("T-Shape")
}

enum class GraphicsQuality(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    ULTRA("Ultra")
}

enum class FireMode(val label: String) {
    MANUAL("Manual Fire"),
    AUTO("Auto-Fire")
}

data class GameSettings(
    // Graphics
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsLimit: Int = 60,
    val dynamicShadows: Boolean = true,
    val desertHaze: Boolean = true,
    val particleDensity: Float = 0.85f,
    // Crosshair
    val crosshairStyle: CrosshairStyle = CrosshairStyle.CROSS,
    val crosshairColorHex: Long = 0xFF22C55E,
    val crosshairSize: Float = 18f,
    val crosshairThickness: Float = 2.5f,
    val crosshairGap: Float = 5f,
    // Controls
    val fireMode: FireMode = FireMode.MANUAL,
    val leftHandedHud: Boolean = false,
    val buttonScale: Float = 1.0f,
    val gyroscopeAim: Boolean = false,
    val toggleAds: Boolean = true,
    // Sensitivity
    val lookSensitivity: Float = 1.0f,
    val adsSensitivity: Float = 0.6f,
    val verticalAxisMultiplier: Float = 0.85f,
    val invertYAxis: Boolean = false,
    // General
    val masterVolume: Float = 0.9f,
    val sfxVolume: Float = 0.9f,
    val voiceLinesEnabled: Boolean = true,
    val killFeedEnabled: Boolean = true,
    val showFpsCounter: Boolean = true,
    val region: String = "Auto"
)
