package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.model.CrosshairStyle
import com.example.game.model.FireMode
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderBright
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.MatchGreenBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsDialog(
    initialSettings: GameSettings,
    onSave: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val tabs = listOf("Graphics", "Crosshair", "Controls", "Sensitivity", "General")
    var selectedTab by remember { mutableIntStateOf(0) }
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .border(1.5.dp, BorderBright, RoundedCornerShape(16.dp))
                .testTag("settings_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "GAME SETTINGS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Settings", tint = TextPrimary)
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    edgePadding = 0.dp
                ) {
                    tabs.forEachIndexed { idx, label ->
                        androidx.compose.material3.Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    label,
                                    color = if (selectedTab == idx) HumanBlue else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.testTag("settings_tab_${label.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> GraphicsTab(draft) { draft = it }
                        1 -> CrosshairTab(draft) { draft = it }
                        2 -> ControlsTab(draft) { draft = it }
                        3 -> SensitivityTab(draft) { draft = it }
                        4 -> GeneralTab(draft) { draft = it }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        onSave(draft)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HumanBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_settings_button")
                ) {
                    Text("APPLY SETTINGS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun GraphicsTab(s: GameSettings, onChange: (GameSettings) -> Unit) {
    SettingSection("Quality Preset") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GraphicsQuality.entries.forEach { q ->
                FilterChip(
                    selected = s.graphicsQuality == q,
                    onClick = { onChange(s.copy(graphicsQuality = q)) },
                    label = { Text(q.label) }
                )
            }
        }
    }
    SettingSection("Frame Rate Cap (${s.fpsLimit} FPS)") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90, 120).forEach { cap ->
                FilterChip(
                    selected = s.fpsLimit == cap,
                    onClick = { onChange(s.copy(fpsLimit = cap)) },
                    label = { Text("${cap}Hz") }
                )
            }
        }
    }
    ToggleRow("Dynamic Shadows", "Render grounded contact & directional shading", s.dynamicShadows) {
        onChange(s.copy(dynamicShadows = it))
    }
    ToggleRow("Outpost Desert Haze", "Atmospheric fog across Outpost Helios canyon", s.desertHaze) {
        onChange(s.copy(desertHaze = it))
    }
    SliderRow("Particle Density", "${(s.particleDensity * 100).toInt()}%", s.particleDensity, 0.25f..1.0f) {
        onChange(s.copy(particleDensity = it))
    }
}

@Composable
private fun CrosshairTab(s: GameSettings, onChange: (GameSettings) -> Unit) {
    // Live Crosshair Preview Box
    Surface(
        color = ObsidianBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(90.dp)) {
                drawCrosshair(
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = s.crosshairStyle,
                    color = Color(s.crosshairColorHex),
                    armLength = s.crosshairSize,
                    thickness = s.crosshairThickness,
                    gap = s.crosshairGap
                )
            }
        }
    }

    SettingSection("Style") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CrosshairStyle.entries.forEach { st ->
                FilterChip(
                    selected = s.crosshairStyle == st,
                    onClick = { onChange(s.copy(crosshairStyle = st)) },
                    label = { Text(st.label.substringBefore(" ")) }
                )
            }
        }
    }

    SettingSection("Color") {
        val swatches = listOf(0xFF22C55E, 0xFF38BDF8, 0xFFEF4444, 0xFFF59E0B, 0xFFFFFFFF, 0xFFE879F9)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            swatches.forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(hex), CircleShape)
                        .border(
                            width = if (s.crosshairColorHex == hex) 3.dp else 1.dp,
                            color = if (s.crosshairColorHex == hex) TextPrimary else BorderSubtle,
                            shape = CircleShape
                        )
                        .clickable { onChange(s.copy(crosshairColorHex = hex)) }
                )
            }
        }
    }

    SliderRow("Size", "${s.crosshairSize.toInt()} px", s.crosshairSize, 6f..34f) {
        onChange(s.copy(crosshairSize = it))
    }
    SliderRow("Thickness", String.format("%.1f", s.crosshairThickness), s.crosshairThickness, 1f..6f) {
        onChange(s.copy(crosshairThickness = it))
    }
    SliderRow("Center Gap", "${s.crosshairGap.toInt()} px", s.crosshairGap, 0f..16f) {
        onChange(s.copy(crosshairGap = it))
    }
}

