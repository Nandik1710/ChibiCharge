package com.nandik.chibicharge.battery

import android.content.*
import android.os.BatteryManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

enum class Mood(val label: String, val color: Int, val sample: Int) {
    HIGH("Energetic", 0xFF73EE31.toInt(), 90),
    NORMAL("Relaxed", 0xFF36EDBF.toInt(), 65),
    MEDIUM("Tired", 0xFFFFD52A.toInt(), 35),
    LOW("Sleepy", 0xFFFF9238.toInt(), 15),
    CRITICAL("Sleeping", 0xFFFF5159.toInt(), 5),
    CHARGING("Charging", 0xFF2CE6FF.toInt(), 74),
    FULL("Full", 0xFF58FA26.toInt(), 100);

    fun example() = Reading(sample, this == CHARGING, this == FULL)
}

data class Reading(
    val level: Int = -1,
    val charging: Boolean = false,
    val full: Boolean = false,
    val plugged: Boolean = false,
    val saving: Boolean = false
) {
    val mood get() = when {
        full || level == 100 -> Mood.FULL
        charging -> Mood.CHARGING
        level !in 0..100 -> null
        level >= 80 -> Mood.HIGH
        level >= 50 -> Mood.NORMAL
        level >= 20 -> Mood.MEDIUM
        level >= 10 -> Mood.LOW
        else -> Mood.CRITICAL
    }
    val status get() = when {
        mood == Mood.FULL -> "Fully charged"
        charging -> "Charging"
        level !in 0..100 -> "Battery unavailable"
        plugged -> "Plugged in · idle"
        else -> "On battery"
    }
    val text = if (level in 0..100) "$level%" else "—"
}

fun percent(level: Int, scale: Int): Int =
    if (scale > 0 && level in 0..scale) (level * 100L / scale).toInt() else -1

fun Context.readings() = callbackFlow {
    val power = getSystemService(PowerManager::class.java)
    var last = Reading()
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                last = Reading(
                    percent(intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                        intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)),
                    status == BatteryManager.BATTERY_STATUS_CHARGING,
                    status == BatteryManager.BATTERY_STATUS_FULL,
                    intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                )
            }
            trySend(last.copy(saving = power.isPowerSaveMode))
        }
    }
    ContextCompat.registerReceiver(this@readings, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
        addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
    }, ContextCompat.RECEIVER_NOT_EXPORTED)
    awaitClose { unregisterReceiver(receiver) }
}.distinctUntilChanged()
