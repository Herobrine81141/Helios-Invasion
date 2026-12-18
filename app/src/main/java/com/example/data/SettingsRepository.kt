package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.CrosshairStyle
import com.example.game.model.FireMode
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.heliosSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "helios_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val FPS_LIMIT = intPreferencesKey("fps_limit")
        val DYNAMIC_SHADOWS = booleanPreferencesKey("dynamic_shadows")
        val DESERT_HAZE = booleanPreferencesKey("desert_haze")
        val PARTICLE_DENSITY = floatPreferencesKey("particle_density")

        val CROSSHAIR_STYLE = stringPreferencesKey("crosshair_style")
        val CROSSHAIR_COLOR = longPreferencesKey("crosshair_color")
        val CROSSHAIR_SIZE = floatPreferencesKey("crosshair_size")
        val CROSSHAIR_THICKNESS = floatPreferencesKey("crosshair_thickness")
        val CROSSHAIR_GAP = floatPreferencesKey("crosshair_gap")

        val FIRE_MODE = stringPreferencesKey("fire_mode")
        val LEFT_HANDED = booleanPreferencesKey("left_handed")
        val BUTTON_SCALE = floatPreferencesKey("button_scale")
        val GYRO_AIM = booleanPreferencesKey("gyro_aim")
        val TOGGLE_ADS = booleanPreferencesKey("toggle_ads")

        val LOOK_SENS = floatPreferencesKey("look_sens")
        val ADS_SENS = floatPreferencesKey("ads_sens")
        val VERT_MULT = floatPreferencesKey("vert_mult")
        val INVERT_Y = booleanPreferencesKey("invert_y")

        val MASTER_VOL = floatPreferencesKey("master_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val VOICE_LINES = booleanPreferencesKey("voice_lines")
        val KILL_FEED = booleanPreferencesKey("kill_feed")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val REGION = stringPreferencesKey("region")
    }

    val settingsFlow: Flow<GameSettings> = context.heliosSettingsStore.data.map { p ->
        GameSettings(
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == p[Keys.GRAPHICS_QUALITY] } ?: GraphicsQuality.HIGH,
            fpsLimit = p[Keys.FPS_LIMIT] ?: 60,
            dynamicShadows = p[Keys.DYNAMIC_SHADOWS] ?: true,
            desertHaze = p[Keys.DESERT_HAZE] ?: true,
            particleDensity = p[Keys.PARTICLE_DENSITY] ?: 0.85f,
            crosshairStyle = CrosshairStyle.entries.firstOrNull { it.name == p[Keys.CROSSHAIR_STYLE] } ?: CrosshairStyle.CROSS,
            crosshairColorHex = p[Keys.CROSSHAIR_COLOR] ?: 0xFF22C55E,
            crosshairSize = p[Keys.CROSSHAIR_SIZE] ?: 18f,
            crosshairThickness = p[Keys.CROSSHAIR_THICKNESS] ?: 2.5f,
            crosshairGap = p[Keys.CROSSHAIR_GAP] ?: 5f,
            fireMode = FireMode.entries.firstOrNull { it.name == p[Keys.FIRE_MODE] } ?: FireMode.MANUAL,
            leftHandedHud = p[Keys.LEFT_HANDED] ?: false,
            buttonScale = p[Keys.BUTTON_SCALE] ?: 1.0f,
            gyroscopeAim = p[Keys.GYRO_AIM] ?: false,
            toggleAds = p[Keys.TOGGLE_ADS] ?: true,
            lookSensitivity = p[Keys.LOOK_SENS] ?: 1.0f,
            adsSensitivity = p[Keys.ADS_SENS] ?: 0.6f,
            verticalAxisMultiplier = p[Keys.VERT_MULT] ?: 0.85f,
            invertYAxis = p[Keys.INVERT_Y] ?: false,
            masterVolume = p[Keys.MASTER_VOL] ?: 0.9f,
            sfxVolume = p[Keys.SFX_VOL] ?: 0.9f,
            voiceLinesEnabled = p[Keys.VOICE_LINES] ?: true,
            killFeedEnabled = p[Keys.KILL_FEED] ?: true,
            showFpsCounter = p[Keys.SHOW_FPS] ?: true,
            region = p[Keys.REGION] ?: "Auto"
        )
    }

    suspend fun save(settings: GameSettings) {
        context.heliosSettingsStore.edit { p ->
            p[Keys.GRAPHICS_QUALITY] = settings.graphicsQuality.name
            p[Keys.FPS_LIMIT] = settings.fpsLimit
            p[Keys.DYNAMIC_SHADOWS] = settings.dynamicShadows
            p[Keys.DESERT_HAZE] = settings.desertHaze
            p[Keys.PARTICLE_DENSITY] = settings.particleDensity

            p[Keys.CROSSHAIR_STYLE] = settings.crosshairStyle.name
            p[Keys.CROSSHAIR_COLOR] = settings.crosshairColorHex
            p[Keys.CROSSHAIR_SIZE] = settings.crosshairSize
            p[Keys.CROSSHAIR_THICKNESS] = settings.crosshairThickness
            p[Keys.CROSSHAIR_GAP] = settings.crosshairGap

            p[Keys.FIRE_MODE] = settings.fireMode.name
            p[Keys.LEFT_HANDED] = settings.leftHandedHud
            p[Keys.BUTTON_SCALE] = settings.buttonScale
            p[Keys.GYRO_AIM] = settings.gyroscopeAim
            p[Keys.TOGGLE_ADS] = settings.toggleAds

            p[Keys.LOOK_SENS] = settings.lookSensitivity
            p[Keys.ADS_SENS] = settings.adsSensitivity
            p[Keys.VERT_MULT] = settings.verticalAxisMultiplier
            p[Keys.INVERT_Y] = settings.invertYAxis

            p[Keys.MASTER_VOL] = settings.masterVolume
            p[Keys.SFX_VOL] = settings.sfxVolume
            p[Keys.VOICE_LINES] = settings.voiceLinesEnabled
            p[Keys.KILL_FEED] = settings.killFeedEnabled
            p[Keys.SHOW_FPS] = settings.showFpsCounter
            p[Keys.REGION] = settings.region
        }
    }
}
