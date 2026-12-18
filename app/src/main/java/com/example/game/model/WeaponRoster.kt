package com.example.game.model

object WeaponRoster {

    private data class WeaponTemplate(
        val index: Int,
        val humanName: String,
        val alienName: String,
        val category: WeaponCategory,
        val style: WeaponModelStyle,
        val damage: Int,
        val rpm: Int,
        val mag: Int,
        val reserve: Int,
        val reloadSec: Float,
        val range: Float,
        val pellets: Int = 1,
        val spread: Float = 1.5f,
        val recoil: Float = 0.025f,
        val auto: Boolean = false,
        val scope: Boolean = false,
        val moveMult: Float = 1.0f
    )

    private val templates: List<WeaponTemplate> = listOf(
        // --- PISTOLS (1..10) ---
        WeaponTemplate(1, "Glock-18", "Skitter-3 Pulse Pistol", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 22, 400, 20, 120, 2.2f, 55f, spread = 2.0f, recoil = 0.022f, moveMult = 1.0f),
        WeaponTemplate(2, "USP-S", "Wraith-S Whisper Dart", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 29, 352, 12, 48, 2.2f, 65f, spread = 1.1f, recoil = 0.020f, moveMult = 1.0f),
        WeaponTemplate(3, "P2000", "Vex-20 Ion Sidearm", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 28, 352, 13, 52, 2.2f, 62f, spread = 1.3f, recoil = 0.021f, moveMult = 1.0f),
        WeaponTemplate(4, "P250", "Shard-5 Disruptor", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 31, 400, 13, 52, 2.2f, 58f, spread = 1.7f, recoil = 0.026f, moveMult = 1.0f),
        WeaponTemplate(5, "Dual Berettas", "Twin Mandibles", WeaponCategory.PISTOL, WeaponModelStyle.DUAL_PISTOL, 27, 500, 30, 120, 3.0f, 50f, spread = 2.6f, recoil = 0.025f, moveMult = 0.99f),
        WeaponTemplate(6, "Tec-9", "Swarm-9 Spitter", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 28, 500, 18, 90, 2.5f, 52f, spread = 2.4f, recoil = 0.028f, moveMult = 1.0f),
        WeaponTemplate(7, "Five-SeveN", "Piercer-7 Void Bolt", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 30, 400, 20, 100, 2.2f, 60f, spread = 1.6f, recoil = 0.024f, moveMult = 1.0f),
        WeaponTemplate(8, "CZ75-Auto", "Frenzy-A Mini-Ripper", WeaponCategory.PISTOL, WeaponModelStyle.PISTOL, 25, 600, 12, 36, 2.7f, 45f, spread = 2.8f, recoil = 0.030f, auto = true, moveMult = 0.99f),
        WeaponTemplate(9, "Desert Eagle", "Nova-Magnum", WeaponCategory.PISTOL, WeaponModelStyle.REVOLVER, 53, 267, 7, 35, 2.2f, 70f, spread = 1.4f, recoil = 0.055f, moveMult = 0.96f),
        WeaponTemplate(10, "R8 Revolver", "Star-Core Wheelgun", WeaponCategory.PISTOL, WeaponModelStyle.REVOLVER, 68, 120, 8, 24, 2.3f, 72f, spread = 1.1f, recoil = 0.060f, moveMult = 0.95f),

        // --- SMGs (11..17) ---
        WeaponTemplate(11, "MAC-10", "Chitter-10", WeaponCategory.SMG, WeaponModelStyle.SMG, 21, 800, 30, 120, 2.6f, 42f, spread = 3.2f, recoil = 0.020f, auto = true, moveMult = 1.0f),
        WeaponTemplate(12, "MP9", "Zephyr-9", WeaponCategory.SMG, WeaponModelStyle.SMG, 22, 857, 30, 120, 2.1f, 46f, spread = 2.8f, recoil = 0.019f, auto = true, moveMult = 1.0f),
        WeaponTemplate(13, "MP7", "Kestrel-7", WeaponCategory.SMG, WeaponModelStyle.SMG, 24, 750, 30, 120, 3.0f, 52f, spread = 2.1f, recoil = 0.020f, auto = true, moveMult = 0.96f),
        WeaponTemplate(14, "MP5-SD", "Hush-5", WeaponCategory.SMG, WeaponModelStyle.SMG, 23, 750, 30, 120, 2.9f, 52f, spread = 2.0f, recoil = 0.018f, auto = true, moveMult = 0.98f),
        WeaponTemplate(15, "UMP-45", "Thumper-45", WeaponCategory.SMG, WeaponModelStyle.SMG, 29, 666, 25, 100, 3.2f, 50f, spread = 2.4f, recoil = 0.026f, auto = true, moveMult = 0.96f),
        WeaponTemplate(16, "P90", "Hive-90", WeaponCategory.SMG, WeaponModelStyle.BULLPUP, 22, 857, 50, 100, 3.3f, 48f, spread = 2.7f, recoil = 0.018f, auto = true, moveMult = 0.96f),
        WeaponTemplate(17, "PP-Bizon", "Coil-64", WeaponCategory.SMG, WeaponModelStyle.SMG, 21, 750, 64, 128, 2.4f, 45f, spread = 3.0f, recoil = 0.019f, auto = true, moveMult = 0.98f),

        // --- RIFLES (18..24) ---
        WeaponTemplate(18, "Galil AR", "Dreg-AR", WeaponCategory.RIFLE, WeaponModelStyle.RIFLE, 30, 666, 35, 105, 3.0f, 80f, spread = 1.6f, recoil = 0.028f, auto = true, moveMult = 0.91f),
        WeaponTemplate(19, "FAMAS", "Tri-Burst Carbine", WeaponCategory.RIFLE, WeaponModelStyle.BULLPUP, 29, 666, 25, 100, 3.2f, 78f, spread = 1.5f, recoil = 0.026f, auto = true, moveMult = 0.92f),
        WeaponTemplate(20, "AK-47", "Valkyr-47", WeaponCategory.RIFLE, WeaponModelStyle.RIFLE, 38, 600, 30, 90, 2.5f, 95f, spread = 1.3f, recoil = 0.036f, auto = true, moveMult = 0.90f),
        WeaponTemplate(21, "M4A4", "Aegis-4", WeaponCategory.RIFLE, WeaponModelStyle.RIFLE, 34, 666, 30, 90, 3.1f, 95f, spread = 1.1f, recoil = 0.027f, auto = true, moveMult = 0.93f),
        WeaponTemplate(22, "M4A1-S", "Aegis-1S", WeaponCategory.RIFLE, WeaponModelStyle.RIFLE, 36, 600, 20, 80, 3.1f, 95f, spread = 0.95f, recoil = 0.022f, auto = true, moveMult = 0.93f),
        WeaponTemplate(23, "SG 553", "Viper-553", WeaponCategory.RIFLE, WeaponModelStyle.RIFLE, 35, 545, 30, 90, 2.8f, 105f, spread = 1.0f, recoil = 0.031f, auto = true, scope = true, moveMult = 0.89f),
        WeaponTemplate(24, "AUG", "Hawk-X", WeaponCategory.RIFLE, WeaponModelStyle.BULLPUP, 33, 600, 30, 90, 3.5f, 105f, spread = 0.95f, recoil = 0.024f, auto = true, scope = true, moveMult = 0.91f),

        // --- SNIPER RIFLES (25..28) ---
        WeaponTemplate(25, "SSG 08", "Wisp-08", WeaponCategory.SNIPER, WeaponModelStyle.SNIPER, 78, 48, 10, 90, 3.4f, 140f, spread = 0.25f, recoil = 0.055f, scope = true, moveMult = 0.96f),
        WeaponTemplate(26, "AWP", "Oblivion Lance", WeaponCategory.SNIPER, WeaponModelStyle.SNIPER, 115, 41, 5, 30, 3.6f, 160f, spread = 0.15f, recoil = 0.095f, scope = true, moveMult = 0.83f),
        WeaponTemplate(27, "G3SG1", "Reaper-G3", WeaponCategory.SNIPER, WeaponModelStyle.SNIPER, 68, 240, 20, 90, 4.2f, 145f, spread = 0.55f, recoil = 0.048f, auto = true, scope = true, moveMult = 0.86f),
        WeaponTemplate(28, "SCAR-20", "Sovereign-20", WeaponCategory.SNIPER, WeaponModelStyle.SNIPER, 68, 240, 20, 90, 3.1f, 145f, spread = 0.5f, recoil = 0.046f, auto = true, scope = true, moveMult = 0.86f),

        // --- SHOTGUNS (29..32) ---
        WeaponTemplate(29, "Nova", "Supernova Scatter", WeaponCategory.SHOTGUN, WeaponModelStyle.SHOTGUN, 17, 68, 8, 32, 3.2f, 28f, pellets = 8, spread = 6.2f, recoil = 0.065f, moveMult = 0.92f),
        WeaponTemplate(30, "XM1014", "Cluster-1014", WeaponCategory.SHOTGUN, WeaponModelStyle.SHOTGUN, 14, 171, 7, 32, 2.9f, 26f, pellets = 6, spread = 6.8f, recoil = 0.055f, auto = true, moveMult = 0.90f),
        WeaponTemplate(31, "Sawed-Off", "Stub-Flayer", WeaponCategory.SHOTGUN, WeaponModelStyle.SHOTGUN, 21, 71, 7, 32, 3.2f, 22f, pellets = 8, spread = 7.8f, recoil = 0.075f, moveMult = 0.92f),
        WeaponTemplate(32, "MAG-7", "Breach-7", WeaponCategory.SHOTGUN, WeaponModelStyle.SHOTGUN, 20, 71, 5, 32, 2.5f, 25f, pellets = 8, spread = 6.5f, recoil = 0.068f, moveMult = 0.94f),

        // --- MACHINE GUNS (33..34) ---
        WeaponTemplate(33, "M249", "Leviathan-249", WeaponCategory.MACHINE_GUN, WeaponModelStyle.LMG, 31, 750, 100, 200, 4.8f, 88f, spread = 2.4f, recoil = 0.030f, auto = true, moveMult = 0.82f),
        WeaponTemplate(34, "Negev", "Cyclone-Beam", WeaponCategory.MACHINE_GUN, WeaponModelStyle.LMG, 28, 800, 150, 300, 4.8f, 85f, spread = 2.1f, recoil = 0.022f, auto = true, moveMult = 0.78f),

        // --- SPECIAL (35) ---
        WeaponTemplate(35, "Zeus x27", "Synapse-27", WeaponCategory.SPECIAL, WeaponModelStyle.TASER, 120, 60, 1, 5, 2.8f, 12f, spread = 0.4f, recoil = 0.050f, moveMult = 0.96f),

        // --- KNIVES / MELEE (36..57) ---
        WeaponTemplate(36, "CT Knife", "Vanguard Plasma Edge", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 45, 110, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(37, "T Knife", "Marauder Bone Shiv", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 45, 110, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(38, "Bayonet", "Rail-Spike", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 48, 108, 1, 0, 0f, 4.0f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(39, "Bowie", "Titan Cleaver", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 52, 98, 1, 0, 0f, 4.2f, spread = 0f, recoil = 0.012f, moveMult = 1.06f),
        WeaponTemplate(40, "Butterfly", "Phase-Flipper", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_BUTTERFLY, 46, 115, 1, 0, 0f, 3.9f, spread = 0f, recoil = 0.01f, moveMult = 1.09f),
        WeaponTemplate(41, "Classic", "Primeval Fang", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 45, 110, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(42, "Falchion", "Crescent Harvester", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 47, 110, 1, 0, 0f, 3.9f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(43, "Flip", "Stinger Fold", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 45, 112, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.09f),
        WeaponTemplate(44, "Gut", "Ripper Hook", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 49, 104, 1, 0, 0f, 3.9f, spread = 0f, recoil = 0.01f, moveMult = 1.07f),
        WeaponTemplate(45, "Huntsman", "Apex Tanto", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 50, 102, 1, 0, 0f, 4.0f, spread = 0f, recoil = 0.01f, moveMult = 1.07f),
        WeaponTemplate(46, "Karambit", "Void Talon", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 47, 118, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(47, "Kukri", "Mantis Scythe", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 52, 100, 1, 0, 0f, 4.1f, spread = 0f, recoil = 0.012f, moveMult = 1.07f),
        WeaponTemplate(48, "M9 Bayonet", "Dread-Spike", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 50, 105, 1, 0, 0f, 4.1f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(49, "Navaja", "Pocket Shard", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 44, 115, 1, 0, 0f, 3.7f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(50, "Nomad", "Drifter Edge", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 46, 110, 1, 0, 0f, 3.9f, spread = 0f, recoil = 0.01f, moveMult = 1.08f),
        WeaponTemplate(51, "Paracord", "Tendril Wrap", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 45, 112, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.09f),
        WeaponTemplate(52, "Shadow Daggers", "Twin Fangs", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_DUAL, 42, 128, 1, 0, 0f, 3.6f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(53, "Skeleton", "Hollow Rib", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_BUTTERFLY, 45, 116, 1, 0, 0f, 3.8f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(54, "Stiletto", "Needle-Whip", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_WHIP, 46, 118, 1, 0, 0f, 4.1f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(55, "Survival", "Scavenger Saw", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 49, 104, 1, 0, 0f, 4.0f, spread = 0f, recoil = 0.01f, moveMult = 1.07f),
        WeaponTemplate(56, "Talon", "Raptor Claw", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_CURVED, 48, 116, 1, 0, 0f, 3.9f, spread = 0f, recoil = 0.01f, moveMult = 1.10f),
        WeaponTemplate(57, "Ursus", "Brute Wedge", WeaponCategory.MELEE, WeaponModelStyle.KNIFE_STRAIGHT, 51, 102, 1, 0, 0f, 4.0f, spread = 0f, recoil = 0.01f, moveMult = 1.07f)
    )

    private fun slug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    val humanWeapons: List<WeaponSpec> = templates.map { t ->
        WeaponSpec(
            id = "h_${slug(t.humanName)}",
            index = t.index,
            team = Team.HUMANS,
            name = t.humanName,
            counterpartName = t.alienName,
            category = t.category,
            modelStyle = t.style,
            damage = t.damage,
            fireRateRpm = t.rpm,
            magazineSize = t.mag,
            reserveAmmo = t.reserve,
            reloadSeconds = t.reloadSec,
            rangeMeters = t.range,
            pellets = t.pellets,
            spreadDeg = t.spread,
            recoilKick = t.recoil,
            isAutomatic = t.auto,
            hasScope = t.scope,
            movementMultiplier = t.moveMult,
            reloadStyleDescription = if (t.category == WeaponCategory.MELEE) {
                "Tactical blade flourish"
            } else {
                "Mechanical magazine eject & bolt rack"
            }
        )
    }

    val alienWeapons: List<WeaponSpec> = templates.map { t ->
        WeaponSpec(
            id = "a_${slug(t.alienName)}",
            index = t.index,
            team = Team.ALIENS,
            name = t.alienName,
            counterpartName = t.humanName,
            category = t.category,
            modelStyle = t.style,
            damage = t.damage,
            fireRateRpm = t.rpm,
            magazineSize = t.mag,
            reserveAmmo = t.reserve,
            reloadSeconds = t.reloadSec,
            rangeMeters = t.range,
            pellets = t.pellets,
            spreadDeg = t.spread,
            recoilKick = t.recoil,
            isAutomatic = t.auto,
            hasScope = t.scope,
            movementMultiplier = t.moveMult,
            reloadStyleDescription = if (t.category == WeaponCategory.MELEE) {
                "Plasma arc edge recharge sweep"
            } else {
                "Hovering bio-core levitation & magnetic plasma lock"
            }
        )
    }

    fun forTeam(team: Team): List<WeaponSpec> =
        if (team == Team.HUMANS) humanWeapons else alienWeapons

    fun byId(id: String?): WeaponSpec =
        humanWeapons.firstOrNull { it.id == id }
            ?: alienWeapons.firstOrNull { it.id == id }
            ?: humanWeapons[20] // M4A4 default

    fun defaultPrimaryFor(team: Team): WeaponSpec =
        if (team == Team.HUMANS) humanWeapons[20] else alienWeapons[20] // M4A4 / Aegis-4

    fun defaultSidearmFor(team: Team): WeaponSpec =
        if (team == Team.HUMANS) humanWeapons[0] else alienWeapons[0] // Glock-18 / Skitter-3

    fun defaultMeleeFor(team: Team): WeaponSpec =
        if (team == Team.HUMANS) humanWeapons[35] else alienWeapons[35] // CT Knife / Vanguard Plasma Edge
}
