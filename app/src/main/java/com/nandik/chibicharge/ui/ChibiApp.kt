package com.nandik.chibicharge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import com.nandik.chibicharge.R
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.characters.Pack
import com.nandik.chibicharge.data.Options
import com.nandik.chibicharge.overlay.BatteryOverlayView
import com.nandik.chibicharge.ui.theme.*
import kotlin.math.roundToInt

typealias Edit = ((Options) -> Options) -> Unit
private val tabs = listOf("Home", "Heroes", "Style", "Preview", "Settings")
private val icons = listOf(R.drawable.home, R.drawable.packs, R.drawable.tune, R.drawable.preview, R.drawable.settings)
val corners = RoundedCornerShape(22.dp)

@Composable
fun ChibiApp(o: Options, r: Reading, running: Boolean, allowed: Boolean, error: String?,
             edit: Edit, toggle: (Boolean) -> Unit, permission: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(page != 0) { page = 0 }
    ChibiChargeTheme {
        Scaffold(bottomBar = {
            NavigationBar(containerColor = Color(0xFF0E1015)) {
                tabs.forEachIndexed { i, label ->
                    NavigationBarItem(page == i, { page = i },
                        icon = { Icon(painterResource(icons[i]), null) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue,
                            selectedTextColor = Blue, unselectedTextColor = Muted, unselectedIconColor = Muted))
                }
            }
        }) { padding ->
            key(page) {
                Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.bolt), null, Modifier.size(34.dp)
                            .background(Blue, RoundedCornerShape(12.dp)).padding(5.dp), tint = Color.Black)
                        Spacer(Modifier.width(10.dp))
                        Text(if (page == 0) "ChibiCharge" else tabs[page], fontSize = 26.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp)
                        Spacer(Modifier.width(12.dp))
                        if (page == 0) BadgeText(if (running) "ON" else "OFF", if (running) Mint else Muted)
                    }
                    if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                    when (page) {
                        0 -> {
                            Hero(o, r)
                            PanelBox {
                                Toggle("Floating overlay", running, if (allowed) "Show above other apps"
                                    else "Tap to grant access, then enable", toggle)
                                DividerLine()
                                Action("Character", o.pack.title) { page = 1 }
                                DividerLine()
                                Action("Overlay access", if (allowed) "Allowed" else "Grant access", permission)
                                DividerLine()
                                Action("Battery efficiency", if (o.saver || r.saving) "Saver" else "Adaptive") { page = 4 }
                            }
                            OutlinedButton({ page = 3 }, Modifier.fillMaxWidth().height(50.dp)) {
                                Icon(painterResource(R.drawable.preview), null)
                                Spacer(Modifier.width(9.dp))
                                Text("Try battery states")
                            }
                        }
                        1 -> Characters(o, edit)
                        2 -> Style(o, r, edit)
                        3 -> PreviewScreen(o, r.saving)
                        4 -> {
                            PanelBox {
                                Toggle("Enable overlay", running, "Visible while unlocked", toggle)
                                DividerLine()
                                Toggle("Battery saver", o.saver, "Keep reactions still") { edit { s -> s.copy(saver = it) } }
                                DividerLine()
                                Toggle("Start on boot", o.boot, "Resume only if active at shutdown") { edit { s -> s.copy(boot = it) } }
                                DividerLine()
                                Action("Overlay access", if (allowed) "Allowed" else "Manage", permission)
                                val context = LocalContext.current
                                Action("Notifications", "Manage") {
                                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName))
                                }
                            }
                            PanelBox {
                                Text("Privacy", fontWeight = FontWeight.Bold)
                                Hint("Offline only. Preferences stay on this device. The sticker never reads your screen, records taps or monitors other apps.")
                                Hint("Android may hide the sticker on protected screens. System battery saver always disables motion.")
                                val ctx = LocalContext.current
                                Hint("ChibiCharge  ·  v" + remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName })
                            }
                            OutlinedButton({ toggle(false) }, Modifier.fillMaxWidth(), enabled = running || o.enabled) {
                                Text("Stop service", color = Color(0xFFFF9090))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun Hint(text: String) = Text(text, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
@Composable fun DividerLine() = HorizontalDivider(color = Color(0xFF282D36))
@Composable fun BadgeText(text: String, color: Color) {
    Text(text, Modifier.background(color.copy(alpha = .13f), CircleShape).padding(12.dp, 5.dp),
        color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

@Composable fun PanelBox(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, corners).padding(17.dp, 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}

@Composable fun Action(label: String, value: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 46.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text("$value  ›", color = Blue, fontSize = 14.sp)
    }
}

@Composable fun Toggle(label: String, on: Boolean, detail: String = "", change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Medium)
            if (detail.isNotEmpty()) Hint(detail)
        }
        Switch(on, change, Modifier.semantics { contentDescription = label })
    }
}

@Composable fun Sticker(o: Options, r: Reading, width: Int) {
    AndroidView(::BatteryOverlayView, Modifier.width(width.dp)
        .aspectRatio(if (o.character) 100f / 109 else 100f / 36)
        .semantics { contentDescription = o.pack.title + " " + r.text + " " + r.status },
        update = { it.render(o, r) })
}

@Composable fun Hero(o: Options, r: Reading, live: Boolean = true) {
    Column(Modifier.fillMaxWidth().clip(corners).background(Color(0xFF0C1627))
        .border(1.dp, Color(0xFF20395C), corners).padding(17.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            BadgeText(if (live) "LIVE" else "SIMULATED", if (live) Mint else Blue)
            Text(o.pack.title, color = Color(0xFFBCD7FF), fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(157.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(Brush.radialGradient(listOf(Color(0xFF224A86), Color.Transparent),
                    center, size.height * .78f), size.height * .78f)
                for (i in 1..18) {
                    val c = Offset(size.width * (i * 37 % 101) / 101, size.height * (i * 51 % 97) / 97)
                    val d = if (i % 3 == 0) 3.dp.toPx() else 1.dp.toPx()
                    drawLine(Blue, c - Offset(d, 0f), c + Offset(d, 0f), 1.dp.toPx())
                    drawLine(Blue, c - Offset(0f, d), c + Offset(0f, d), 1.dp.toPx())
                }
            }
            Sticker(o, r, 134)
        }
        Text(r.text + "  ·  " + r.status, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable fun Range(label: String, value: Int, range: IntRange, unit: String = "%",
                      live: (Int) -> Unit = {}, done: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Int?>(null) }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(label)
        Text((drag ?: value).toString() + unit, color = Blue)
    }
    Slider((drag ?: value).toFloat(), { drag = it.roundToInt(); live(it.roundToInt()) },
        Modifier.semantics { contentDescription = label },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        onValueChangeFinished = { drag?.let(done); drag = null })
}
