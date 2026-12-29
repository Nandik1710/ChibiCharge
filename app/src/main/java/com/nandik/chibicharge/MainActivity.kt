package com.nandik.chibicharge

import android.Manifest
import android.app.Application
import android.content.*
import androidx.core.net.toUri
import androidx.activity.SystemBarStyle
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.data.*
import com.nandik.chibicharge.overlay.*
import com.nandik.chibicharge.ui.ChibiApp
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException

class MainModel(app: Application) : AndroidViewModel(app) {
    val config = app.options.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val battery = app.readings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(), Reading())
    fun edit(change: (Options) -> Options) {
        viewModelScope.launch {
            try { getApplication<Application>().updateOptions(change) }
            catch (_: IOException) { Overlay.error.value = "Unable to save your changes." }
        }
    }
}

class MainActivity : ComponentActivity() {
    private var allowed by mutableStateOf(false)
    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onResume() {
        super.onResume()
        allowed = Settings.canDrawOverlays(this)
        if (allowed) Overlay.error.value = null
    }

    private fun permission() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()))
        } catch (_: ActivityNotFoundException) {
            Overlay.error.value = "Open Android Settings → Special app access → Display over other apps."
        }
    }

    private fun toggle(enable: Boolean) {
        if (!enable) {
            stopService(Intent(this, OverlayService::class.java))
            Overlay.remember(this, false)
        } else if (!Settings.canDrawOverlays(this)) permission()
        else {
            Overlay.start(this)
            if (Build.VERSION.SDK_INT >= 33 && !getSystemService(android.app.NotificationManager::class.java)
                    .areNotificationsEnabled()) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val model = ViewModelProvider(this)[MainModel::class.java]
        setContent {
            val options by model.config.collectAsStateWithLifecycle()
            val battery by model.battery.collectAsStateWithLifecycle()
            val running by Overlay.running.collectAsStateWithLifecycle()
            val error by Overlay.error.collectAsStateWithLifecycle()
            options?.let {
                ChibiApp(it, battery, running, allowed, error, model::edit, ::toggle, ::permission)
            }
        }
    }
}
