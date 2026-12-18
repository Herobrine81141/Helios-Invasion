package com.example.game.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.game.model.Team
import com.example.game.model.WeaponCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural Web-free Android FPS Audio Engine:
 * - Synthesizes gunfire, alien plasma bursts, alien reloads, explosions, alien laughter, alarms, abilities.
 * - Uses Android TextToSpeech for crisp voice lines: "Aliens INVADED!" and "Humans Win!"
 */
class FpsAudioEngine(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    @Volatile var masterVolume: Float = 0.9f
    @Volatile var sfxVolume: Float = 0.9f
    @Volatile var voiceLinesEnabled: Boolean = true

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.US)
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
        }
    }

    private fun playSamples(samples: ShortArray) {
        val vol = (masterVolume * sfxVolume).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        scope.launch {
            try {
                val scaled = if (vol < 0.99f) {
                    ShortArray(samples.size) { (samples[it] * vol).toInt().coerceIn(-32767, 32767).toShort() }
                } else samples
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, scaled.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(scaled, 0, scaled.size)
                track.play()
                val durationMs = (scaled.size * 1000L) / sampleRate + 60L
                delay(durationMs)
                track.release()
            } catch (e: Exception) {
                Log.w("FpsAudio", "AudioTrack error: ${e.message}")
            }
        }
    }

    fun playWeaponFire(team: Team, category: WeaponCategory) {
        val len = when (category) {
            WeaponCategory.SNIPER -> (sampleRate * 0.28f).toInt()
            WeaponCategory.SHOTGUN -> (sampleRate * 0.22f).toInt()
            WeaponCategory.MELEE -> (sampleRate * 0.14f).toInt()
            WeaponCategory.SPECIAL -> (sampleRate * 0.24f).toInt()
            else -> (sampleRate * 0.10f).toInt()
        }
        val buf = ShortArray(len)
        val isAlien = team == Team.ALIENS
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * when (category) {
                WeaponCategory.SNIPER -> 12f
                WeaponCategory.SHOTGUN -> 16f
                else -> 28f
            })
            val noise = Random.nextFloat() * 2f - 1f
            val wave = if (isAlien) {
                // Futuristic alien plasma sweep
                val baseFreq = when (category) {
                    WeaponCategory.SNIPER -> 880f
                    WeaponCategory.SHOTGUN -> 420f
                    WeaponCategory.MELEE -> 620f
                    WeaponCategory.SPECIAL -> 1250f
                    else -> 720f
                }
                val freq = baseFreq * exp(-t * 14f) + 90f
                sin(2.0 * PI * freq * t).toFloat() * 0.7f + noise * 0.3f
            } else {
                // Crisp kinetic human gunfire crack
                val lowFreq = when (category) {
                    WeaponCategory.SNIPER -> 110f
                    WeaponCategory.SHOTGUN -> 140f
                    WeaponCategory.MELEE -> 320f
                    else -> 190f
                }
                sin(2.0 * PI * lowFreq * t).toFloat() * 0.45f + noise * 0.55f
            }
            buf[i] = (wave * env * 18000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)
    }

    fun playReload(team: Team) {
        val len = (sampleRate * 0.35f).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val sample = if (team == Team.ALIENS) {
                // Hovering bio-core magnetic lock chime
                val freq = 260f + 560f * (t / 0.35f)
                sin(2.0 * PI * freq * t).toFloat() * sin(PI * t / 0.35f).toFloat() * 0.45f
            } else {
                // Mechanical click-clack magazine snap
                val click1 = exp(-((t - 0.08f) * 80f) * ((t - 0.08f) * 80f))
                val click2 = exp(-((t - 0.25f) * 90f) * ((t - 0.25f) * 90f))
                (Random.nextFloat() * 2f - 1f) * (click1 + click2) * 0.6f
            }
            buf[i] = (sample * 14000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)
    }

    fun playAbilityActivate(highTech: Boolean) {
        val len = (sampleRate * 0.32f).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val f1 = if (highTech) 320f + 680f * t else 180f + 420f * t
            val wave = sin(2.0 * PI * f1 * t).toFloat() + 0.4f * sin(2.0 * PI * f1 * 1.5f * t).toFloat()
            val env = sin(PI * (t / 0.32f)).toFloat()
            buf[i] = (wave * env * 12000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)
    }

    fun playSatelliteBeep(urgent: Boolean) {
        val len = (sampleRate * 0.09f).toInt()
        val buf = ShortArray(len)
        val freq = if (urgent) 1320f else 880f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 18f)
            buf[i] = (sin(2.0 * PI * freq * t) * env * 15000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)
    }

    /** Synthesized deep bass explosion followed strictly by "Humans Win!" voice line. */
    fun playSatelliteExplosionThenHumansWin() {
        val durationSec = 1.4f
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        var lastNoise = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 2.8f)
            val raw = Random.nextFloat() * 2f - 1f
            lastNoise = lastNoise * 0.85f + raw * 0.15f
            val sub = sin(2.0 * PI * (72f * exp(-t * 2.2f) + 28f) * t).toFloat()
            buf[i] = ((lastNoise * 0.65f + sub * 0.55f) * env * 28000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)

        // Play "Humans Win!" strictly after the explosion SFX finishes
        scope.launch {
            delay(1500L)
            speakVictoryLine("Humans Win!", pitch = 1.0f, rate = 0.95f)
        }
    }

    /** Synthesized alien laughter followed clearly by "Aliens INVADED!" voice line. */
    fun playAlienLaughterThenInvaded() {
        val durationSec = 1.55f
        val len = (sampleRate * durationSec).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            // 5 menacing alien "ha-ha-ha-ha-ha" descending bursts
            val syllable = (t * 4.5f)
            val pulse = ((syllable % 1f) < 0.72f)
            val syllEnv = if (pulse) sin(PI * ((syllable % 1f) / 0.72f)).toFloat() else 0f
            val carrierFreq = 460f - t * 145f + sin(2.0 * PI * 14f * t).toFloat() * 65f
            val mod = sin(2.0 * PI * 6.5f * t).toFloat() * 40f
            val wave = sin(2.0 * PI * (carrierFreq + mod) * t).toFloat() * 0.65f +
                sin(2.0 * PI * (carrierFreq * 0.5f) * t).toFloat() * 0.35f
            buf[i] = (wave * syllEnv * exp(-t * 0.5f) * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playSamples(buf)

        scope.launch {
            delay(1300L)
            speakVictoryLine("Aliens INVADED!", pitch = 0.68f, rate = 0.88f)
        }
    }

    private fun speakVictoryLine(text: String, pitch: Float, rate: Float) {
        if (!voiceLinesEnabled || !ttsReady || masterVolume <= 0.01f) return
        try {
            tts?.setPitch(pitch)
            tts?.setSpeechRate(rate)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
            })
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "victory_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w("FpsAudio", "TTS speak failed: ${e.message}")
        }
    }

    fun release() {
        scope.cancel()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
    }
}
