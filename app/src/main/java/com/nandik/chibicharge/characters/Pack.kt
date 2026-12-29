package com.nandik.chibicharge.characters

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.nandik.chibicharge.R
import com.nandik.chibicharge.battery.Mood

enum class Pack(val title: String, private vararg val sprites: Int) {
    GOKU("Kid Goku", R.drawable.goku_high, R.drawable.goku_normal, R.drawable.goku_medium,
        R.drawable.goku_low, R.drawable.goku_critical, R.drawable.goku_charging, R.drawable.goku_full),
    NARUTO("Kid Naruto", R.drawable.naruto_high, R.drawable.naruto_normal, R.drawable.naruto_medium,
        R.drawable.naruto_low, R.drawable.naruto_critical, R.drawable.naruto_charging, R.drawable.naruto_full);

    fun resource(mood: Mood) = sprites[mood.ordinal]
}

object Sprites {
    private val cache = LruCache<Int, Bitmap>(14)
    fun get(res: Resources, id: Int): Bitmap =
        cache[id] ?: BitmapFactory.decodeResource(res, id).also { cache.put(id, it) }
}
