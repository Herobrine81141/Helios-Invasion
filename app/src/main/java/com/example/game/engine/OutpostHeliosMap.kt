package com.example.game.engine

import com.example.game.model.InvasionSite
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class MapBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val a: Float = 1.0f,
    val solid: Boolean = true,
    val walkableTop: Boolean = true,
    val shieldGate: Boolean = false, // Nanos swarm can pass straight through!
    val emissive: Boolean = false,
    val zoneLabel: String = ""
) {
    val cx get() = (minX + maxX) * 0.5f
    val cy get() = (minY + maxY) * 0.5f
    val cz get() = (minZ + maxZ) * 0.5f
    val sx get() = maxX - minX
    val sy get() = maxY - minY
    val sz get() = maxZ - minZ
}

/**
 * Full 3D architectural layout for OUTPOST HELIOS:
 * - South (z > 24): Alien Drop Zone canyon with red drop pods
 * - North (z < -24): Human Command Bunker fortified base
 * - Center (-12..12): Sunken Middle Courtyard with connecting ramps
 * - Narrow Maintenance Tunnels (flanking corridors + energy shield gates for Nanos swarm)
 * - East (Site A): The Solar Array — elevated courtyard, giant solar panels, glass catwalks, Central Control Pylon
 * - West (Site B): The Bio-Core Lab — indoor circular containment chamber, glass tubes, heavy blast doors, Main Power Core
 * - North-East (Site C): The Cargo Hangar — vertical industrial bay, shipping containers, parked dropship, crane walkway, loading ramp, Supply Beacon beneath ramp
 */
object OutpostHeliosMap {
    const val HALF_SIZE = 54f

    val humanSpawns = listOf(
        Triple(-6f, 0f, -40f),
        Triple(-3f, 0f, -42f),
        Triple(0f, 0f, -40f),
        Triple(3f, 0f, -42f),
        Triple(6f, 0f, -40f)
    )

    val alienSpawns = listOf(
        Triple(-6f, 0f, 40f),
        Triple(-3f, 0f, 42f),
        Triple(0f, 0f, 40f),
        Triple(3f, 0f, 42f),
        Triple(6f, 0f, 40f)
    )

    val boxes: List<MapBox> by lazy { buildGeometry() }

    private fun box(
        cx: Float, baseY: Float, cz: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        solid: Boolean = true,
        walkableTop: Boolean = true,
        shieldGate: Boolean = false,
        emissive: Boolean = false,
        zone: String = ""
    ) = MapBox(
        minX = cx - w * 0.5f, minY = baseY, minZ = cz - d * 0.5f,
        maxX = cx + w * 0.5f, maxY = baseY + h, maxZ = cz + d * 0.5f,
        r = r, g = g, b = b, a = a,
        solid = solid, walkableTop = walkableTop, shieldGate = shieldGate,
        emissive = emissive, zoneLabel = zone
    )

