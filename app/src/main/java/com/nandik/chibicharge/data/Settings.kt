package com.nandik.chibicharge.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.nandik.chibicharge.characters.Pack
import kotlinx.coroutines.flow.*
import java.io.IOException

data class Options(
    val pack: Pack = Pack.GOKU,
    val size: Int = 62,
    val x: Int = 3,
    val y: Int = 1,
    val opacity: Int = 80,
    val tint: Int = 0,
    val numbers: Boolean = true,
    val character: Boolean = true,
    val motion: Boolean = true,
    val portraitOnly: Boolean = false,
    val saver: Boolean = false,
    val boot: Boolean = false,
    val enabled: Boolean = false
)

private val Context.store by preferencesDataStore("chibi")

private fun Preferences.options(): Options {
    val d = Options()
    fun number(key: String, default: Int) = this[intPreferencesKey(key)] ?: default
    fun flag(key: String, default: Boolean = false) = this[booleanPreferencesKey(key)] ?: default
    return Options(
        Pack.entries.getOrNull(number("pack", 0)) ?: d.pack,
        number("size", d.size).coerceIn(40, 112),
        number("x", d.x).coerceIn(0, 100), number("y", d.y).coerceIn(0, 100),
        number("opacity", d.opacity).coerceIn(20, 80), number("tint", 0),
        flag("numbers", true), flag("character", true), flag("motion", true),
        flag("portrait"), flag("saver"), flag("boot"), flag("enabled")
    )
}

val Context.options get() = store.data.catch {
    if (it is IOException) emit(emptyPreferences()) else throw it
}.map { it.options() }.distinctUntilChanged()

suspend fun Context.updateOptions(change: (Options) -> Options) {
    store.edit { p ->
        with(change(p.options())) {
            p[intPreferencesKey("pack")] = pack.ordinal
            p[intPreferencesKey("size")] = size
            p[intPreferencesKey("x")] = x
            p[intPreferencesKey("y")] = y
            p[intPreferencesKey("opacity")] = opacity
            p[intPreferencesKey("tint")] = tint
            p[booleanPreferencesKey("numbers")] = numbers
            p[booleanPreferencesKey("character")] = character
            p[booleanPreferencesKey("motion")] = motion
            p[booleanPreferencesKey("portrait")] = portraitOnly
            p[booleanPreferencesKey("saver")] = saver
            p[booleanPreferencesKey("boot")] = boot
            p[booleanPreferencesKey("enabled")] = enabled
        }
    }
}