@Composable
private fun ControlsTab(s: GameSettings, onChange: (GameSettings) -> Unit) {
    SettingSection("Fire Mode") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FireMode.entries.forEach { mode ->
                FilterChip(
                    selected = s.fireMode == mode,
                    onClick = { onChange(s.copy(fireMode = mode)) },
                    label = { Text(mode.label) }
                )
            }
        }
    }
    ToggleRow("Left-Handed HUD Layout", "Mirror movement stick and action buttons", s.leftHandedHud) {
        onChange(s.copy(leftHandedHud = it))
    }
    ToggleRow("Gyroscope Aim Assist", "Fine aim adjustment using device motion", s.gyroscopeAim) {
        onChange(s.copy(gyroscopeAim = it))
    }
    ToggleRow("Toggle ADS / Sniper Scope", "Tap to zoom instead of holding button", s.toggleAds) {
        onChange(s.copy(toggleAds = it))
    }
    SliderRow("HUD Button Scale", "${(s.buttonScale * 100).toInt()}%", s.buttonScale, 0.8f..1.35f) {
        onChange(s.copy(buttonScale = it))
    }
}

@Composable
private fun SensitivityTab(s: GameSettings, onChange: (GameSettings) -> Unit) {
    SliderRow("Camera Look Sensitivity", String.format("%.2fx", s.lookSensitivity), s.lookSensitivity, 0.3f..2.5f) {
        onChange(s.copy(lookSensitivity = it))
    }
    SliderRow("ADS / Sniper Scope Sensitivity", String.format("%.2fx", s.adsSensitivity), s.adsSensitivity, 0.2f..1.8f) {
        onChange(s.copy(adsSensitivity = it))
    }
    SliderRow("Vertical Axis Multiplier", String.format("%.2fx", s.verticalAxisMultiplier), s.verticalAxisMultiplier, 0.4f..1.5f) {
        onChange(s.copy(verticalAxisMultiplier = it))
    }
    ToggleRow("Invert Vertical Look (Y-Axis)", "Reverse swipe-up and swipe-down camera pitch", s.invertYAxis) {
        onChange(s.copy(invertYAxis = it))
    }
}

@Composable
private fun GeneralTab(s: GameSettings, onChange: (GameSettings) -> Unit) {
    SliderRow("Master Volume", "${(s.masterVolume * 100).toInt()}%", s.masterVolume, 0f..1f) {
        onChange(s.copy(masterVolume = it))
    }
    SliderRow("SFX Volume", "${(s.sfxVolume * 100).toInt()}%", s.sfxVolume, 0f..1f) {
        onChange(s.copy(sfxVolume = it))
    }
    ToggleRow("Voice Announcer Lines", "Play \"Aliens INVADED!\" and \"Humans Win!\" voice lines", s.voiceLinesEnabled) {
        onChange(s.copy(voiceLinesEnabled = it))
    }
    ToggleRow("Show Kill Feed", "Display elimination ticker during combat", s.killFeedEnabled) {
        onChange(s.copy(killFeedEnabled = it))
    }
    ToggleRow("Show FPS Counter", "Display real-time frame rate on the HUD", s.showFpsCounter) {
        onChange(s.copy(showFpsCounter = it))
    }
    SettingSection("Global Matchmaking Region") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Auto", "NA", "EU", "MENA", "ASIA").forEach { region ->
                FilterChip(
                    selected = s.region == region,
                    onClick = { onChange(s.copy(region = region)) },
                    label = { Text(region) }
                )
            }
        }
    }
}

@Composable
private fun SettingSection(title: String, content: @Composable () -> Unit) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = HumanBlue)
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = HumanBlue,
                    activeTrackColor = HumanBlue
                )
            )
        }
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrosshair(
    center: Offset,
    style: CrosshairStyle,
    color: Color,
    armLength: Float,
    thickness: Float,
    gap: Float
) {
    val g = gap
    val len = armLength
    when (style) {
        CrosshairStyle.CROSS -> {
            drawLine(color, Offset(center.x - g - len, center.y), Offset(center.x - g, center.y), strokeWidth = thickness)
            drawLine(color, Offset(center.x + g, center.y), Offset(center.x + g + len, center.y), strokeWidth = thickness)
            drawLine(color, Offset(center.x, center.y - g - len), Offset(center.x, center.y - g), strokeWidth = thickness)
            drawLine(color, Offset(center.x, center.y + g), Offset(center.x, center.y + g + len), strokeWidth = thickness)
        }
        CrosshairStyle.T_SHAPE -> {
            drawLine(color, Offset(center.x - g - len, center.y), Offset(center.x - g, center.y), strokeWidth = thickness)
            drawLine(color, Offset(center.x + g, center.y), Offset(center.x + g + len, center.y), strokeWidth = thickness)
            drawLine(color, Offset(center.x, center.y + g), Offset(center.x, center.y + g + len), strokeWidth = thickness)
        }
        CrosshairStyle.DOT -> {
            drawCircle(color, radius = (thickness * 1.4f).coerceAtLeast(3f), center = center)
        }
        CrosshairStyle.CIRCLE -> {
            drawCircle(color, radius = g + len * 0.6f, center = center, style = Stroke(width = thickness))
            drawCircle(color, radius = 2.5f, center = center)
        }
    }
}