    private fun buildGeometry(): List<MapBox> {
        val list = mutableListOf<MapBox>()

        // Desert research station floor (warm sandstone)
        list += box(0f, -1.0f, 0f, 114f, 1.0f, 114f, 0.72f, 0.56f, 0.39f, zone = "Outpost Helios")

        // Perimeter canyon cliffs / walls
        list += box(0f, 0f, -54f, 112f, 16f, 3f, 0.52f, 0.36f, 0.25f)
        list += box(0f, 0f, 54f, 112f, 16f, 3f, 0.46f, 0.28f, 0.21f)
        list += box(-54f, 0f, 0f, 3f, 16f, 112f, 0.50f, 0.34f, 0.24f)
        list += box(54f, 0f, 0f, 3f, 16f, 112f, 0.50f, 0.34f, 0.24f)

        // ============================================================
        // 1. ALIEN DROP ZONE (South Canyon, z = 28..48) — RED accents
        // ============================================================
        list += box(0f, -0.02f, 40f, 28f, 0.06f, 18f, 0.34f, 0.22f, 0.20f, zone = "Alien Drop Zone")
        // Canyon rock spires
        list += box(-18f, 0f, 36f, 8f, 9f, 14f, 0.42f, 0.25f, 0.20f)
        list += box(18f, 0f, 36f, 8f, 9f, 14f, 0.42f, 0.25f, 0.20f)
        list += box(-26f, 0f, 44f, 12f, 12f, 10f, 0.38f, 0.22f, 0.18f)
        list += box(26f, 0f, 44f, 12f, 12f, 10f, 0.38f, 0.22f, 0.18f)
        // Crashed alien drop pods with glowing crimson cores
        for (px in listOf(-9f, 9f, -1f)) {
            val pz = if (px == -1f) 46f else 36f
            list += box(px, 0f, pz, 3.2f, 4.2f, 3.2f, 0.14f, 0.12f, 0.15f)
            list += box(px, 0.8f, pz, 3.4f, 1.4f, 1.2f, 0.95f, 0.16f, 0.22f, solid = false, emissive = true)
            list += box(px, 0.8f, pz, 1.2f, 1.4f, 3.4f, 0.95f, 0.16f, 0.22f, solid = false, emissive = true)
        }
        // Drop zone beacon arch
        list += box(-7f, 0f, 27f, 1.4f, 6f, 1.4f, 0.18f, 0.16f, 0.18f)
        list += box(7f, 0f, 27f, 1.4f, 6f, 1.4f, 0.18f, 0.16f, 0.18f)
        list += box(0f, 5.2f, 27f, 16f, 0.9f, 1.2f, 0.88f, 0.18f, 0.24f, emissive = true)

        // ============================================================
        // 2. HUMAN COMMAND BUNKER (North, z = -48..-28) — BLUE accents
        // ============================================================
        list += box(0f, -0.02f, -40f, 30f, 0.06f, 18f, 0.30f, 0.34f, 0.40f, zone = "Human Command Bunker")
        // Reinforced bunker walls & roof overhang
        list += box(-16f, 0f, -40f, 3f, 7f, 20f, 0.25f, 0.30f, 0.37f)
        list += box(16f, 0f, -40f, 3f, 7f, 20f, 0.25f, 0.30f, 0.37f)
        list += box(0f, 6.2f, -43f, 34f, 1.2f, 12f, 0.22f, 0.27f, 0.34f)
        // Tactical bunker cover barriers with blue LED trim
        list += box(-6f, 0f, -31f, 5.5f, 1.5f, 1.1f, 0.26f, 0.32f, 0.40f)
        list += box(-6f, 1.35f, -31f, 5.6f, 0.22f, 1.2f, 0.13f, 0.59f, 0.95f, solid = false, emissive = true)
        list += box(6f, 0f, -31f, 5.5f, 1.5f, 1.1f, 0.26f, 0.32f, 0.40f)
        list += box(6f, 1.35f, -31f, 5.6f, 0.22f, 1.2f, 0.13f, 0.59f, 0.95f, solid = false, emissive = true)
        // Bunker floodlight towers
        list += box(-11f, 0f, -29f, 0.8f, 8f, 0.8f, 0.20f, 0.24f, 0.30f)
        list += box(-11f, 7.6f, -29f, 1.6f, 0.8f, 1.6f, 0.22f, 0.72f, 0.98f, solid = false, emissive = true)
        list += box(11f, 0f, -29f, 0.8f, 8f, 0.8f, 0.20f, 0.24f, 0.30f)
        list += box(11f, 7.6f, -29f, 1.6f, 0.8f, 1.6f, 0.22f, 0.72f, 0.98f, solid = false, emissive = true)

        // ============================================================
        // 3. SUNKEN MIDDLE COURTYARD (Center, -12..12)
        // ============================================================
        list += box(0f, -0.02f, 0f, 26f, 0.05f, 26f, 0.58f, 0.45f, 0.33f, zone = "Middle Courtyard")
        // Recessed step borders & mid cover crates
        list += box(0f, 0f, 0f, 4.2f, 1.8f, 4.2f, 0.40f, 0.36f, 0.32f)
        list += box(0f, 1.8f, 0f, 2.2f, 1.3f, 2.2f, 0.32f, 0.36f, 0.42f)
        list += box(-9f, 0f, 7f, 2.6f, 2.0f, 2.6f, 0.44f, 0.38f, 0.30f)
        list += box(9f, 0f, -7f, 2.6f, 2.0f, 2.6f, 0.44f, 0.38f, 0.30f)
        list += box(-9f, 0f, -8f, 3.0f, 1.4f, 1.2f, 0.34f, 0.37f, 0.42f)
        list += box(9f, 0f, 8f, 3.0f, 1.4f, 1.2f, 0.34f, 0.37f, 0.42f)
        // Courtyard overhead walkways
        list += box(0f, 5.2f, -15f, 26f, 0.5f, 2.0f, 0.28f, 0.33f, 0.40f)
        list += box(0f, 5.2f, 15f, 26f, 0.5f, 2.0f, 0.28f, 0.33f, 0.40f)

        // ============================================================
        // 4. NARROW MAINTENANCE TUNNELS (flanking links + Shield Gates)
        // ============================================================
        // West Tunnel (links Drop Zone <-> Bio-Core Lab <-> Bunker)
        list += box(-18f, 0f, 17f, 1.2f, 4.2f, 14f, 0.30f, 0.30f, 0.33f, zone = "Maintenance Tunnel")
        list += box(-12f, 0f, 17f, 1.2f, 4.2f, 14f, 0.30f, 0.30f, 0.33f)
        list += box(-15f, 4.0f, 17f, 7.2f, 0.6f, 14f, 0.24f, 0.25f, 0.28f)
        // East Tunnel (links Drop Zone <-> Solar Array)
        list += box(18f, 0f, 17f, 1.2f, 4.2f, 14f, 0.30f, 0.30f, 0.33f, zone = "Maintenance Tunnel")
        list += box(12f, 0f, 17f, 1.2f, 4.2f, 14f, 0.30f, 0.30f, 0.33f)
        list += box(15f, 4.0f, 17f, 7.2f, 0.6f, 14f, 0.24f, 0.25f, 0.28f)
        // Narrow North Maintenance Tunnel (Bunker <-> Bio-Core)
        list += box(-18f, 0f, -18f, 1.2f, 4.2f, 13f, 0.30f, 0.30f, 0.33f, zone = "Maintenance Tunnel")
        list += box(-12f, 0f, -18f, 1.2f, 4.2f, 13f, 0.30f, 0.30f, 0.33f)
        list += box(-15f, 4.0f, -18f, 7.2f, 0.6f, 13f, 0.24f, 0.25f, 0.28f)
        // Energy Shield Gates (solid to normal players & bullets, passable by Nanos Swarm!)
        list += box(-15f, 0f, 12f, 4.6f, 3.8f, 0.25f, 0.16f, 0.72f, 0.98f, a = 0.36f, shieldGate = true, emissive = true)
        list += box(15f, 0f, 12f, 4.6f, 3.8f, 0.25f, 0.16f, 0.72f, 0.98f, a = 0.36f, shieldGate = true, emissive = true)

        // ============================================================
        // 5. SITE A — THE SOLAR ARRAY (East, centered around 30, 2, -2)
        // ============================================================
        // Elevated courtyard platform
        list += box(30f, 0f, -2f, 22f, 2.0f, 22f, 0.44f, 0.46f, 0.50f, zone = "Site A: Solar Array")
        // Steps/ramp leading up from Middle Courtyard
        list += box(18f, 0f, -2f, 2.4f, 0.7f, 6f, 0.42f, 0.44f, 0.48f)
        list += box(19.6f, 0f, -2f, 1.6f, 1.35f, 6f, 0.42f, 0.44f, 0.48f)
        // Glass catwalks suspended over courtyard edges
        list += box(22f, 4.5f, -2f, 12f, 0.28f, 2.6f, 0.45f, 0.85f, 0.98f, a = 0.52f, emissive = true)
        list += box(30f, 4.5f, 9f, 18f, 0.28f, 2.4f, 0.45f, 0.85f, 0.98f, a = 0.52f, emissive = true)
        // Giant solar panels (deep photovoltaic blue-slate frames)
        for (sz in listOf(-10f, 6f)) {
            list += box(38f, 2f, sz, 1.1f, 4.5f, 1.1f, 0.22f, 0.25f, 0.30f)
            list += box(38f, 5.2f, sz, 5.5f, 0.35f, 8.2f, 0.08f, 0.22f, 0.48f)
            list += box(38f, 5.58f, sz, 5.1f, 0.1f, 7.8f, 0.14f, 0.46f, 0.82f, solid = false, emissive = true)
        }
        // Central Control Pylon (Site A Objective!)
        list += box(30f, 2.0f, -2f, 2.2f, 6.2f, 2.2f, 0.18f, 0.22f, 0.30f, zone = "Central Control Pylon")
        list += box(30f, 4.5f, -2f, 2.5f, 1.2f, 2.5f, 0.98f, 0.72f, 0.15f, solid = false, emissive = true)

        // ============================================================
        // 6. SITE B — THE BIO-CORE LAB (West, centered around -28, 0, 0)
        // ============================================================
        list += box(-28f, -0.02f, 0f, 24f, 0.06f, 24f, 0.18f, 0.24f, 0.28f, zone = "Site B: Bio-Core Lab")
        // Circular containment chamber perimeter walls (8 angled segments approximated as octagonal ring)
        val radius = 11.5f
        for (i in 0 until 8) {
            if (i == 0 || i == 4) continue // heavy blast door openings East/West
            val angle = i * (Math.PI / 4.0).toFloat()
            val wx = -28f + cos(angle) * radius
            val wz = sin(angle) * radius
            list += box(wx, 0f, wz, 5.4f, 6.8f, 5.4f, 0.22f, 0.28f, 0.34f)
        }
        // Heavy blast door frames
        list += box(-16.5f, 0f, -4.5f, 1.8f, 6.8f, 3.0f, 0.15f, 0.18f, 0.22f)
        list += box(-16.5f, 0f, 4.5f, 1.8f, 6.8f, 3.0f, 0.15f, 0.18f, 0.22f)
        list += box(-16.5f, 5.6f, 0f, 1.8f, 1.2f, 12f, 0.15f, 0.18f, 0.22f)
        // Glass containment tubes (glowing cyan bio chambers)
        for (pos in listOf(-33f to -5f, -33f to 5f, -23f to -5f, -23f to 5f)) {
            list += box(pos.first, 0f, pos.second, 1.8f, 0.8f, 1.8f, 0.18f, 0.22f, 0.26f)
            list += box(pos.first, 0.8f, pos.second, 1.35f, 4.2f, 1.35f, 0.08f, 0.88f, 0.78f, a = 0.48f, emissive = true)
            list += box(pos.first, 5.0f, pos.second, 1.8f, 0.7f, 1.8f, 0.18f, 0.22f, 0.26f)
        }
        // Lab ceiling
        list += box(-28f, 6.8f, 0f, 22f, 0.7f, 22f, 0.14f, 0.18f, 0.22f)
        // Main Power Core (Site B Objective!)
        list += box(-28f, 0f, 0f, 2.4f, 5.8f, 2.4f, 0.06f, 0.85f, 0.92f, a = 0.75f, emissive = true, zone = "Main Power Core")
        list += box(-28f, 0f, 0f, 3.4f, 0.7f, 3.4f, 0.18f, 0.22f, 0.28f)

        // ============================================================
        // 7. SITE C — THE CARGO HANGAR (North-East, centered 24, 0, -28)
        // ============================================================
        list += box(24f, -0.02f, -28f, 26f, 0.06f, 26f, 0.28f, 0.28f, 0.30f, zone = "Site C: Cargo Hangar")
        // Stacked industrial shipping containers
        list += box(33f, 0f, -22f, 4.2f, 3.0f, 8.2f, 0.72f, 0.34f, 0.14f)
        list += box(33f, 3.0f, -22f, 4.2f, 3.0f, 8.2f, 0.16f, 0.42f, 0.56f)
        list += box(15f, 0f, -34f, 4.0f, 3.0f, 7.6f, 0.24f, 0.48f, 0.36f)
        list += box(20f, 0f, -39f, 7.5f, 3.0f, 3.8f, 0.68f, 0.48f, 0.16f)
        // Parked Transport Dropship hull
        list += box(28f, 1.2f, -36f, 10f, 3.2f, 6.2f, 0.32f, 0.36f, 0.42f)
        list += box(28f, 4.4f, -36f, 6.2f, 1.5f, 4.0f, 0.24f, 0.29f, 0.36f)
        list += box(22.5f, 2.2f, -36f, 3.2f, 1.2f, 3.0f, 0.14f, 0.64f, 0.96f, emissive = true) // cockpit canopy
        list += box(34f, 1.8f, -32f, 3.6f, 1.2f, 2.4f, 0.26f, 0.30f, 0.35f) // wing engine
        list += box(34f, 1.8f, -40f, 3.6f, 1.2f, 2.4f, 0.26f, 0.30f, 0.35f)
        // Upper Crane Walkway
        list += box(24f, 6.5f, -28f, 24f, 0.45f, 3.0f, 0.65f, 0.52f, 0.12f)
        list += box(13f, 0f, -28f, 1.2f, 7.0f, 1.2f, 0.22f, 0.24f, 0.26f)
        list += box(35f, 0f, -28f, 1.2f, 7.0f, 1.2f, 0.22f, 0.24f, 0.26f)
        // Loading Ramp covering the Supply Beacon beneath!
        list += box(24f, 2.4f, -28f, 7.0f, 0.45f, 8.0f, 0.36f, 0.38f, 0.40f)
        list += box(21f, 0f, -28f, 0.8f, 2.4f, 0.8f, 0.25f, 0.27f, 0.30f)
        list += box(27f, 0f, -28f, 0.8f, 2.4f, 0.8f, 0.25f, 0.27f, 0.30f)
        // Supply Beacon beneath the ramp (Site C Objective!)
        list += box(24f, 0f, -28f, 1.8f, 1.8f, 1.8f, 0.98f, 0.68f, 0.12f, emissive = true, zone = "Supply Beacon")

        return list
    }

