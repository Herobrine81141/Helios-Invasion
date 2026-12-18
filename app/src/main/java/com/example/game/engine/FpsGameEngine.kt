package com.example.game.engine

import com.example.game.model.AbilityType
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.InvasionSite
import com.example.game.model.Team
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponRoster
import com.example.game.model.WeaponSpec
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class SatelliteStatus { NONE, PLANTED, DESTROYED, DETONATED }

enum class MatchPhase { PLAYING, ALIENS_WIN, HUMANS_WIN }

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val killerTeam: Team,
    val weaponName: String,
    val victimName: String,
    val victimTeam: Team,
    val timestampMs: Long
)

data class Combatant(
    val id: String,
    val name: String,
    val team: Team,
    val character: CharacterSpec,
    var weapon: WeaponSpec,
    val isLocalPlayer: Boolean,
    val isBot: Boolean,
    var x: Float,
    var y: Float,
    var z: Float,
    var vy: Float = 0f,
    var yaw: Float = 0f, // degrees; 0 = +Z, 180 = -Z
    var pitch: Float = 0f,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    var alive: Boolean = true,
    var kills: Int = 0,
    var deaths: Int = 0,
    var walkCycle: Float = 0f,
    var fireCooldown: Float = 0f,
    var reloadTimer: Float = 0f,
    var ammoInMag: Int = 30,
    var reserveAmmo: Int = 90,
    var abilityActiveTimer: Float = 0f,
    var abilityCooldownTimer: Float = 0f,
    var speedBoostTimer: Float = 0f,
    var speedBoostFactor: Float = 1.0f,
    var slowTimer: Float = 0f,
    var slowFactor: Float = 1.0f,
    var stunTimer: Float = 0f,
    var blindTimer: Float = 0f,
    var blindIntensity: Float = 0f,
    var damageBuffTimer: Float = 0f,
    var damageBuffMultiplier: Float = 1.0f,
    var revealedTimer: Float = 0f,
    var airborneSlamTimer: Float = 0f,
    var grabbedById: String? = null,
    var grabbedTargetId: String? = null,
    var botStrafeDir: Float = 1f,
    var botDecisionTimer: Float = 0f,
    var botTargetSite: InvasionSite = InvasionSite.SITE_A,
    var isWallClimbing: Boolean = false
) {
    val isInvisible: Boolean get() = character.ability == AbilityType.INVIS_WALL_CLIMB && abilityActiveTimer > 0f
    val isGiant: Boolean get() = character.ability == AbilityType.GIANT_FORM && abilityActiveTimer > 0f
    val isSwarm: Boolean get() = character.ability == AbilityType.MICRO_SWARM && abilityActiveTimer > 0f
    val hasThornArmor: Boolean get() = character.ability == AbilityType.THORN_ARMOR && abilityActiveTimer > 0f
    val canWallClimb: Boolean get() = character.ability == AbilityType.INVIS_WALL_CLIMB && abilityActiveTimer > 0f
    val renderScale: Float get() = if (isGiant) 2.0f else if (airborneSlamTimer > 0f) 1.35f else 1.0f
    val effectiveMoveSpeed: Float get() {
        var mult = character.baseSpeedMultiplier * weapon.movementMultiplier
        if (isInvisible) mult *= 1.30f // Lacy +30% speed
        if (hasThornArmor) mult *= 0.85f // Qolqas -15% speed
        if (speedBoostTimer > 0f) mult *= speedBoostFactor
        if (slowTimer > 0f) mult *= slowFactor
        if (stunTimer > 0f) mult = 0f
        return mult
    }
    val effectiveDamageMult: Float get() {
        var mult = 1.0f
        if (damageBuffTimer > 0f) mult *= damageBuffMultiplier // Bastawesy +30%
        if (isInvisible) mult *= 0.90f // Lacy -10%
        return mult
    }
}

data class TracerBolt(
    val x1: Float, val y1: Float, val z1: Float,
    val x2: Float, val y2: Float, val z2: Float,
    val r: Float, val g: Float, val b: Float,
    var life: Float = 0.14f
)

data class FlashOrb(
    var x: Float, var y: Float, var z: Float,
    val vx: Float, val vy: Float, val vz: Float,
    val ownerId: String,
    val ownerTeam: Team,
    var fuse: Float = 0.65f,
    var exploded: Boolean = false
)

data class LightningTrail(
    val x1: Float, val z1: Float,
    val x2: Float, val z2: Float,
    val ownerTeam: Team,
    val ownerId: String,
    var life: Float = 6.0f
)

data class ShockwaveRing(
    val x: Float, val y: Float, val z: Float,
    var radius: Float = 0.5f,
    val maxRadius: Float = 10f,
    var life: Float = 0.65f
)

data class BioTether(
    val sourceId: String,
    val targetId: String,
    var life: Float = 8.0f,
    var tickAccumulator: Float = 0f
)

data class HudSnapshot(
    val phase: MatchPhase = MatchPhase.PLAYING,
    val bannerText: String = "",
    val skyPurpleProgress: Float = 0f,
    val localTeam: Team = Team.HUMANS,
    val localCharacterName: String = "Vanel",
    val localAbility: AbilityType = AbilityType.ENEMY_DETECTION,
    val abilityActiveRemaining: Float = 0f,
    val abilityCooldownRemaining: Float = 0f,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val alive: Boolean = true,
    val kills: Int = 0,
    val deaths: Int = 0,
    val weaponName: String = "M4A4",
    val weaponCategory: WeaponCategory = WeaponCategory.RIFLE,
    val ammoInMag: Int = 30,
    val magazineSize: Int = 30,
    val reserveAmmo: Int = 90,
    val isReloading: Boolean = false,
    val isScoped: Boolean = false,
    val isCrouching: Boolean = false,
    val isWallClimbing: Boolean = false,
    val isSwarm: Boolean = false,
    val isInvisible: Boolean = false,
    val isGiant: Boolean = false,
    val hasGrabbedEnemy: Boolean = false,
    val nearbyGrabbableEnemy: Boolean = false,
    val damageBuffActive: Boolean = false,
    val thornArmorActive: Boolean = false,
    val bioSiphonActive: Boolean = false,
    val blindedAlpha: Float = 0f,
    val stunnedRemaining: Float = 0f,
    val damageFlashAlpha: Float = 0f,
    val hitMarkerAlpha: Float = 0f,
    val statusNotice: String = "",
    val humansAlive: Int = 5,
    val aliensAlive: Int = 5,
    val currentZoneName: String = "Human Command Bunker",
    val nearSite: InvasionSite? = null,
    val satelliteStatus: SatelliteStatus = SatelliteStatus.NONE,
    val satelliteSite: InvasionSite? = null,
    val satelliteCountdownSec: Float = 35f,
    val satelliteHp: Float = 100f,
    val satelliteMaxHp: Float = 100f,
    val plantProgress: Float = 0f,
    val destroyProgress: Float = 0f,
    val radarDots: List<RadarDot> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val playerPitch: Float = 0f,
    val enemiesRevealed: Boolean = false,
    val autoFireTargetLocked: Boolean = false
)

data class RadarDot(
    val x: Float,
    val z: Float,
    val isTeamHuman: Boolean,
    val isLocal: Boolean,
    val isRevealedEnemy: Boolean,
    val name: String
)

