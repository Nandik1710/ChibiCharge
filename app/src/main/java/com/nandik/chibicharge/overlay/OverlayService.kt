package com.nandik.chibicharge.overlay

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.input.InputManager
import android.os.*
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.*
import androidx.core.content.ContextCompat
import com.nandik.chibicharge.MainActivity
import com.nandik.chibicharge.R
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.IOException
import kotlin.math.roundToInt

object Overlay {
    val running = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun remember(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        writes.launch {
            try { app.updateOptions { it.copy(enabled = enabled) } }
            catch (_: IOException) { error.value = "Could not save overlay preference." }
        }
    }

    fun start(context: Context) {
        error.value = null
        if (!Settings.canDrawOverlays(context)) {
            error.value = "Allow display over other apps first."
            return
        }
        try {
            context.startForegroundService(Intent(context, OverlayService::class.java))
        } catch (_: RuntimeException) {
            error.value = "Android prevented startup. Try enabling from Home."
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val o = context.options.first()
                if (o.boot && o.enabled && Settings.canDrawOverlays(context)) Overlay.start(context)
            } finally { pending.finish() }
        }
    }
}

class OverlayService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val lock by lazy { getSystemService(KeyguardManager::class.java) }
    private val ops by lazy { getSystemService(AppOpsManager::class.java) }
    private val sticker by lazy { BatteryOverlayView(this) }
    private var attached = false
    private var observing = false
    private var stopping = false
    private var current: Options? = null
    private var reading = Reading()
    private var screenOff = false
    private val watcher = AppOpsManager.OnOpChangedListener { _, pkg ->
        if (pkg == packageName) scope.launch { refresh() }
    }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenOff = intent.action == Intent.ACTION_SCREEN_OFF
            refresh()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop" || !Settings.canDrawOverlays(this)) {
            finishOverlay()
            return START_NOT_STICKY
        }
        if (observing || stopping) return START_NOT_STICKY
        try {
            startForeground(42, notification())
            ContextCompat.registerReceiver(this, screen, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            observing = true
            ops.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, watcher)
            Overlay.running.value = true
            Overlay.remember(this, true)
            scope.launch {
                combine(options, readings()) { o, r -> o to r }.collect { (o, r) ->
                    val layout = current != o
                    current = o
                    reading = r
                    refresh(layout)
                }
            }
        } catch (_: RuntimeException) {
            finishOverlay("Android could not start the overlay.")
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val channel = NotificationChannel("sticker", "Battery overlay", NotificationManager.IMPORTANCE_LOW)
        channel.setSound(null, null)
        channel.enableVibration(false)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, OverlayService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channel.id).setSmallIcon(R.drawable.bolt)
            .setContentTitle("ChibiCharge is running").setContentIntent(open)
            .setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false)
            .addAction(Notification.Action.Builder(null, "Open settings", open).build())
            .addAction(Notification.Action.Builder(null, "Stop overlay", stop).build()).build()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refresh()
    }

    private fun refresh(layout: Boolean = true) {
        if (stopping) return
        if (!Settings.canDrawOverlays(this)) {
            finishOverlay("Overlay access was removed.")
            return
        }
        val o = current ?: return
        if (screenOff || !power.isInteractive || lock.isKeyguardLocked ||
            (o.portraitOnly && resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)) {
            detach()
            return
        }
        try {
            sticker.render(o, reading)
            if (!attached) {
                wm.addView(sticker, placement(o))
                attached = true
            } else if (layout) wm.updateViewLayout(sticker, placement(o))
        } catch (_: RuntimeException) {
            finishOverlay("Could not display sticker. Check overlay access.")
        }
    }

    @Suppress("DEPRECATION", "RtlHardcoded")
    private fun placement(o: Options): WindowManager.LayoutParams {
        val dm = DisplayMetrics()
        wm.defaultDisplay.getMetrics(dm)
        var w = dm.widthPixels
        var h = dm.heightPixels
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.RIGHT
        // Position relative to the frame fitted by WindowManager, not the raw panel.
        if (Build.VERSION.SDK_INT >= 30) {
            val types = WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            p.setFitInsetsTypes(types)
            p.setFitInsetsIgnoringVisibility(true)
            val metrics = wm.currentWindowMetrics
            val safe = metrics.windowInsets.getInsetsIgnoringVisibility(types)
            w = metrics.bounds.width() - safe.left - safe.right
            h = metrics.bounds.height() - safe.top - safe.bottom
        } else {
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            h -= (32 * dm.density).roundToInt()
        }
        val ratio = if (o.character) 1.09f else 0.36f
        p.width = minOf((o.size * dm.density).roundToInt(), w, (h / ratio).toInt()).coerceAtLeast(1)
        p.height = (p.width * ratio).roundToInt()
        p.x = (w - p.width).coerceAtLeast(0) * o.x / 100
        p.y = (h - p.height).coerceAtLeast(0) * o.y / 100
        // Android 12+ blocks pass-through above the system obscuring opacity limit.
        val cap = if (Build.VERSION.SDK_INT >= 31)
            getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch else 1f
        p.alpha = minOf(cap, o.opacity / 100f)
        return p
    }

    private fun detach() {
        if (!attached) return
        sticker.stopMotion()
        runCatching { wm.removeViewImmediate(sticker) }
        attached = false
    }

    private fun finishOverlay(message: String? = null) {
        stopping = true
        detach()
        Overlay.error.value = message
        Overlay.remember(this, false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (observing) {
            unregisterReceiver(screen)
            ops.stopWatchingMode(watcher)
        }
        detach()
        Overlay.running.value = false
        super.onDestroy()
    }
}
