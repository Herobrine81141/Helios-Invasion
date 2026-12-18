package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.InvasionSite
import com.example.game.model.Team
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponModelStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated OpenGL ES 2.0 3D FPS Renderer for Outpost Helios:
 * - Lit 3D boxes/panels/catwalks/containment tubes/dropship with directional sun + desert haze fog
 * - Smooth sky color transition to PURPLE on Alien Victory
 * - Distinct 3D avatars for all 10 characters (Zanfort 2x giant, Qolqas tall white + thorn spikes,
 *   Babas muscular + inflate, Nanos microscopic particle swarm, Lacy stealth translucent)
 * - Distinct first-person 3D weapon viewmodels (human mechanical vs alien plasma floating-core reload)
 * - Animated planted alien satellite device, skyward beacon beam, tracers, shockwaves, lightning trails,
 *   Narlos flash orb, and Sosop Bio-Siphon tether beam!
 */
class HeliosGlRenderer(
    private val engine: FpsGameEngine,
    private val onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var enableHaze: Boolean = true
    @Volatile var onFpsSample: ((Int) -> Unit)? = null

    private var program = 0
    private var uMvpHandle = 0
    private var uColorHandle = 0
    private var uFogColorHandle = 0
    private var uEmissiveHandle = 0
    private var uFogDensityHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private lateinit var cubeBuffer: FloatBuffer
    private var lastFrameNs = System.nanoTime()
    private var hudTickAccum = 0f
    private var animTime = 0f
    private var fpsFrameCount = 0
    private var fpsAccumSec = 0f
    private var viewportWidth = 1
    private var viewportHeight = 1

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        cubeBuffer = buildUnitCubeBuffer()
        val vert = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vert)
            GLES20.glAttachShader(it, frag)
            GLES20.glLinkProgram(it)
        }
        uMvpHandle = GLES20.glGetUniformLocation(program, "uMVP")
        uColorHandle = GLES20.glGetUniformLocation(program, "uColor")
        uFogColorHandle = GLES20.glGetUniformLocation(program, "uFogColor")
        uEmissiveHandle = GLES20.glGetUniformLocation(program, "uEmissive")
        uFogDensityHandle = GLES20.glGetUniformLocation(program, "uFogDensity")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPos")
        aNormalHandle = GLES20.glGetAttribLocation(program, "aNormal")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        animTime += dt

        fpsFrameCount++
        fpsAccumSec += dt
        if (fpsAccumSec >= 0.5f) {
            onFpsSample?.invoke((fpsFrameCount / fpsAccumSec).toInt())
            fpsFrameCount = 0
            fpsAccumSec = 0f
        }

        // Advance simulation
        engine.step(dt)

        val lp = engine.localPlayer
        val p = engine.skyPurpleProgress.coerceIn(0f, 1f)
        // Interpolate desert dusk sky -> ominous ALIEN VICTORY PURPLE sky
        val skyR = lerp(0.56f, 0.34f, p)
        val skyG = lerp(0.45f, 0.06f, p)
        val skyB = lerp(0.38f, 0.56f, p)

        GLES20.glClearColor(skyR, skyG, skyB, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val isScoped = engine.scopedToggled && (lp?.weapon?.hasScope == true)
        val fov = if (isScoped) 24f else if (lp?.isGiant == true) 76f else 68f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.1f, 180f)

        val eyeX = lp?.x ?: 0f
        val crouchOffset = if (engine.crouchToggled) 1.15f else 1.56f
        val eyeY = (lp?.y ?: 0f) + crouchOffset * (lp?.renderScale ?: 1f) + (if (lp != null) sin(lp.walkCycle) * 0.04f else 0f)
        val eyeZ = lp?.z ?: -40f
        val yawRad = Math.toRadians((lp?.yaw ?: 0f).toDouble()).toFloat()
        val pitchRad = Math.toRadians((lp?.pitch ?: 0f).toDouble()).toFloat()
        val lookX = eyeX + sin(yawRad) * cos(pitchRad)
        val lookY = eyeY - sin(pitchRad)
        val lookZ = eyeZ + cos(yawRad) * cos(pitchRad)

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uFogColorHandle, skyR, skyG, skyB)
        GLES20.glUniform1f(uFogDensityHandle, if (enableHaze) 0.011f else 0.002f)

        cubeBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)
        cubeBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormalHandle)
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)

        // 1. Opaque world geometry (Outpost Helios)
        for (b in OutpostHeliosMap.boxes) {
            if (b.a >= 0.99f) {
                drawBox(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, 0f, b.r, b.g, b.b, 1f, b.emissive)
            }
        }

        // 2. Site objective rings & beacons
        for (site in InvasionSite.entries) {
            val isPlantedHere = engine.satelliteStatus == SatelliteStatus.PLANTED && engine.satelliteSite == site
            val pulse = 0.55f + 0.45f * sin(animTime * if (isPlantedHere) 8f else 2.5f)
            val r = if (isPlantedHere) 1.0f else 0.95f
            val g = if (isPlantedHere) 0.14f else 0.72f
            val b = if (isPlantedHere) 0.22f else 0.18f
            drawBox(site.x, site.y + 0.08f, site.z, 3.8f, 0.08f, 3.8f, animTime * 15f, r, g, b, 0.45f, true)
            if (isPlantedHere) {
                // Advanced Alien Satellite Device!
                drawAlienSatellite(site.x, site.y + 0.2f, site.z, pulse)
            }
        }

        // 3. Characters (all 10 unique avatars + special ability transformations!)
        for (c in engine.combatants) {
            if (!c.alive || c.isLocalPlayer) continue
            if (c.isInvisible && c.team != lp?.team) continue
            drawCharacterAvatar(c)
        }

        // 4. Translucent world boxes (Glass catwalks, Bio-Core tubes, Shield gates)
        GLES20.glDepthMask(false)
        for (b in OutpostHeliosMap.boxes) {
            if (b.a < 0.99f) {
                drawBox(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, 0f, b.r, b.g, b.b, b.a, b.emissive)
            }
        }

        // 5. Effects: Tracers, Narlos Flash Orbs, Zapzip Lightning Trails, Babas Shockwaves, Sosop Bio-Siphon Tether
        for (t in engine.tracers) {
            val mx = (t.x1 + t.x2) * 0.5f
            val my = (t.y1 + t.y2) * 0.5f
            val mz = (t.z1 + t.z2) * 0.5f
            val dx = t.x2 - t.x1
            val dz = t.z2 - t.z1
            val yaw = Math.toDegrees(Math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val len = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.2f)
            drawBox(mx, my, mz, 0.06f, 0.06f, len, yaw, t.r, t.g, t.b, (t.life / 0.14f).coerceIn(0f, 1f), true)
        }
        for (orb in engine.flashOrbs) {
            drawBox(orb.x, orb.y, orb.z, 0.7f, 0.7f, 0.7f, animTime * 220f, 1f, 0.98f, 0.85f, 1f, true)
        }
        for (trail in engine.lightningTrails) {
            val mx = (trail.x1 + trail.x2) * 0.5f
            val mz = (trail.z1 + trail.z2) * 0.5f
            val dx = trail.x2 - trail.x1
            val dz = trail.z2 - trail.z1
            val len = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.2f)
            val yaw = Math.toDegrees(Math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val flicker = 0.5f + 0.5f * sin(animTime * 40f)
            drawBox(mx, 0.25f, mz, 0.45f, 0.5f, len, yaw, 0.2f, 0.9f, 1.0f, 0.6f * flicker, true)
        }
        for (sw in engine.shockwaves) {
            drawBox(sw.x, sw.y, sw.z, sw.radius * 1.4f, 0.18f, sw.radius * 1.4f, animTime * 90f, 1.0f, 0.45f, 0.18f, (sw.life / 0.65f).coerceIn(0f, 0.6f), true)
        }
        engine.activeBioTether?.let { tether ->
            val src = engine.combatants.firstOrNull { it.id == tether.sourceId && it.alive }
            val tgt = engine.combatants.firstOrNull { it.id == tether.targetId && it.alive }
            if (src != null && tgt != null) {
                val mx = (src.x + tgt.x) * 0.5f
                val my = (src.y + tgt.y) * 0.5f + 1.1f
                val mz = (src.z + tgt.z) * 0.5f
                val dx = tgt.x - src.x
                val dz = tgt.z - src.z
                val len = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.2f)
                val yaw = Math.toDegrees(Math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                drawBox(mx, my, mz, 0.18f, 0.18f, len, yaw, 1.0f, 0.16f, 0.56f, 0.85f, true)
            }
        }
        GLES20.glDepthMask(true)

        // 6. First-person 3D Weapon Viewmodel (skip when scoped or in microscopic swarm!)
        if (lp != null && lp.alive && !isScoped && !lp.isSwarm) {
            drawFirstPersonWeapon(lp)
        }

        // Emit HUD snapshot at ~20Hz
        hudTickAccum += dt
        if (hudTickAccum >= 0.05f) {
            hudTickAccum = 0f
            onHudTick(engine.snapshot())
        }
    }

    private fun drawAlienSatellite(x: Float, y: Float, z: Float, pulse: Float) {
        // Base tripod
        drawBox(x, y + 0.45f, z, 1.5f, 0.9f, 1.5f, 0f, 0.12f, 0.08f, 0.16f, 1f, false)
        // Rotating crimson/purple energy core
        drawBox(x, y + 1.65f, z, 0.95f, 1.5f, 0.95f, animTime * 85f, 0.96f, 0.16f, 0.35f, 1f, true)
        // Dish vanes
        drawBox(x, y + 2.5f, z, 2.8f, 0.16f, 0.55f, -animTime * 45f, 0.65f, 0.2f, 0.95f, 0.95f, true)
        drawBox(x, y + 2.5f, z, 0.55f, 0.16f, 2.8f, -animTime * 45f, 0.65f, 0.2f, 0.95f, 0.95f, true)
        // Skyward invasion beam
        drawBox(x, y + 22f, z, 0.35f * pulse + 0.18f, 44f, 0.35f * pulse + 0.18f, animTime * 30f, 0.85f, 0.12f, 0.55f, 0.52f, true)
    }

    private fun drawCharacterAvatar(c: Combatant) {
        // Nanos microscopic swarm form: swirling glowing red/purple particle cloud!
        if (c.isSwarm) {
            for (i in 0 until 10) {
                val a = animTime * 6f + i * (2f * PI.toFloat() / 10f)
                val ox = cos(a) * (0.45f + 0.25f * sin(animTime * 4f + i))
                val oy = 0.8f + sin(a * 1.4f) * 0.45f
                val oz = sin(a) * 0.45f
                drawBox(c.x + ox, c.y + oy, c.z + oz, 0.18f, 0.18f, 0.18f, animTime * 180f, 0.98f, 0.18f, 0.32f, 0.9f, true)
            }
            return
        }

        val s = c.renderScale
        val h = c.character.heightScale * s
        val w = c.character.widthScale * s
        val (pr, pg, pb) = c.character.primaryColorRgb
        val (sr, sg, sb) = c.character.secondaryColorRgb
        val (ar, ag, ab) = c.character.accentColorRgb
        val alpha = if (c.isInvisible) 0.28f else 1.0f
        val swing = sin(c.walkCycle) * 0.22f * s

        // Legs
        drawBox(c.x - 0.18f * w, c.y + 0.42f * h, c.z + swing, 0.26f * w, 0.84f * h, 0.26f * w, c.yaw, pr, pg, pb, alpha, false)
        drawBox(c.x + 0.18f * w, c.y + 0.42f * h, c.z - swing, 0.26f * w, 0.84f * h, 0.26f * w, c.yaw, pr, pg, pb, alpha, false)
        // Torso
        drawBox(c.x, c.y + 1.15f * h, c.z, 0.62f * w, 0.72f * h, 0.38f * w, c.yaw, sr, sg, sb, alpha, false)
        // Shoulders/Arms
        drawBox(c.x - 0.46f * w, c.y + 1.15f * h, c.z, 0.24f * w, 0.62f * h, 0.26f * w, c.yaw, pr, pg, pb, alpha, false)
        drawBox(c.x + 0.46f * w, c.y + 1.15f * h, c.z, 0.24f * w, 0.62f * h, 0.26f * w, c.yaw, pr, pg, pb, alpha, false)
        // Head & glowing faction visor
        drawBox(c.x, c.y + 1.72f * h, c.z, 0.42f * s, 0.42f * h, 0.42f * s, c.yaw, pr, pg, pb, alpha, false)
        drawBox(c.x, c.y + 1.76f * h, c.z + 0.20f * s, 0.34f * s, 0.11f * h, 0.10f * s, c.yaw, ar, ag, ab, alpha, true)

        // Qolqas Thorn Armor visual spikes!
        if (c.hasThornArmor) {
            for (i in 0 until 6) {
                val ang = i * 60f + animTime * 25f
                val rad = Math.toRadians(ang.toDouble()).toFloat()
                drawBox(
                    c.x + cos(rad) * 0.58f * w,
                    c.y + 1.05f * h + (i % 2) * 0.35f,
                    c.z + sin(rad) * 0.58f * w,
                    0.20f, 0.48f, 0.20f, ang,
                    0.25f, 0.95f, 0.48f, 0.95f, true
                )
            }
        }

        // Team indicator diamond above head (blue for Humans, red for Aliens)
        val indR = if (c.team == Team.HUMANS) 0.13f else 0.98f
        val indG = if (c.team == Team.HUMANS) 0.59f else 0.20f
        val indB = if (c.team == Team.HUMANS) 0.95f else 0.24f
        drawBox(c.x, c.y + 2.25f * h, c.z, 0.26f, 0.26f, 0.26f, animTime * 110f, indR, indG, indB, 0.95f, true)
    }

    private fun drawFirstPersonWeapon(lp: Combatant) {
        val w = lp.weapon
        val isAlien = w.team == Team.ALIENS
        val reloadNorm = if (lp.reloadTimer > 0f && w.reloadSeconds > 0f) {
            (1f - lp.reloadTimer / w.reloadSeconds).coerceIn(0f, 1f)
        } else 0f

        val bobX = cos(lp.walkCycle * 0.5f) * 0.015f
        val bobY = sin(lp.walkCycle) * 0.014f
        val recoilZ = engine.recoilOffset * 0.28f

        // Render in camera space by clearing depth buffer and setting identity view matrix
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.setIdentityM(viewMatrix, 0)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val baseX = 0.30f + bobX
        val baseY = -0.26f + bobY - if (reloadNorm > 0f && !isAlien) sin(reloadNorm * PI.toFloat()) * 0.16f else 0f
        val baseZ = -0.62f + recoilZ
        val yawRot = if (reloadNorm > 0f && !isAlien) sin(reloadNorm * PI.toFloat()) * 18f else 0f

        if (isAlien) {
            // Advanced Alien Bio-Tech Weapon silhouette (obsidian curved shell + glowing crimson core!)
            val length = when (w.category) {
                WeaponCategory.SNIPER -> 0.85f
                WeaponCategory.RIFLE, WeaponCategory.MACHINE_GUN -> 0.65f
                WeaponCategory.SHOTGUN -> 0.58f
                WeaponCategory.MELEE -> 0.42f
                else -> 0.40f
            }
            val height = if (w.category == WeaponCategory.MELEE) 0.16f else 0.11f
            drawBox(baseX, baseY, baseZ - length * 0.2f, 0.09f, height, length, yawRot, 0.16f, 0.07f, 0.10f, 1f, false)
            // Glowing crimson energy rails
            drawBox(baseX - 0.052f, baseY + 0.02f, baseZ - length * 0.25f, 0.022f, 0.032f, length * 0.82f, yawRot, 1.0f, 0.18f, 0.28f, 1f, true)
            drawBox(baseX + 0.052f, baseY + 0.02f, baseZ - length * 0.25f, 0.022f, 0.032f, length * 0.82f, yawRot, 1.0f, 0.18f, 0.28f, 1f, true)

            // ALIEN-TECHNOLOGY RELOAD ANIMATION: Core levitates upward, spins rapidly, then snaps back!
            if (w.category != WeaponCategory.MELEE) {
                val lift = if (reloadNorm > 0f) sin(reloadNorm * PI.toFloat()) * 0.20f else 0f
                val spin = if (reloadNorm > 0f) reloadNorm * 720f else animTime * 40f
                drawBox(baseX, baseY + 0.07f + lift, baseZ - 0.05f, 0.068f, 0.068f, 0.11f, spin, 0.82f, 0.22f, 1.0f, 1f, true)
            }
            if (engine.muzzleFlashTimer > 0f) {
                drawBox(baseX, baseY + 0.02f, baseZ - length * 0.72f, 0.18f, 0.18f, 0.18f, animTime * 360f, 1.0f, 0.2f, 0.4f, 0.9f, true)
            }
        } else {
            // Armed Humans Force tactical metallic weapon silhouette
            val length = when (w.modelStyle) {
                WeaponModelStyle.SNIPER -> 0.88f
                WeaponModelStyle.RIFLE, WeaponModelStyle.BULLPUP, WeaponModelStyle.LMG -> 0.64f
                WeaponModelStyle.SHOTGUN -> 0.56f
                WeaponModelStyle.KNIFE_STRAIGHT, WeaponModelStyle.KNIFE_CURVED, WeaponModelStyle.KNIFE_BUTTERFLY, WeaponModelStyle.KNIFE_DUAL, WeaponModelStyle.KNIFE_WHIP -> 0.36f
                else -> 0.34f
            }
            // Receiver body
            drawBox(baseX, baseY, baseZ - length * 0.2f, 0.075f, 0.10f, length, yawRot, 0.22f, 0.26f, 0.31f, 1f, false)
            // Human faction blue accent rail
            drawBox(baseX, baseY + 0.058f, baseZ - length * 0.18f, 0.04f, 0.018f, length * 0.55f, yawRot, 0.13f, 0.59f, 0.95f, 1f, true)
            // Magazine drop reload animation
            if (w.category != WeaponCategory.MELEE) {
                val magDrop = if (reloadNorm > 0f) sin(reloadNorm * PI.toFloat()) * 0.18f else 0f
                drawBox(baseX, baseY - 0.10f - magDrop, baseZ - 0.08f, 0.042f, 0.13f, 0.06f, yawRot, 0.12f, 0.14f, 0.18f, 1f, false)
            }
            // Scope optic for sniper/scoped rifles
            if (w.hasScope) {
                drawBox(baseX, baseY + 0.09f, baseZ - 0.10f, 0.048f, 0.048f, 0.22f, yawRot, 0.12f, 0.14f, 0.16f, 1f, false)
            }
            if (engine.muzzleFlashTimer > 0f) {
                drawBox(baseX, baseY + 0.02f, baseZ - length * 0.72f, 0.16f, 0.16f, 0.16f, animTime * 360f, 1.0f, 0.90f, 0.35f, 0.9f, true)
            }
        }
    }

    private fun drawBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Boolean
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uColorHandle, r, g, b, a)
        GLES20.glUniform1f(uEmissiveHandle, if (emissive) 1.0f else 0.0f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun buildUnitCubeBuffer(): FloatBuffer {
        // 36 vertices, each: x, y, z, nx, ny, nz
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f,-0.5f, 0.5f, 0f,0f,1f,  0.5f,-0.5f, 0.5f, 0f,0f,1f,  0.5f, 0.5f, 0.5f, 0f,0f,1f,
            -0.5f,-0.5f, 0.5f, 0f,0f,1f,  0.5f, 0.5f, 0.5f, 0f,0f,1f, -0.5f, 0.5f, 0.5f, 0f,0f,1f,
            // Back (-Z)
             0.5f,-0.5f,-0.5f, 0f,0f,-1f, -0.5f,-0.5f,-0.5f, 0f,0f,-1f, -0.5f, 0.5f,-0.5f, 0f,0f,-1f,
             0.5f,-0.5f,-0.5f, 0f,0f,-1f, -0.5f, 0.5f,-0.5f, 0f,0f,-1f,  0.5f, 0.5f,-0.5f, 0f,0f,-1f,
            // Left (-X)
            -0.5f,-0.5f,-0.5f,-1f,0f,0f, -0.5f,-0.5f, 0.5f,-1f,0f,0f, -0.5f, 0.5f, 0.5f,-1f,0f,0f,
            -0.5f,-0.5f,-0.5f,-1f,0f,0f, -0.5f, 0.5f, 0.5f,-1f,0f,0f, -0.5f, 0.5f,-0.5f,-1f,0f,0f,
            // Right (+X)
             0.5f,-0.5f, 0.5f, 1f,0f,0f,  0.5f,-0.5f,-0.5f, 1f,0f,0f,  0.5f, 0.5f,-0.5f, 1f,0f,0f,
             0.5f,-0.5f, 0.5f, 1f,0f,0f,  0.5f, 0.5f,-0.5f, 1f,0f,0f,  0.5f, 0.5f, 0.5f, 1f,0f,0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f, 0f,1f,0f,  0.5f, 0.5f, 0.5f, 0f,1f,0f,  0.5f, 0.5f,-0.5f, 0f,1f,0f,
            -0.5f, 0.5f, 0.5f, 0f,1f,0f,  0.5f, 0.5f,-0.5f, 0f,1f,0f, -0.5f, 0.5f,-0.5f, 0f,1f,0f,
            // Bottom (-Y)
            -0.5f,-0.5f,-0.5f, 0f,-1f,0f,  0.5f,-0.5f,-0.5f, 0f,-1f,0f,  0.5f,-0.5f, 0.5f, 0f,-1f,0f,
            -0.5f,-0.5f,-0.5f, 0f,-1f,0f,  0.5f,-0.5f, 0.5f, 0f,-1f,0f, -0.5f,-0.5f, 0.5f, 0f,-1f,0f
        )
        return ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(v)
            position(0)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                vNormal = aNormal;
                vDepth = gl_Position.z;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uFogColor;
            uniform float uEmissive;
            uniform float uFogDensity;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                vec3 sunDir = normalize(vec3(0.45, 0.80, -0.38));
                float diff = max(dot(normalize(vNormal), sunDir), 0.0);
                float light = mix(0.42 + 0.58 * diff, 1.0, uEmissive);
                vec3 baseCol = uColor.rgb * light;
                float fogFactor = clamp(1.0 - exp(-vDepth * uFogDensity), 0.0, 0.72);
                vec3 finalCol = mix(baseCol, uFogColor, fogFactor * (1.0 - uEmissive * 0.65));
                gl_FragColor = vec4(finalCol, uColor.a);
            }
        """
    }
}