class FpsGameEngine(
    private val audio: FpsAudioEngine,
    private val onMatchEnded: (won: Boolean, kills: Int, xpEarned: Long, winnerTeam: Team, reason: String) -> Unit = { _, _, _, _, _ -> },
    private val onSatelliteChanged: (state: String, siteCode: String, plantTimeMs: Long) -> Unit = { _, _, _ -> }
) {
    val combatants = mutableListOf<Combatant>()
    val tracers = mutableListOf<TracerBolt>()
    val flashOrbs = mutableListOf<FlashOrb>()
    val lightningTrails = mutableListOf<LightningTrail>()
    val shockwaves = mutableListOf<ShockwaveRing>()
    var activeBioTether: BioTether? = null
    val killFeed = mutableListOf<KillFeedEntry>()

    var localPlayer: Combatant? = null
    var phase: MatchPhase = MatchPhase.PLAYING
    var bannerText: String = ""
    var skyPurpleProgress: Float = 0f

    var satelliteStatus: SatelliteStatus = SatelliteStatus.NONE
    var satelliteSite: InvasionSite? = null
    var satelliteCountdownSec: Float = SATELLITE_COUNTDOWN_DURATION
    var satelliteHp: Float = 100f
    var satelliteBeepAccum: Float = 0f
    var plantProgress: Float = 0f
    var destroyProgress: Float = 0f

    // Player live inputs
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f
    @Volatile var firingHeld: Boolean = false
    @Volatile var plantHeld: Boolean = false
    @Volatile var destroyHeld: Boolean = false
    @Volatile var crouchToggled: Boolean = false
    @Volatile var scopedToggled: Boolean = false
    @Volatile var autoFireEnabled: Boolean = false

    var muzzleFlashTimer: Float = 0f
    var recoilOffset: Float = 0f
    var damageFlashAlpha: Float = 0f
    var hitMarkerAlpha: Float = 0f
    var statusNotice: String = ""
    var statusNoticeTimer: Float = 0f
    var matchElapsedSec: Float = 0f

    private var nextKillId = 1L
    private var endCallbackFired = false
    private val lock = Any()

    companion object {
        const val SATELLITE_COUNTDOWN_DURATION = 35f
        const val PLANT_DURATION = 2.2f
        const val DESTROY_DURATION = 2.5f
    }

    fun startNewMatch(
        localDisplayName: String,
        localTeam: Team,
        localCharId: String,
        localWeaponId: String
    ) {
        synchronized(lock) {
            combatants.clear()
            tracers.clear()
            flashOrbs.clear()
            lightningTrails.clear()
            shockwaves.clear()
            killFeed.clear()
            activeBioTether = null

            phase = MatchPhase.PLAYING
            bannerText = ""
            skyPurpleProgress = 0f
            satelliteStatus = SatelliteStatus.NONE
            satelliteSite = null
            satelliteCountdownSec = SATELLITE_COUNTDOWN_DURATION
            satelliteHp = 100f
            plantProgress = 0f
            destroyProgress = 0f
            endCallbackFired = false
            matchElapsedSec = 0f
            scopedToggled = false
            crouchToggled = false
            damageFlashAlpha = 0f
            hitMarkerAlpha = 0f
            statusNotice = ""
            statusNoticeTimer = 0f

            val chosenHumanChar = if (localTeam == Team.HUMANS) CharacterRoster.byId(localCharId) else null
            val chosenAlienChar = if (localTeam == Team.ALIENS) CharacterRoster.byId(localCharId) else null

            // Build exact 5 Armed Humans Force squad (Vanel, Bastawesy, Narlos, Lacy, Zanfort)
            CharacterRoster.humans.forEachIndexed { idx, spec ->
                val isLocal = chosenHumanChar?.id == spec.id
                val sp = OutpostHeliosMap.humanSpawns[idx % OutpostHeliosMap.humanSpawns.size]
                val w = if (isLocal) WeaponRoster.byId(localWeaponId) else WeaponRoster.humanWeapons[(20 + idx) % WeaponRoster.humanWeapons.size]
                val c = Combatant(
                    id = if (isLocal) "local" else "bot_h_${spec.id}",
                    name = if (isLocal) localDisplayName else spec.name,
                    team = Team.HUMANS,
                    character = spec,
                    weapon = w,
                    isLocalPlayer = isLocal,
                    isBot = !isLocal,
                    x = sp.first, y = sp.second, z = sp.third,
                    yaw = 0f, // facing South toward courtyard / Drop Zone
                    ammoInMag = w.magazineSize,
                    reserveAmmo = w.reserveAmmo,
                    botTargetSite = InvasionSite.entries[idx % 3]
                )
                combatants += c
                if (isLocal) localPlayer = c
            }

            // Build exact 5 Alien Invaders squad (Nanos, Babas, Qolqas, Zapzip, Sosop)
            CharacterRoster.aliens.forEachIndexed { idx, spec ->
                val isLocal = chosenAlienChar?.id == spec.id
                val sp = OutpostHeliosMap.alienSpawns[idx % OutpostHeliosMap.alienSpawns.size]
                val w = if (isLocal) WeaponRoster.byId(localWeaponId) else WeaponRoster.alienWeapons[(20 + idx) % WeaponRoster.alienWeapons.size]
                val c = Combatant(
                    id = if (isLocal) "local" else "bot_a_${spec.id}",
                    name = if (isLocal) localDisplayName else spec.name,
                    team = Team.ALIENS,
                    character = spec,
                    weapon = w,
                    isLocalPlayer = isLocal,
                    isBot = !isLocal,
                    x = sp.first, y = sp.second, z = sp.third,
                    yaw = 180f, // facing North toward courtyard / Bunker
                    ammoInMag = w.magazineSize,
                    reserveAmmo = w.reserveAmmo,
                    botTargetSite = InvasionSite.entries[idx % 3]
                )
                combatants += c
                if (isLocal) localPlayer = c
            }
        }
    }

    fun equipWeaponForLocal(weapon: WeaponSpec) {
        synchronized(lock) {
            val lp = localPlayer ?: return
            lp.weapon = weapon
            lp.ammoInMag = weapon.magazineSize
            lp.reserveAmmo = weapon.reserveAmmo
            lp.reloadTimer = 0f
            scopedToggled = false
            showNotice("Equipped ${weapon.name}")
        }
    }

    fun applyLookDelta(dxDeg: Float, dyDeg: Float) {
        synchronized(lock) {
            val lp = localPlayer ?: return
            if (!lp.alive || phase != MatchPhase.PLAYING) return
            lp.yaw = (lp.yaw + dxDeg) % 360f
            lp.pitch = (lp.pitch + dyDeg).coerceIn(-75f, 75f)
        }
    }

    fun jumpLocal() {
        synchronized(lock) {
            val lp = localPlayer ?: return
            if (!lp.alive || lp.stunTimer > 0f || phase != MatchPhase.PLAYING) return
            val floor = OutpostHeliosMap.floorHeightAt(lp.x, lp.y, lp.z)
            if (lp.y <= floor + 0.12f || lp.isWallClimbing) {
                lp.vy = 6.8f
            }
        }
    }

    fun reloadLocal() {
        synchronized(lock) {
            val lp = localPlayer ?: return
            if (!lp.alive || lp.weapon.category == WeaponCategory.MELEE || lp.isSwarm) return
            if (lp.reloadTimer > 0f || lp.ammoInMag >= lp.weapon.magazineSize || lp.reserveAmmo <= 0) return
            lp.reloadTimer = lp.weapon.reloadSeconds
            audio.playReload(lp.team)
        }
    }

    fun activateLocalAbility() {
        synchronized(lock) {
            val lp = localPlayer ?: return
            if (!lp.alive || phase != MatchPhase.PLAYING) return
            if (lp.abilityCooldownTimer > 0f || lp.abilityActiveTimer > 0f) return
            triggerAbility(lp)
        }
    }

    fun zanfortGrabOrThrow(instantEliminateThrow: Boolean = false) {
        synchronized(lock) {
            val lp = localPlayer ?: return
            if (!lp.isGiant || !lp.alive || phase != MatchPhase.PLAYING) return
            val grabbedId = lp.grabbedTargetId
            if (grabbedId == null) {
                // Grab nearest enemy within 7m
                val target = combatants.filter { it.alive && it.team != lp.team }
                    .minByOrNull { dist3(lp.x, lp.y, lp.z, it.x, it.y, it.z) }
                if (target != null && dist3(lp.x, lp.y, lp.z, target.x, target.y, target.z) <= 7.5f) {
                    lp.grabbedTargetId = target.id
                    target.grabbedById = lp.id
                    showNotice("GRABBED ${target.name.uppercase()}! TAP THROW!")
                    audio.playAbilityActivate(false)
                } else {
                    showNotice("Move closer to an enemy to grab")
                }
            } else {
                val target = combatants.firstOrNull { it.id == grabbedId }
                lp.grabbedTargetId = null
                if (target != null && target.alive) {
                    target.grabbedById = null
                    val yawRad = Math.toRadians(lp.yaw.toDouble()).toFloat()
                    val dirX = sin(yawRad)
                    val dirZ = cos(yawRad)
                    if (instantEliminateThrow) {
                        // Lethal slam/throw elimination
                        dealDamage(lp, target, target.hp + 999f, "Giant Throw Elimination")
                        showNotice("ELIMINATED ${target.name} WITH COLOSSUS THROW!")
                    } else {
                        // Throw toward other enemies dealing 30% HP damage
                        target.x = (lp.x + dirX * 10f).coerceIn(-48f, 48f)
                        target.z = (lp.z + dirZ * 10f).coerceIn(-48f, 48f)
                        target.y = OutpostHeliosMap.floorHeightAt(target.x, target.y, target.z)
                        val dmg = target.maxHp * 0.30f
                        dealDamage(lp, target, dmg, "Giant Throw")
                        // Splash 30% HP damage to nearby enemies
                        combatants.filter { it.alive && it.team != lp.team && it.id != target.id }
                            .forEach { other ->
                                if (dist3(target.x, target.y, target.z, other.x, other.y, other.z) <= 5.5f) {
                                    dealDamage(lp, other, other.maxHp * 0.30f, "Giant Throw Impact")
                                }
                            }
                        shockwaves += ShockwaveRing(target.x, target.y + 0.2f, target.z, maxRadius = 6f)
                    }
                    audio.playAbilityActivate(false)
                }
            }
        }
    }

    private fun triggerAbility(c: Combatant) {
        c.abilityActiveTimer = c.character.ability.durationSeconds
        c.abilityCooldownTimer = c.character.ability.cooldownSeconds
        audio.playAbilityActivate(c.team == Team.ALIENS)

        when (c.character.ability) {
            AbilityType.ENEMY_DETECTION -> {
                // Vanel: Reveals all nearby enemy locations to himself & all teammates for 3s
                combatants.filter { it.alive && it.team != c.team }.forEach { enemy ->
                    enemy.revealedTimer = 3.0f
                }
                if (c.isLocalPlayer) showNotice("SCAN ACTIVE: Enemies revealed for 3s")
            }
            AbilityType.BLOOD_SACRIFICE -> {
                // Bastawesy: Sacrifices 15% HP -> +30% weapon damage for 20s, heals teammates +5% HP
                val sacrifice = (c.maxHp * 0.15f)
                c.hp = max(1f, c.hp - sacrifice)
                c.damageBuffTimer = 20f
                c.damageBuffMultiplier = 1.30f
                combatants.filter { it.alive && it.team == c.team && it.id != c.id }.forEach { ally ->
                    ally.hp = min(ally.maxHp, ally.hp + ally.maxHp * 0.05f)
                }
                if (c.isLocalPlayer) showNotice("-15% HP sacrificed: +30% DMG (20s) & team +5% HP!")
            }
            AbilityType.BLINDING_LIGHT -> {
                // Narlos: Launches bright short-range orb; blinds enemies 5s, weaker 3s on teammates
                val yawRad = Math.toRadians(c.yaw.toDouble()).toFloat()
                val pitchRad = Math.toRadians(c.pitch.toDouble()).toFloat()
                val vx = sin(yawRad) * cos(pitchRad) * 14f
                val vy = max(2.2f, sin(-pitchRad) * 8f + 3.2f)
                val vz = cos(yawRad) * cos(pitchRad) * 14f
                flashOrbs += FlashOrb(c.x, c.y + 1.5f, c.z, vx, vy, vz, c.id, c.team, fuse = 0.6f)
                if (c.isLocalPlayer) showNotice("BLINDING LIGHT LAUNCHED!")
            }
            AbilityType.INVIS_WALL_CLIMB -> {
                // Lacy: Invisibility, wall-climbing, +30% speed, -10% damage for 30s
                if (c.isLocalPlayer) showNotice("STEALTH ACTIVE: Invisible & Wall-Climb (30s)")
            }
            AbilityType.GIANT_FORM -> {
                // Zanfort: 2x size, 5x HP, grab & throw enemies for 60s
                val newMax = 500f
                val ratio = c.hp / c.maxHp
                c.maxHp = newMax
                c.hp = (newMax * max(0.8f, ratio)).coerceAtMost(newMax)
                if (c.isLocalPlayer) showNotice("COLOSSUS FORM: 2x Size & 5x HP (60s)")
            }
            AbilityType.MICRO_SWARM -> {
                // Nanos: Immune particle swarm for 4s (passes shields, no firing), reforms behind enemies +20% speed 5s
                c.reloadTimer = 0f
                if (c.isLocalPlayer) showNotice("MICRO SWARM: Immune & Shield-Phase (4s)")
            }
            AbilityType.GRAVITY_SLAM -> {
                // Babas: Inflates mid-air (2x density) & slams down creating shockwave
                c.vy = 9.5f
                c.airborneSlamTimer = 0.58f
                if (c.isLocalPlayer) showNotice("GRAVITY SLAM: Inflating mid-air!")
            }
            AbilityType.THORN_ARMOR -> {
                // Qolqas: Organic thorn shell 15s (40% absorb, 25% reflect biotoxins, -15% speed)
                if (c.isLocalPlayer) showNotice("THORN ARMOR: 40% Absorb / 25% Reflect (15s)")
            }
            AbilityType.STATIC_TELEPORT -> {
                // Zapzip: Fires static bolt forward, teleports there, leaves 6s lightning trail
                val startX = c.x
                val startZ = c.z
                val yawRad = Math.toRadians(c.yaw.toDouble()).toFloat()
                val dirX = sin(yawRad)
                val dirZ = cos(yawRad)
                val hitDist = OutpostHeliosMap.raycastWallDistance(c.x, c.y + 1.0f, c.z, dirX, 0f, dirZ, 13f, ignoreShieldGates = true)
                val blinkDist = max(0f, hitDist - 1.0f)
                c.x += dirX * blinkDist
                c.z += dirZ * blinkDist
                c.y = OutpostHeliosMap.floorHeightAt(c.x, c.y, c.z)
                lightningTrails += LightningTrail(startX, startZ, c.x, c.z, c.team, c.id, life = 6.0f)
                tracers += TracerBolt(startX, c.y + 1.1f, startZ, c.x, c.y + 1.1f, c.z, 0.25f, 0.90f, 1.0f, life = 0.35f)
                if (c.isLocalPlayer) showNotice("STATIC TELEPORT: Lightning Trail Active (6s)")
            }
            AbilityType.BIO_SIPHON -> {
                // Sosop: Tether nearest enemy for 8s, drain 5% HP/s, heal self, refill 50% magazine
                val target = combatants.filter { it.alive && it.team != c.team }
                    .minByOrNull { dist3(c.x, c.y, c.z, it.x, it.y, it.z) }
                if (target != null &&
                    dist3(c.x, c.y, c.z, target.x, target.y, target.z) <= 22f &&
                    OutpostHeliosMap.hasLineOfSight(c.x, c.y + 1.2f, c.z, target.x, target.y + 1.2f, target.z)
                ) {
                    activeBioTether = BioTether(c.id, target.id, life = 8.0f)
                    val refill = max(1, (c.weapon.magazineSize * 0.5f).toInt())
                    c.ammoInMag = min(c.weapon.magazineSize, c.ammoInMag + refill)
                    if (c.isLocalPlayer) showNotice("BIO-SIPHON LOCKED: Draining ${target.name} (+50% Mag)")
                } else {
                    c.abilityActiveTimer = 0f
                    c.abilityCooldownTimer = 2f
                    if (c.isLocalPlayer) showNotice("No enemy in medium range line-of-sight")
                }
            }
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            if (phase == MatchPhase.ALIENS_WIN) {
                skyPurpleProgress = min(1f, skyPurpleProgress + dt * 0.55f)
                updateVisualTimers(dt)
                return
            }
            if (phase == MatchPhase.HUMANS_WIN) {
                updateVisualTimers(dt)
                return
            }

            matchElapsedSec += dt
            updateVisualTimers(dt)

            // Update all combatants
            for (c in combatants) {
                if (!c.alive) continue
                updateCombatantTimers(c, dt)

                if (c.grabbedById != null) {
                    val giant = combatants.firstOrNull { it.id == c.grabbedById && it.alive }
                    if (giant != null) {
                        val rad = Math.toRadians(giant.yaw.toDouble()).toFloat()
                        c.x = giant.x + sin(rad) * 1.9f
                        c.y = giant.y + 2.1f
                        c.z = giant.z + cos(rad) * 1.9f
                        continue
                    } else {
                        c.grabbedById = null
                    }
                }

                if (c.isLocalPlayer) {
                    updateLocalPlayer(c, dt)
                } else {
                    updateBot(c, dt)
                }

                // Gravity Slam landing check (Babas)
                if (c.airborneSlamTimer > 0f) {
                    c.airborneSlamTimer -= dt
                    if (c.airborneSlamTimer <= 0f) {
                        c.vy = -18f
                    }
                }
                val floorY = OutpostHeliosMap.floorHeightAt(c.x, c.y, c.z)
                if (!c.isWallClimbing) {
                    c.vy -= 18f * dt
                    c.y += c.vy * dt
                    if (c.y <= floorY) {
                        val slamLanding = c.character.ability == AbilityType.GRAVITY_SLAM && c.vy < -10f
                        c.y = floorY
                        c.vy = 0f
                        if (slamLanding) {
                            executeGravitySlamImpact(c)
                        }
                    }
                }

                // Lightning trail damage & slow
                for (trail in lightningTrails) {
                    if (trail.ownerTeam == c.team) continue
                    if (distPointToSegment2D(c.x, c.z, trail.x1, trail.z1, trail.x2, trail.z2) < 1.35f) {
                        if (c.slowTimer <= 0.2f) {
                            val attacker = combatants.firstOrNull { it.id == trail.ownerId }
                            if (attacker != null) dealDamage(attacker, c, c.maxHp * 0.10f, "Lightning Trail")
                            c.slowTimer = 3.0f
                            c.slowFactor = 0.70f // 30% movement speed reduction
                        }
                    }
                }
            }

            updateFlashOrbs(dt)
            updateBioTether(dt)
            updateSatelliteObjective(dt)
            checkEliminationVictory()
        }
    }

    private fun updateVisualTimers(dt: Float) {
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        if (recoilOffset > 0f) recoilOffset = max(0f, recoilOffset - dt * 0.28f)
        if (damageFlashAlpha > 0f) damageFlashAlpha = max(0f, damageFlashAlpha - dt * 1.8f)
        if (hitMarkerAlpha > 0f) hitMarkerAlpha = max(0f, hitMarkerAlpha - dt * 3.5f)
        if (statusNoticeTimer > 0f) {
            statusNoticeTimer -= dt
            if (statusNoticeTimer <= 0f) statusNotice = ""
        }

        tracers.forEach { it.life -= dt }
        tracers.removeAll { it.life <= 0f }

        shockwaves.forEach {
            it.life -= dt
            it.radius = it.maxRadius * (1f - (it.life / 0.65f).coerceIn(0f, 1f))
        }
        shockwaves.removeAll { it.life <= 0f }

        lightningTrails.forEach { it.life -= dt }
        lightningTrails.removeAll { it.life <= 0f }
    }

    private fun updateCombatantTimers(c: Combatant, dt: Float) {
        if (c.fireCooldown > 0f) c.fireCooldown -= dt
        if (c.abilityCooldownTimer > 0f) c.abilityCooldownTimer = max(0f, c.abilityCooldownTimer - dt)
        if (c.speedBoostTimer > 0f) c.speedBoostTimer = max(0f, c.speedBoostTimer - dt)
        if (c.slowTimer > 0f) c.slowTimer = max(0f, c.slowTimer - dt)
        if (c.stunTimer > 0f) c.stunTimer = max(0f, c.stunTimer - dt)
        if (c.blindTimer > 0f) c.blindTimer = max(0f, c.blindTimer - dt)
        if (c.damageBuffTimer > 0f) {
            c.damageBuffTimer = max(0f, c.damageBuffTimer - dt)
            if (c.damageBuffTimer == 0f) c.damageBuffMultiplier = 1.0f
        }
        if (c.revealedTimer > 0f) c.revealedTimer = max(0f, c.revealedTimer - dt)

        if (c.abilityActiveTimer > 0f) {
            c.abilityActiveTimer = max(0f, c.abilityActiveTimer - dt)
            if (c.abilityActiveTimer == 0f) {
                when (c.character.ability) {
                    AbilityType.GIANT_FORM -> {
                        // Revert from 5x HP back to standard 100 max HP
                        c.grabbedTargetId?.let { gid ->
                            combatants.firstOrNull { it.id == gid }?.grabbedById = null
                        }
                        c.grabbedTargetId = null
                        c.maxHp = 100f
                        c.hp = min(100f, c.hp)
                    }
                    AbilityType.MICRO_SWARM -> {
                        // Reform behind nearest enemy with +20% movement speed for 5s
                        val enemy = combatants.filter { it.alive && it.team != c.team }
                            .minByOrNull { dist3(c.x, c.y, c.z, it.x, it.y, it.z) }
                        if (enemy != null) {
                            val behindRad = Math.toRadians((enemy.yaw + 180f).toDouble()).toFloat()
                            val tx = enemy.x + sin(behindRad) * 2.8f
                            val tz = enemy.z + cos(behindRad) * 2.8f
                            if (!OutpostHeliosMap.isBlocked(tx, enemy.y, tz)) {
                                c.x = tx; c.z = tz; c.y = OutpostHeliosMap.floorHeightAt(tx, enemy.y, tz)
                                c.yaw = enemy.yaw
                            }
                        }
                        c.speedBoostTimer = 5.0f
                        c.speedBoostFactor = 1.20f
                        if (c.isLocalPlayer) showNotice("REFORMED: +20% Speed for 5s!")
                    }
                    else -> {}
                }
            }
        }

        if (c.reloadTimer > 0f) {
            c.reloadTimer -= dt
            if (c.reloadTimer <= 0f) {
                val need = c.weapon.magazineSize - c.ammoInMag
                val take = min(need, c.reserveAmmo)
                c.ammoInMag += take
                c.reserveAmmo -= take
            }
        }
    }

    private fun updateLocalPlayer(lp: Combatant, dt: Float) {
        val baseSpeed = 7.4f * lp.effectiveMoveSpeed * (if (crouchToggled) 0.62f else 1.0f)
        val yawRad = Math.toRadians(lp.yaw.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        val moveX = (fwdX * moveInputY + rightX * moveInputX) * baseSpeed * dt
        val moveZ = (fwdZ * moveInputY + rightZ * moveInputX) * baseSpeed * dt

        val canPhaseShields = lp.isSwarm
        val nx = lp.x + moveX
        val nz = lp.z + moveZ
        var hitWall = false

        if (!OutpostHeliosMap.isBlocked(nx, lp.y, lp.z, canPassShields = canPhaseShields)) {
            lp.x = nx
        } else if (abs(moveX) > 0.001f) {
            hitWall = true
        }
        if (!OutpostHeliosMap.isBlocked(lp.x, lp.y, nz, canPassShields = canPhaseShields)) {
            lp.z = nz
        } else if (abs(moveZ) > 0.001f) {
            hitWall = true
        }

        // Lacy wall-climbing
        if (lp.canWallClimb && hitWall && moveInputY > 0.25f && lp.y < 10f) {
            lp.isWallClimbing = true
            lp.y += 4.5f * dt
            lp.vy = 0f
        } else {
            lp.isWallClimbing = false
        }

        if (abs(moveInputX) + abs(moveInputY) > 0.1f) {
            lp.walkCycle += dt * 9f * lp.effectiveMoveSpeed
        }

        // Auto-fire lock check
        val lockedEnemy = if (autoFireEnabled && !lp.isSwarm) hasCrosshairEnemyTarget(lp) else false
        if ((firingHeld || lockedEnemy) && !lp.isSwarm && lp.stunTimer <= 0f) {
            tryFireWeapon(lp)
        }
    }

    private fun updateBot(bot: Combatant, dt: Float) {
        if (bot.stunTimer > 0f) return
        bot.botDecisionTimer -= dt
        if (bot.botDecisionTimer <= 0f) {
            bot.botDecisionTimer = 0.8f + Random.nextFloat() * 1.4f
            bot.botStrafeDir = if (Random.nextBoolean()) 1f else -1f
            // Bots occasionally activate their exclusive character ability!
            if (bot.abilityCooldownTimer <= 0f && Random.nextFloat() < 0.22f) {
                triggerAbility(bot)
            }
        }

        val visibleEnemy = combatants.filter { it.alive && it.team != bot.team && !it.isInvisible }
            .filter { dist3(bot.x, bot.y, bot.z, it.x, it.y, it.z) < 38f }
            .filter { OutpostHeliosMap.hasLineOfSight(bot.x, bot.y + 1.4f, bot.z, it.x, it.y + 1.4f, it.z) }
            .minByOrNull { dist3(bot.x, bot.y, bot.z, it.x, it.y, it.z) }

        val targetX: Float
        val targetZ: Float
        if (visibleEnemy != null) {
            val dx = visibleEnemy.x - bot.x
            val dz = visibleEnemy.z - bot.z
            val dy = (visibleEnemy.y + 1.1f) - (bot.y + 1.3f)
            val dist = max(0.1f, sqrt(dx * dx + dz * dz))
            bot.yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            bot.pitch = (-Math.toDegrees(atan2(dy.toDouble(), dist.toDouble()))).toFloat().coerceIn(-35f, 35f)
            // Strafe while shooting
            val moveSpd = 4.6f * bot.effectiveMoveSpeed * dt
            val sx = -dz / dist * bot.botStrafeDir * moveSpd
            val sz = dx / dist * bot.botStrafeDir * moveSpd
            if (!OutpostHeliosMap.isBlocked(bot.x + sx, bot.y, bot.z + sz, canPassShields = bot.isSwarm)) {
                bot.x += sx; bot.z += sz
                bot.walkCycle += dt * 7f
            }
            if (!bot.isSwarm && dist <= bot.weapon.rangeMeters) {
                tryFireWeapon(bot, accuracyPenaltyDeg = 4.8f)
            }
            return
        }

        // Objective navigation
        if (bot.team == Team.ALIENS) {
            targetX = bot.botTargetSite.x
            targetZ = bot.botTargetSite.z
            // Alien bots can plant satellite if they reach site uncontested
            if (satelliteStatus == SatelliteStatus.NONE && OutpostHeliosMap.nearestSite(bot.x, bot.z) == bot.botTargetSite) {
                if (Random.nextFloat() < dt * 0.25f) {
                    completeSatellitePlant(bot.botTargetSite)
                }
            }
        } else {
            // Human bots defend planted satellite or patrol center
            if (satelliteStatus == SatelliteStatus.PLANTED && satelliteSite != null) {
                targetX = satelliteSite!!.x
                targetZ = satelliteSite!!.z
            } else {
                targetX = bot.botTargetSite.x * 0.65f
                targetZ = bot.botTargetSite.z * 0.65f - 8f
            }
        }

        val dx = targetX - bot.x
        val dz = targetZ - bot.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist > 2.2f) {
            val spd = 5.0f * bot.effectiveMoveSpeed * dt
            val stepX = dx / dist * spd
            val stepZ = dz / dist * spd
            bot.yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            if (!OutpostHeliosMap.isBlocked(bot.x + stepX, bot.y, bot.z + stepZ, canPassShields = bot.isSwarm)) {
                bot.x += stepX; bot.z += stepZ
                bot.walkCycle += dt * 7.5f
            } else {
                // Slide around obstacle
                val sideX = -dz / dist * spd * bot.botStrafeDir
                val sideZ = dx / dist * spd * bot.botStrafeDir
                if (!OutpostHeliosMap.isBlocked(bot.x + sideX, bot.y, bot.z + sideZ, canPassShields = bot.isSwarm)) {
                    bot.x += sideX; bot.z += sideZ
                }
            }
        }
    }

    private fun tryFireWeapon(shooter: Combatant, accuracyPenaltyDeg: Float = 0f) {
        if (shooter.fireCooldown > 0f || shooter.reloadTimer > 0f || shooter.isSwarm) return
        val w = shooter.weapon
        if (w.category != WeaponCategory.MELEE && shooter.ammoInMag <= 0) {
            if (shooter.reserveAmmo > 0) {
                shooter.reloadTimer = w.reloadSeconds
                if (shooter.isLocalPlayer) audio.playReload(shooter.team)
            }
            return
        }

        shooter.fireCooldown = 60f / w.fireRateRpm.coerceAtLeast(30)
        if (w.category != WeaponCategory.MELEE) {
            shooter.ammoInMag--
        }

        if (shooter.isLocalPlayer) {
            muzzleFlashTimer = 0.08f
            recoilOffset = min(0.18f, recoilOffset + w.recoilKick)
            audio.playWeaponFire(shooter.team, w.category)
        }

        val eyeY = shooter.y + if (shooter.isLocalPlayer && crouchToggled) 1.15f else 1.52f * shooter.renderScale
        val yawRad = Math.toRadians(shooter.yaw.toDouble()).toFloat()
        val pitchRad = Math.toRadians(shooter.pitch.toDouble()).toFloat()
        val baseDx = sin(yawRad) * cos(pitchRad)
        val baseDy = -sin(pitchRad)
        val baseDz = cos(yawRad) * cos(pitchRad)

        repeat(w.pellets) {
            val spread = (w.spreadDeg + accuracyPenaltyDeg) * (Math.PI / 180.0).toFloat()
            val rx = baseDx + (Random.nextFloat() - 0.5f) * spread
            val ry = baseDy + (Random.nextFloat() - 0.5f) * spread
            val rz = baseDz + (Random.nextFloat() - 0.5f) * spread
            val len = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(0.001f)
            val dx = rx / len
            val dy = ry / len
            val dz = rz / len

            val wallDist = OutpostHeliosMap.raycastWallDistance(shooter.x, eyeY, shooter.z, dx, dy, dz, w.rangeMeters)
            var hitDist = wallDist
            var hitVictim: Combatant? = null

            for (target in combatants) {
                if (!target.alive || target.team == shooter.team) continue
                val tScale = target.renderScale * target.character.heightScale
                val radius = 0.65f * target.renderScale * target.character.widthScale
                val tx = target.x - shooter.x
                val ty = (target.y + 0.95f * tScale) - eyeY
                val tz = target.z - shooter.z
                val proj = tx * dx + ty * dy + tz * dz
                if (proj < 0.2f || proj > hitDist) continue
                val px = tx - dx * proj
                val py = ty - dy * proj
                val pz = tz - dz * proj
                val lateralSq = px * px + pz * pz
                if (lateralSq <= radius * radius && abs(py) <= 1.05f * tScale) {
                    hitDist = proj
                    hitVictim = target
                }
            }

            // Humans can also shoot the planted Alien Satellite to destroy it!
            if (hitVictim == null && shooter.team == Team.HUMANS && satelliteStatus == SatelliteStatus.PLANTED && satelliteSite != null) {
                val s = satelliteSite!!
                val sx = s.x - shooter.x
                val sy = (s.y + 1.4f) - eyeY
                val sz = s.z - shooter.z
                val proj = sx * dx + sy * dy + sz * dz
                if (proj in 0.2f..hitDist) {
                    val px = sx - dx * proj
                    val py = sy - dy * proj
                    val pz = sz - dz * proj
                    if (px * px + py * py + pz * pz <= 2.4f) {
                        satelliteHp -= w.damage * shooter.effectiveDamageMult * 0.45f
                        if (shooter.isLocalPlayer) hitMarkerAlpha = 1.0f
                        if (satelliteHp <= 0f) {
                            completeSatelliteDestroyed()
                        }
                    }
                }
            }

            val endX = shooter.x + dx * hitDist
            val endY = eyeY + dy * hitDist
            val endZ = shooter.z + dz * hitDist

            val tracerColor = if (shooter.team == Team.ALIENS) {
                Triple(1.0f, 0.22f, 0.30f)
            } else {
                Triple(0.95f, 0.85f, 0.42f)
            }
            tracers += TracerBolt(
                shooter.x + dx * 0.8f, eyeY - 0.14f, shooter.z + dz * 0.8f,
                endX, endY, endZ,
                tracerColor.first, tracerColor.second, tracerColor.third,
                life = 0.11f
            )

            if (hitVictim != null) {
                dealDamage(shooter, hitVictim, w.damage * shooter.effectiveDamageMult, w.name)
                if (shooter.isLocalPlayer) hitMarkerAlpha = 1.0f
            }
        }
    }

    private fun hasCrosshairEnemyTarget(lp: Combatant): Boolean {
        val eyeY = lp.y + 1.52f * lp.renderScale
        val yawRad = Math.toRadians(lp.yaw.toDouble()).toFloat()
        val pitchRad = Math.toRadians(lp.pitch.toDouble()).toFloat()
        val dx = sin(yawRad) * cos(pitchRad)
        val dy = -sin(pitchRad)
        val dz = cos(yawRad) * cos(pitchRad)
        val wallDist = OutpostHeliosMap.raycastWallDistance(lp.x, eyeY, lp.z, dx, dy, dz, lp.weapon.rangeMeters)
        return combatants.any { target ->
            if (!target.alive || target.team == lp.team || target.isInvisible) return@any false
            val tx = target.x - lp.x
            val ty = (target.y + 0.95f * target.renderScale) - eyeY
            val tz = target.z - lp.z
            val proj = tx * dx + ty * dy + tz * dz
            if (proj !in 0.5f..wallDist) return@any false
            val px = tx - dx * proj
            val py = ty - dy * proj
            val pz = tz - dz * proj
            px * px + pz * pz <= 0.85f && abs(py) <= 1.25f * target.renderScale
        }
    }

    private fun dealDamage(attacker: Combatant, victim: Combatant, rawAmount: Float, weaponName: String) {
        if (!victim.alive || victim.isSwarm) return // Nanos swarm is completely immune!
        var damage = rawAmount
        // Qolqas Thorn Armor: absorbs 40%, reflects 25% back as biotoxins!
        if (victim.hasThornArmor) {
            damage *= 0.60f
            val reflected = rawAmount * 0.25f
            attacker.hp = max(0f, attacker.hp - reflected)
            if (attacker.hp <= 0f && attacker.alive) {
                eliminateCombatant(victim, attacker, "Biotoxin Thorns")
            }
        }

        victim.hp = max(0f, victim.hp - damage)
        if (victim.isLocalPlayer) {
            damageFlashAlpha = min(0.85f, damageFlashAlpha + 0.42f)
        }
        if (victim.hp <= 0f) {
            eliminateCombatant(attacker, victim, weaponName)
        }
    }

    private fun eliminateCombatant(killer: Combatant, victim: Combatant, weaponName: String) {
        if (!victim.alive) return
        victim.alive = false
        victim.hp = 0f
        victim.deaths++
        killer.kills++
        killFeed.add(
            0,
            KillFeedEntry(
                id = nextKillId++,
                killerName = killer.name,
                killerTeam = killer.team,
                weaponName = weaponName,
                victimName = victim.name,
                victimTeam = victim.team,
                timestampMs = System.currentTimeMillis()
            )
        )
        if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun executeGravitySlamImpact(babas: Combatant) {
        shockwaves += ShockwaveRing(babas.x, babas.y + 0.2f, babas.z, maxRadius = 11f)
        // Babas suffers 25% movement penalty for 2 seconds after heavy impact
        babas.slowTimer = 2.0f
        babas.slowFactor = 0.75f
        combatants.filter { it.alive && it.team != babas.team }.forEach { enemy ->
            val d = dist3(babas.x, babas.y, babas.z, enemy.x, enemy.y, enemy.z)
            if (d <= 10.5f) {
                // Knockback, 20% HP damage, 3s stun
                val dx = (enemy.x - babas.x) / max(0.2f, d)
                val dz = (enemy.z - babas.z) / max(0.2f, d)
                val kx = enemy.x + dx * 4.2f
                val kz = enemy.z + dz * 4.2f
                if (!OutpostHeliosMap.isBlocked(kx, enemy.y, kz)) {
                    enemy.x = kx; enemy.z = kz
                }
                enemy.stunTimer = 3.0f
                dealDamage(babas, enemy, enemy.maxHp * 0.20f, "Gravity Slam")
            }
        }
        if (babas.isLocalPlayer) showNotice("SLAM IMPACT: Knockback & 3s Stun (-25% slow 2s)")
    }

    private fun updateFlashOrbs(dt: Float) {
        val iter = flashOrbs.iterator()
        while (iter.hasNext()) {
            val orb = iter.next()
            orb.x += orb.vx * dt
            orb.y += orb.vy * dt
            orb.z += orb.vz * dt
            orb.fuse -= dt
            if (orb.fuse <= 0f) {
                // Explode into blinding wave!
                shockwaves += ShockwaveRing(orb.x, orb.y, orb.z, maxRadius = 14f)
                combatants.filter { it.alive }.forEach { c ->
                    if (dist3(orb.x, orb.y, orb.z, c.x, c.y, c.z) <= 18f) {
                        if (c.team != orb.ownerTeam) {
                            // Enemies blinded for 5 seconds
                            c.blindTimer = 5.0f
                            c.blindIntensity = 1.0f
                        } else {
                            // Teammates weaker blindness for 3 seconds
                            c.blindTimer = 3.0f
                            c.blindIntensity = 0.42f
                        }
                    }
                }
                iter.remove()
            }
        }
    }

    private fun updateBioTether(dt: Float) {
        val tether = activeBioTether ?: return
        val src = combatants.firstOrNull { it.id == tether.sourceId && it.alive }
        val tgt = combatants.firstOrNull { it.id == tether.targetId && it.alive }
        if (src == null || tgt == null) {
            activeBioTether = null
            return
        }
        val dist = dist3(src.x, src.y, src.z, tgt.x, tgt.y, tgt.z)
        val los = OutpostHeliosMap.hasLineOfSight(src.x, src.y + 1.2f, src.z, tgt.x, tgt.y + 1.2f, tgt.z)
        if (dist > 24f || !los) {
            activeBioTether = null
            if (src.isLocalPlayer) showNotice("BIO-SIPHON BROKEN")
            return
        }
        tether.life -= dt
        tether.tickAccumulator += dt
        if (tether.tickAccumulator >= 1.0f) {
            tether.tickAccumulator -= 1.0f
            val drain = tgt.maxHp * 0.05f
            dealDamage(src, tgt, drain, "Bio-Siphon")
            src.hp = min(src.maxHp, src.hp + drain)
        }
        if (tether.life <= 0f) activeBioTether = null
    }

    private fun updateSatelliteObjective(dt: Float) {
        val lp = localPlayer
        if (satelliteStatus == SatelliteStatus.NONE && lp != null && lp.alive && lp.team == Team.ALIENS) {
            val site = OutpostHeliosMap.nearestSite(lp.x, lp.z)
            if (site != null && plantHeld) {
                plantProgress = min(1f, plantProgress + dt / PLANT_DURATION)
                if (plantProgress >= 1f) {
                    completeSatellitePlant(site)
                }
            } else {
                plantProgress = max(0f, plantProgress - dt * 1.5f)
            }
        } else {
            plantProgress = 0f
        }

        if (satelliteStatus == SatelliteStatus.PLANTED && satelliteSite != null) {
            satelliteCountdownSec = max(0f, satelliteCountdownSec - dt)
            satelliteBeepAccum += dt
            val beepInterval = when {
                satelliteCountdownSec < 8f -> 0.32f
                satelliteCountdownSec < 18f -> 0.65f
                else -> 1.15f
            }
            if (satelliteBeepAccum >= beepInterval) {
                satelliteBeepAccum = 0f
                audio.playSatelliteBeep(satelliteCountdownSec < 10f)
            }

            if (lp != null && lp.alive && lp.team == Team.HUMANS && OutpostHeliosMap.nearestSite(lp.x, lp.z) == satelliteSite && destroyHeld) {
                destroyProgress = min(1f, destroyProgress + dt / DESTROY_DURATION)
                if (destroyProgress >= 1f) {
                    completeSatelliteDestroyed()
                    return
                }
            } else {
                destroyProgress = max(0f, destroyProgress - dt * 1.2f)
            }

            if (satelliteCountdownSec <= 0f) {
                triggerAlienVictory("Alien satellite reinforcements arrived!")
            }
        }
    }

    private fun completeSatellitePlant(site: InvasionSite) {
        if (satelliteStatus != SatelliteStatus.NONE) return
        satelliteStatus = SatelliteStatus.PLANTED
        satelliteSite = site
        satelliteCountdownSec = SATELLITE_COUNTDOWN_DURATION
        satelliteHp = 100f
        plantProgress = 0f
        showNotice("SATELLITE PLANTED AT SITE ${site.code}! (${site.objectiveTitle})")
        audio.playSatelliteBeep(true)
        onSatelliteChanged("planted", site.code, System.currentTimeMillis())
    }

    private fun completeSatelliteDestroyed() {
        if (phase != MatchPhase.PLAYING) return
        satelliteStatus = SatelliteStatus.DESTROYED
        destroyProgress = 0f
        satelliteSite?.let { shockwaves += ShockwaveRing(it.x, it.y + 1.5f, it.z, maxRadius = 18f, life = 1.2f) }
        triggerHumanVictory("Satellite destroyed!", playExplosion = true)
    }

    private fun checkEliminationVictory() {
        val humansAlive = combatants.count { it.team == Team.HUMANS && it.alive }
        val aliensAlive = combatants.count { it.team == Team.ALIENS && it.alive }
        if (humansAlive == 0 && phase == MatchPhase.PLAYING) {
            triggerAlienVictory("All Armed Humans Force eliminated!")
        } else if (aliensAlive == 0 && satelliteStatus != SatelliteStatus.PLANTED && phase == MatchPhase.PLAYING) {
            triggerHumanVictory("All Alien Invaders eliminated!", playExplosion = false)
        }
    }

    private fun triggerAlienVictory(reason: String) {
        if (phase != MatchPhase.PLAYING) return
        phase = MatchPhase.ALIENS_WIN
        satelliteStatus = if (satelliteStatus == SatelliteStatus.PLANTED) SatelliteStatus.DETONATED else satelliteStatus
        bannerText = "Aliens INVADED!"
        audio.playAlienLaughterThenInvaded()
        onSatelliteChanged("detonated", satelliteSite?.code ?: "", System.currentTimeMillis())
        fireMatchEnd(Team.ALIENS, reason)
    }

    private fun triggerHumanVictory(reason: String, playExplosion: Boolean) {
        if (phase != MatchPhase.PLAYING) return
        phase = MatchPhase.HUMANS_WIN
        bannerText = "Humans Win!"
        if (playExplosion) {
            audio.playSatelliteExplosionThenHumansWin()
        } else {
            audio.playSatelliteExplosionThenHumansWin()
        }
        onSatelliteChanged("destroyed", satelliteSite?.code ?: "", System.currentTimeMillis())
        fireMatchEnd(Team.HUMANS, reason)
    }

    private fun fireMatchEnd(winner: Team, reason: String) {
        if (endCallbackFired) return
        endCallbackFired = true
        val lp = localPlayer
        val won = lp?.team == winner
        val kills = lp?.kills ?: 0
        val xp = (if (won) 420L else 180L) + kills * 95L
        onMatchEnded(won, kills, xp, winner, reason)
    }

    private fun showNotice(msg: String) {
        statusNotice = msg
        statusNoticeTimer = 3.0f
    }

    fun snapshot(): HudSnapshot = synchronized(lock) {
        val lp = localPlayer
        val humansAlive = combatants.count { it.team == Team.HUMANS && it.alive }
        val aliensAlive = combatants.count { it.team == Team.ALIENS && it.alive }
        val revealed = combatants.any { it.team != lp?.team && it.revealedTimer > 0f }
        val dots = combatants.filter { it.alive }.map { c ->
            RadarDot(
                x = c.x, z = c.z,
                isTeamHuman = c.team == Team.HUMANS,
                isLocal = c.isLocalPlayer,
                isRevealedEnemy = c.team != lp?.team && c.revealedTimer > 0f,
                name = c.name
            )
        }
        val zone = lp?.let { p ->
            when {
                OutpostHeliosMap.nearestSite(p.x, p.z) != null -> OutpostHeliosMap.nearestSite(p.x, p.z)!!.title
                p.z < -26f -> "Human Command Bunker"
                p.z > 26f -> "Alien Drop Zone"
                abs(p.x) in 12f..18f -> "Maintenance Tunnels"
                else -> "Middle Courtyard"
            }
        } ?: "Outpost Helios"

        val grabbable = lp != null && lp.isGiant && lp.grabbedTargetId == null && combatants.any {
            it.alive && it.team != lp.team && dist3(lp.x, lp.y, lp.z, it.x, it.y, it.z) <= 7.5f
        }

        HudSnapshot(
            phase = phase,
            bannerText = bannerText,
            skyPurpleProgress = skyPurpleProgress,
            localTeam = lp?.team ?: Team.HUMANS,
            localCharacterName = lp?.character?.name ?: "Vanel",
            localAbility = lp?.character?.ability ?: AbilityType.ENEMY_DETECTION,
            abilityActiveRemaining = lp?.abilityActiveTimer ?: 0f,
            abilityCooldownRemaining = lp?.abilityCooldownTimer ?: 0f,
            hp = lp?.hp?.toInt() ?: 0,
            maxHp = lp?.maxHp?.toInt() ?: 100,
            alive = lp?.alive ?: false,
            kills = lp?.kills ?: 0,
            deaths = lp?.deaths ?: 0,
            weaponName = lp?.weapon?.name ?: "M4A4",
            weaponCategory = lp?.weapon?.category ?: WeaponCategory.RIFLE,
            ammoInMag = lp?.ammoInMag ?: 0,
            magazineSize = lp?.weapon?.magazineSize ?: 30,
            reserveAmmo = lp?.reserveAmmo ?: 0,
            isReloading = (lp?.reloadTimer ?: 0f) > 0f,
            isScoped = scopedToggled && (lp?.weapon?.hasScope == true),
            isCrouching = crouchToggled,
            isWallClimbing = lp?.isWallClimbing ?: false,
            isSwarm = lp?.isSwarm ?: false,
            isInvisible = lp?.isInvisible ?: false,
            isGiant = lp?.isGiant ?: false,
            hasGrabbedEnemy = lp?.grabbedTargetId != null,
            nearbyGrabbableEnemy = grabbable,
            damageBuffActive = (lp?.damageBuffTimer ?: 0f) > 0f,
            thornArmorActive = lp?.hasThornArmor ?: false,
            bioSiphonActive = activeBioTether?.sourceId == lp?.id,
            blindedAlpha = if ((lp?.blindTimer ?: 0f) > 0f) lp!!.blindIntensity * min(1f, lp.blindTimer / 1.5f) else 0f,
            stunnedRemaining = lp?.stunTimer ?: 0f,
            damageFlashAlpha = damageFlashAlpha,
            hitMarkerAlpha = hitMarkerAlpha,
            statusNotice = statusNotice,
            humansAlive = humansAlive,
            aliensAlive = aliensAlive,
            currentZoneName = zone,
            nearSite = lp?.let { OutpostHeliosMap.nearestSite(it.x, it.z) },
            satelliteStatus = satelliteStatus,
            satelliteSite = satelliteSite,
            satelliteCountdownSec = satelliteCountdownSec,
            satelliteHp = satelliteHp,
            satelliteMaxHp = 100f,
            plantProgress = plantProgress,
            destroyProgress = destroyProgress,
            radarDots = dots,
            killFeed = killFeed.toList(),
            playerX = lp?.x ?: 0f,
            playerY = lp?.y ?: 0f,
            playerZ = lp?.z ?: 0f,
            playerYaw = lp?.yaw ?: 0f,
            playerPitch = lp?.pitch ?: 0f,
            enemiesRevealed = revealed
        )
    }

    private fun dist3(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Float {
        val dx = x2 - x1; val dy = y2 - y1; val dz = z2 - z1
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun distPointToSegment2D(px: Float, pz: Float, x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x2 - x1; val dz = z2 - z1
        val lenSq = dx * dx + dz * dz
        if (lenSq < 1e-4f) return sqrt((px - x1) * (px - x1) + (pz - z1) * (pz - z1))
        val t = (((px - x1) * dx + (pz - z1) * dz) / lenSq).coerceIn(0f, 1f)
        val cx = x1 + t * dx; val cz = z1 + t * dz
        return sqrt((px - cx) * (px - cx) + (pz - cz) * (pz - cz))
    }
}