    fun nearestSite(x: Float, z: Float): InvasionSite? =
        InvasionSite.entries.firstOrNull { site ->
            val dx = x - site.x
            val dz = z - site.z
            dx * dx + dz * dz <= site.radius * site.radius
        }

    fun floorHeightAt(x: Float, y: Float, z: Float): Float {
        var highest = 0f
        for (b in boxes) {
            if (!b.solid || !b.walkableTop) continue
            if (x in (b.minX - 0.35f)..(b.maxX + 0.35f) && z in (b.minZ - 0.35f)..(b.maxZ + 0.35f)) {
                if (b.maxY <= y + 0.95f && b.maxY > highest) {
                    highest = b.maxY
                }
            }
        }
        return highest
    }

    fun isBlocked(x: Float, y: Float, z: Float, radius: Float = 0.42f, height: Float = 1.75f, canPassShields: Boolean = false): Boolean {
        if (abs(x) > HALF_SIZE - 2.0f || abs(z) > HALF_SIZE - 2.0f) return true
        for (b in boxes) {
            if (!b.solid) continue
            if (canPassShields && b.shieldGate) continue
            if (y + height <= b.minY + 0.05f || y >= b.maxY - 0.05f) continue
            if (x + radius > b.minX && x - radius < b.maxX && z + radius > b.minZ && z - radius < b.maxZ) {
                return true
            }
        }
        return false
    }

