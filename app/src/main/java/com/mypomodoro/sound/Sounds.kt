package com.mypomodoro.sound

import android.content.Context
import com.mypomodoro.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

enum class Sound(val icon: String, val title: String, val file: Int) {
    RAIN("🌧️", "Mưa nhẹ", R.raw.rain),
    WAVES("🌊", "Sóng vỗ", R.raw.waves),
    FOREST("🌲", "Rừng xanh", R.raw.forest),
    FIRE("🔥", "Lửa trại", R.raw.fire),
    STREAM("💧", "Suối chảy", R.raw.stream),
    PIANO("🎹", "Piano", R.raw.piano),
    BAMBOO("🎋", "Sáo trúc", R.raw.bamboo),
    TEMPLE("🔔", "Chuông chùa", R.raw.temple),
    COSMOS("🌌", "Vũ trụ", R.raw.cosmos),
    ZEN("🪷", "Zen", R.raw.lotus);

    companion object {
        fun named(key: String?) = entries.find { it.name == key }
        fun pick(previous: Sound?) = entries.filterNot { it == previous }.random()
    }
}

enum class Mode { SINGLE, RANDOM, SILENT, MIX }

data class SoundPlan(
    val mode: Mode = Mode.SINGLE,
    val single: Sound = Sound.ZEN,
    val volume: Float = .65f,
    val bell: Boolean = true,
    val favorites: Set<Sound> = emptySet(),
    val mix: Map<Sound, Float> = mapOf(Sound.RAIN to .8f, Sound.PIANO to .4f),
) {
    val label get() = when (mode) {
        Mode.SINGLE -> "${single.icon}  ${single.title}"
        Mode.RANDOM -> "🎲  Ngẫu nhiên"
        Mode.SILENT -> "🔇  Im lặng"
        Mode.MIX -> "🎚️  Bản phối"
    }

    fun levels(): Map<Sound, Float> {
        val weights = when (mode) {
            Mode.SILENT -> emptyMap()
            Mode.MIX -> mix.filterValues { it > 0f }
            else -> mapOf(single to 1f)
        }
        val scale = volume / sqrt(weights.values.sumOf { (it * it).toDouble() }.coerceAtLeast(1.0)).toFloat()
        return weights.mapValues { it.value * scale }
    }
}

class SoundSettings(context: Context) {
    private val prefs = context.getSharedPreferences("sounds", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(SoundPlan(
        mode = Mode.entries.find { it.name == prefs.getString("mode", null) } ?: Mode.SINGLE,
        single = Sound.named(prefs.getString("track", null)) ?: Sound.ZEN,
        volume = prefs.getFloat("volume", .65f),
        bell = prefs.getBoolean("bell", true),
        favorites = prefs.getStringSet("favorites", null).orEmpty().mapNotNull(Sound::named).toSet(),
        mix = Sound.entries.associateWith {
            prefs.getFloat(it.name, SoundPlan().mix[it] ?: 0f)
        }.filterValues { it > 0f },
    ))
    val plan = state.asStateFlow()

    fun save(value: SoundPlan) {
        prefs.edit().apply {
            putString("mode", value.mode.name)
            putString("track", value.single.name)
            putFloat("volume", value.volume)
            putBoolean("bell", value.bell)
            putStringSet("favorites", value.favorites.map { it.name }.toSet())
            Sound.entries.forEach { putFloat(it.name, value.mix[it] ?: 0f) }
        }.apply()
        state.value = value
    }

    fun prepareSession() {
        val value = state.value
        val previous = Sound.named(prefs.getString("last", null))
        val next = if (value.mode == Mode.RANDOM) Sound.pick(previous) else value.single
        if (value.mode == Mode.RANDOM || value.mode == Mode.SINGLE) {
            prefs.edit().putString("last", next.name).apply()
        }
    }

    fun sessionPlan(): SoundPlan {
        val value = state.value
        if (value.mode != Mode.RANDOM) return value
        return value.copy(mode = Mode.SINGLE, single = Sound.named(prefs.getString("last", null)) ?: value.single)
    }
}
