package com.nandik.chibicharge

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.characters.*
import com.nandik.chibicharge.data.Options
import com.nandik.chibicharge.overlay.BatteryOverlayView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceChecks {
    private val device = InstrumentationRegistry.getInstrumentation()
    private val app = device.targetContext

    @Test fun privateByDefault() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions.orEmpty().toSet()
        assertFalse(permissions.contains("android.permission.INTERNET"))
        assertFalse(permissions.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertEquals(0, app.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test fun renderAndSwitch() {
        device.runOnMainSync {
            val view = BatteryOverlayView(app)
            val target = Bitmap.createBitmap(500, 545, Bitmap.Config.ARGB_8888)
            view.layout(0, 0, 500, 545)
            val canvas = Canvas(target)
            repeat(70) { i ->
                val pack = Pack.entries[i % 2]
                val mood = Mood.entries[i % 7]
                val id = pack.resource(mood)
                val bitmap = Sprites.get(app.resources, id)
                assertSame(bitmap, Sprites.get(app.resources, id))
                assertTrue(bitmap.hasAlpha())
                target.eraseColor(0)
                view.render(Options(pack = pack, numbers = false, motion = false), mood.example())
                view.draw(canvas)
                assertEquals(0, Color.alpha(target.getPixel(0, 0)))
                assertTrue(Color.alpha(target.getPixel(250, 230)) > 0)
            }
            for (n in listOf(0, 25, 50, 75, 100)) {
                view.render(Options(numbers = false), Reading(n))
                view.draw(canvas)
                val pixels = (40 until 440).count { target.getPixel(it, 455) != Color.WHITE }
                assertEquals(n * 4, pixels)
            }
        }
    }
}