    /** Returns distance to nearest wall hit along ray (ox,oy,oz) + t*(dx,dy,dz), or maxDist if clear. */
    fun raycastWallDistance(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        ignoreShieldGates: Boolean = false
    ): Float {
        var closest = maxDist
        for (b in boxes) {
            if (!b.solid) continue
            if (ignoreShieldGates && b.shieldGate) continue
            val t = rayAabbIntersect(ox, oy, oz, dx, dy, dz, b)
            if (t != null && t >= 0f && t < closest) {
                closest = t
            }
        }
        return closest
    }

    fun hasLineOfSight(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 0.05f) return true
        val hitDist = raycastWallDistance(x1, y1, z1, dx / dist, dy / dist, dz / dist, dist)
        return hitDist >= dist - 0.25f
    }

    private fun rayAabbIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        b: MapBox
    ): Float? {
        var tmin = -Float.MAX_VALUE
        var tmax = Float.MAX_VALUE

        fun slab(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) {
                return o in mn..mx
            }
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            return tmax >= tmin
        }

        if (!slab(ox, dx, b.minX, b.maxX)) return null
        if (!slab(oy, dy, b.minY, b.maxY)) return null
        if (!slab(oz, dz, b.minZ, b.maxZ)) return null
        if (tmax < 0f) return null
        return if (tmin >= 0f) tmin else tmax
    }
}
