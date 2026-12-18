package com.example.ui.screens

import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.engine.FpsAudioEngine
import com.example.game.engine.FpsGameEngine
import com.example.game.engine.HeliosGlRenderer
import com.example.game.engine.HudSnapshot
import com.example.game.engine.MatchPhase
import com.example.game.engine.SatelliteStatus
import com.example.game.model.FireMode
import com.example.game.model.GameSettings
import com.example.game.model.InvasionSite
import com.example.game.model.Team
import com.example.game.model.WeaponRoster
import com.example.game.model.WeaponSpec
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BioCyan
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.MatchGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.hypot

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FpsGameScreen(
    localDisplayName: String,
    team: Team,
    characterId: String,
    initialWeaponId: String,
    settings: GameSettings,
    onWeaponChanged: (WeaponSpec) -> Unit,
    onOpenSettings: () -> Unit,
    onSatelliteChanged: (String, String, Long) -> Unit,
    onMatchFinished: (Boolean, Int, Long) -> Unit,
    onExitMatch: () -> Unit
) {
    BackHandler(onBack = onExitMatch)

    val context = LocalContext.current
    val audio = remember { FpsAudioEngine(context) }
    val engine = remember {
        FpsGameEngine(
            audio = audio,
            onMatchEnded = { won, kills, xp, _, _ ->
                onMatchFinished(won, kills, xp)
            },
            onSatelliteChanged = onSatelliteChanged
        )
    }

    var hud by remember { mutableStateOf(HudSnapshot()) }
    var currentFps by remember { mutableIntStateOf(60) }
    var showWeaponPicker by remember { mutableStateOf(false) }

    val renderer = remember {
        HeliosGlRenderer(engine) { snap ->
            hud = snap
        }.apply {
            onFpsSample = { currentFps = it }
        }
    }

    LaunchedEffect(settings) {
        audio.masterVolume = settings.masterVolume
        audio.sfxVolume = settings.sfxVolume
        audio.voiceLinesEnabled = settings.voiceLinesEnabled
        renderer.enableHaze = settings.desertHaze
        engine.autoFireEnabled = settings.fireMode == FireMode.AUTO
    }

    LaunchedEffect(Unit) {
        engine.startNewMatch(localDisplayName, team, characterId, initialWeaponId)
    }

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    val teamColor = if (hud.localTeam == Team.HUMANS) HumanBlue else AlienRed
    val btnScale = settings.buttonScale.coerceIn(0.8f, 1.35f)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // 1. Hardware-accelerated OpenGL ES 2.0 3D FPS World
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(settings.lookSensitivity, settings.adsSensitivity, settings.invertYAxis, hud.isScoped) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sens = (if (hud.isScoped) settings.adsSensitivity else settings.lookSensitivity) * 0.24f
                        val invert = if (settings.invertYAxis) -1f else 1f
                        // Negate X so dragging right turns right in our look-at coordinate frame
                        engine.applyLookDelta(
                            dxDeg = -dragAmount.x * sens,
                            dyDeg = dragAmount.y * sens * settings.verticalAxisMultiplier * invert
                        )
                    }
                }
        )

        // 2. Sniper Scope Overlay
        if (hud.isScoped) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension * 0.40f
                val scopePath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                }
                drawPath(scopePath, color = Color(0xD9000000))
                drawCircle(teamColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = 3f))
                drawLine(Color.Black, Offset(cx - radius, cy), Offset(cx + radius, cy), strokeWidth = 2f)
                drawLine(Color.Black, Offset(cx, cy - radius), Offset(cx, cy + radius), strokeWidth = 2f)
            }
        }

        // 3. Damage Red Flash Vignette
        if (hud.damageFlashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AlienRed.copy(alpha = hud.damageFlashAlpha * 0.35f))
            )
        }

        // 4. Narlos Blinding Light Flash Overlay (5s full white for enemies, 3s milder for teammates)
        if (hud.blindedAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = hud.blindedAlpha.coerceIn(0f, 0.94f)))
            )
        }

        // 5. Center Crosshair & Hit Marker
        if (hud.phase == MatchPhase.PLAYING) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCrosshair(
                    center = center,
                    style = settings.crosshairStyle,
                    color = Color(settings.crosshairColorHex),
                    armLength = settings.crosshairSize,
                    thickness = settings.crosshairThickness,
                    gap = settings.crosshairGap
                )
                if (hud.hitMarkerAlpha > 0.05f) {
                    val hm = Color.White.copy(alpha = hud.hitMarkerAlpha)
                    drawLine(hm, Offset(center.x - 14f, center.y - 14f), Offset(center.x - 6f, center.y - 6f), strokeWidth = 3f)
                    drawLine(hm, Offset(center.x + 14f, center.y - 14f), Offset(center.x + 6f, center.y - 6f), strokeWidth = 3f)
                    drawLine(hm, Offset(center.x - 14f, center.y + 14f), Offset(center.x - 6f, center.y + 6f), strokeWidth = 3f)
                    drawLine(hm, Offset(center.x + 14f, center.y + 14f), Offset(center.x + 6f, center.y + 6f), strokeWidth = 3f)
                }
            }
        }

        // 6. HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === TOP BAR: Radar | Team Alive & Satellite Countdown | Controls ===
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Outpost Helios Live Mini-Map Radar
                    OutpostRadar(hud = hud, modifier = Modifier.size(92.dp))

                    // Team Scores + Satellite Countdown
                    Surface(
                        color = SurfaceGlass,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "HUMANS ${hud.humansAlive}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HumanBlue
                                )
                                Text("VS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = "${hud.aliensAlive} ALIENS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AlienRed
                                )
                            }
                            if (hud.satelliteStatus == SatelliteStatus.PLANTED && hud.satelliteSite != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "SITE ${hud.satelliteSite!!.code} • ${hud.satelliteCountdownSec.toInt()}s TO INVASION",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AlienRed
                                )
                            } else {
                                Text(
                                    text = hud.currentZoneName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarGold
                                )
                            }
                        }
                    }

                    // Top-right quick buttons
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = TextPrimary)
                            }
                            IconButton(onClick = onExitMatch, modifier = Modifier.testTag("exit_match_button")) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit Match", tint = TextPrimary)
                            }
                        }
                        if (settings.showFpsCounter) {
                            Text(
                                text = "$currentFps FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MatchGreen
                            )
                        }
                    }
                }

                // === TOP VICTORY BANNER (EXACT TEXT!) ===
                AnimatedVisibility(
                    visible = hud.phase != MatchPhase.PLAYING,
                    enter = slideInVertically { -it }
                ) {
                    val isAliensWin = hud.phase == MatchPhase.ALIENS_WIN
                    val bannerColor = if (isAliensWin) AlienRed else HumanBlue
                    val exactText = if (isAliensWin) "Aliens INVADED!" else "Humans Win!"
                    Surface(
                        color = bannerColor.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                            .testTag("victory_banner")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = exactText,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { engine.startNewMatch(localDisplayName, team, characterId, initialWeaponId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                                ) {
                                    Text("Play Again", color = bannerColor, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onExitMatch,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBg)
                                ) {
                                    Text("Main Menu", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // Status & Ability Notices + Kill Feed
                if (hud.statusNotice.isNotBlank()) {
                    Surface(
                        color = SurfaceGlass,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = hud.statusNotice,
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (settings.killFeedEnabled && hud.killFeed.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        hud.killFeed.take(3).forEach { kf ->
                            Surface(color = Color(0x99070B11), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "${kf.killerName} [${kf.weaponName}] ${kf.victimName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (kf.killerTeam == Team.HUMANS) HumanBlue else AlienRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Vanel enemy reveal banner
                if (hud.enemiesRevealed) {
                    Surface(color = HumanBlue.copy(alpha = 0.85f), shape = RoundedCornerShape(6.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(
                            text = "ENEMIES REVEALED ON RADAR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // === BOTTOM HUD: Controls, Ability Button, Weapon Bar, HP ===
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Contextual Satellite Plant / Destroy OR Zanfort Grab / Throw Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (hud.localTeam == Team.ALIENS && hud.satelliteStatus == SatelliteStatus.NONE && hud.nearSite != null) {
                        Surface(
                            color = AlienRed.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                                .pointerInteropFilter { ev ->
                                    engine.plantHeld = ev.action == MotionEvent.ACTION_DOWN || ev.action == MotionEvent.ACTION_MOVE
                                    true
                                }
                                .testTag("plant_satellite_button")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.RocketLaunch, contentDescription = "Plant", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("HOLD TO PLANT SATELLITE (${hud.nearSite!!.code})", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                                if (hud.plantProgress > 0f) {
                                    LinearProgressIndicator(progress = { hud.plantProgress }, modifier = Modifier.width(180.dp).height(4.dp), color = Color.White)
                                }
                            }
                        }
                    } else if (hud.localTeam == Team.HUMANS && hud.satelliteStatus == SatelliteStatus.PLANTED && hud.nearSite == hud.satelliteSite) {
                        Surface(
                            color = HumanBlue.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
                                .pointerInteropFilter { ev ->
                                    engine.destroyHeld = ev.action == MotionEvent.ACTION_DOWN || ev.action == MotionEvent.ACTION_MOVE
                                    true
                                }
                                .testTag("destroy_satellite_button")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Warning, contentDescription = "Destroy", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("HOLD TO DESTROY SATELLITE", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                                if (hud.destroyProgress > 0f) {
                                    LinearProgressIndicator(progress = { hud.destroyProgress }, modifier = Modifier.width(180.dp).height(4.dp), color = Color.White)
                                }
                            }
                        }
                    }

                    if (hud.isGiant) {
                        Spacer(Modifier.width(8.dp))
                        if (!hud.hasGrabbedEnemy && hud.nearbyGrabbableEnemy) {
                            Button(
                                onClick = { engine.zanfortGrabOrThrow(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGold)
                            ) {
                                Text("GRAB ENEMY", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else if (hud.hasGrabbedEnemy) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { engine.zanfortGrabOrThrow(false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolarGold)
                                ) {
                                    Text("THROW (30%)", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { engine.zanfortGrabOrThrow(true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AlienRed)
                                ) {
                                    Text("SLAM ELIM", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val stickContent: @Composable () -> Unit = {
                        VirtualThumbstick(
                            sizeDp = (116f * btnScale).dp,
                            accent = teamColor,
                            onMove = { mx, my ->
                                engine.moveInputX = mx
                                engine.moveInputY = my
                            }
                        )
                    }

                    val actionsContent: @Composable () -> Unit = {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Dedicated Character Special Ability Button!
                                AbilityButton(
                                    label = hud.localAbility.shortLabel,
                                    accent = teamColor,
                                    activeRemaining = hud.abilityActiveRemaining,
                                    cooldownRemaining = hud.abilityCooldownRemaining,
                                    onClick = { engine.activateLocalAbility() }
                                )

                                // Reload
                                Surface(
                                    color = SurfaceGlass,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .border(1.dp, BorderGlassColor, CircleShape)
                                        .clickable { engine.reloadLocal() }
                                        .testTag("reload_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Reload", tint = TextPrimary)
                                    }
                                }

                                // Jump
                                Surface(
                                    color = SurfaceGlass,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .border(1.dp, BorderGlassColor, CircleShape)
                                        .clickable { engine.jumpLocal() }
                                        .testTag("jump_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Jump", tint = TextPrimary)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Weapon Select button inside match (uses team arsenal!)
                                Surface(
                                    color = SurfaceGlass,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .border(1.dp, teamColor, CircleShape)
                                        .clickable { showWeaponPicker = true }
                                        .testTag("in_game_weapon_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Inventory2, contentDescription = "Weapon Arsenal", tint = teamColor)
                                    }
                                }

                                // Scope toggle (shown when weapon supports scope)
                                if (WeaponRoster.forTeam(hud.localTeam).firstOrNull { it.name == hud.weaponName }?.hasScope == true) {
                                    Surface(
                                        color = if (hud.isScoped) teamColor else SurfaceGlass,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .border(1.dp, teamColor, CircleShape)
                                            .clickable { engine.scopedToggled = !engine.scopedToggled }
                                            .testTag("scope_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Scope", tint = Color.White)
                                        }
                                    }
                                }

                                // FIRE button
                                Surface(
                                    color = if (hud.isSwarm) Color(0x66475569) else teamColor.copy(alpha = 0.88f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size((72f * btnScale).dp)
                                        .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                        .pointerInteropFilter { ev ->
                                            engine.firingHeld = ev.action == MotionEvent.ACTION_DOWN || ev.action == MotionEvent.ACTION_MOVE
                                            true
                                        }
                                        .testTag("fire_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.GpsFixed, contentDescription = "Fire", tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (settings.leftHandedHud) {
                        actionsContent()
                        stickContent()
                    } else {
                        stickContent()
                        actionsContent()
                    }
                }

                // Bottom Status Strip: HP Bar | Status Chips | Ammo & Weapon
                Surface(
                    color = SurfaceGlass,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderGlassColor, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "HP ${hud.hp}/${hud.maxHp}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (hud.hp < 35) AlienRed else Color.White
                                )
                                if (hud.isGiant) StatusChip("2X GIANT", SolarGold)
                                if (hud.isInvisible) StatusChip("CLOAK", BioCyan)
                                if (hud.isSwarm) StatusChip("SWARM", AlienRed)
                                if (hud.damageBuffActive) StatusChip("+30% DMG", SolarGold)
                                if (hud.thornArmorActive) StatusChip("THORNS", MatchGreen)
                                if (hud.bioSiphonActive) StatusChip("SIPHON", AlienRed)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (hud.hp < 35) AlienRed else teamColor,
                                trackColor = Color(0xFF1F2A3A),
                                modifier = Modifier.fillMaxWidth(0.9f).height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = hud.weaponName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = teamColor
                            )
                            Text(
                                text = if (hud.isReloading) "RELOADING..." else "${hud.ammoInMag} / ${hud.reserveAmmo}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWeaponPicker) {
        val currentTeamWeaponId = WeaponRoster.forTeam(hud.localTeam).firstOrNull { it.name == hud.weaponName }?.id ?: initialWeaponId
        WeaponArsenalDialog(
            team = hud.localTeam,
            selectedWeaponId = currentTeamWeaponId,
            onSelectWeapon = { weapon ->
                engine.equipWeaponForLocal(weapon)
                onWeaponChanged(weapon)
            },
            onDismiss = { showWeaponPicker = false }
        )
    }
}

private val BorderGlassColor = Color(0xFF334155)

@Composable
private fun StatusChip(label: String, color: Color) {
    Surface(color = color.copy(alpha = 0.25f), shape = RoundedCornerShape(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
    }
}

@Composable
private fun AbilityButton(
    label: String,
    accent: Color,
    activeRemaining: Float,
    cooldownRemaining: Float,
    onClick: () -> Unit
) {
    val isActive = activeRemaining > 0f
    val onCd = cooldownRemaining > 0f && !isActive
    val bg = when {
        isActive -> SolarGold
        onCd -> Color(0xAA1E293B)
        else -> accent.copy(alpha = 0.85f)
    }
    Surface(
        color = bg,
        shape = CircleShape,
        modifier = Modifier
            .size(58.dp)
            .border(2.dp, if (isActive) Color.White else accent, CircleShape)
            .clickable(enabled = !onCd && !isActive, onClick = onClick)
            .testTag("special_ability_button")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isActive) Icons.Filled.FlashOn else Icons.Filled.Bolt,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = when {
                    isActive -> "${activeRemaining.toInt()}s"
                    onCd -> "${cooldownRemaining.toInt()}s"
                    else -> label
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                color = Color.White
            )
        }
    }
}

@Composable
private fun VirtualThumbstick(
    sizeDp: androidx.compose.ui.unit.Dp,
    accent: Color,
    onMove: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxR = 88f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .background(Color(0x440F172A), CircleShape)
            .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val candidate = knob + dragAmount
                    val len = hypot(candidate.x, candidate.y)
                    knob = if (len > maxR) candidate * (maxR / len) else candidate
                    // Note: up swipe = -Y -> forward (+1)
                    onMove((knob.x / maxR).coerceIn(-1f, 1f), (-knob.y / maxR).coerceIn(-1f, 1f))
                }
            }
            .testTag("movement_thumbstick")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(accent.copy(alpha = 0.8f), radius = 26f, center = c + knob)
            drawCircle(Color.White.copy(alpha = 0.5f), radius = 26f, center = c + knob, style = Stroke(2f))
        }
    }
}

@Composable
private fun OutpostRadar(hud: HudSnapshot, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xCC070B11),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val mapScale = size.width / 112f
            fun toRadar(wx: Float, wz: Float): Offset =
                Offset(size.width * 0.5f + wx * mapScale, size.height * 0.5f + wz * mapScale)

            // Draw Sites A, B, C markers
            InvasionSite.entries.forEach { site ->
                val p = toRadar(site.x, site.z)
                val planted = hud.satelliteStatus == SatelliteStatus.PLANTED && hud.satelliteSite == site
                drawCircle(if (planted) AlienRed else SolarGold, radius = if (planted) 6f else 4f, center = p)
            }

            // Draw players (allies + Vanel-revealed enemies!)
            hud.radarDots.forEach { dot ->
                val show = dot.isLocal || dot.isTeamHuman == (hud.localTeam == Team.HUMANS) || dot.isRevealedEnemy
                if (show) {
                    val p = toRadar(dot.x, dot.z)
                    val col = when {
                        dot.isLocal -> Color.White
                        dot.isRevealedEnemy -> SolarGold
                        dot.isTeamHuman -> HumanBlue
                        else -> AlienRed
                    }
                    drawCircle(col, radius = if (dot.isLocal) 4.5f else 3.5f, center = p)
                }
            }
        }
    }
}
