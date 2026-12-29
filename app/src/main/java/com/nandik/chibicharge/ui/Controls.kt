package com.nandik.chibicharge.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.characters.Pack
import com.nandik.chibicharge.data.Options
import com.nandik.chibicharge.ui.theme.*
import kotlinx.coroutines.delay

@Composable fun Characters(o: Options, edit: Edit) {
    var choice by rememberSaveable { mutableStateOf(o.pack) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Pack.entries.forEach { pack ->
            val selected = pack == choice
            Column(Modifier.weight(1f).clip(corners).background(if (selected) Color(0xFF102440) else Panel)
                .border(1.dp, if (selected) Blue else Panel, corners).clickable { choice = pack }.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Sticker(Options(pack = pack), Mood.HIGH.example(), 104)
                Spacer(Modifier.height(8.dp))
                Text(pack.title, color = if (selected) Blue else Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
    Button({ edit { it.copy(pack = choice) } }, Modifier.fillMaxWidth().height(48.dp), enabled = choice != o.pack) {
        Text(if (choice == o.pack) choice.title + " applied" else "Apply " + choice.title)
    }
    Text("Battery states", fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Mood.entries.chunked(3).forEach { group ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.forEach { mood ->
                Column(Modifier.weight(1f).background(Panel, corners).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Sticker(Options(pack = choice), mood.example(), 76)
                    Hint(mood.label)
                }
            }
            repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable fun Style(o: Options, r: Reading, edit: Edit) {
    PanelBox {
        Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(o.opacity / 100f)) { Sticker(o, r, o.size) }
        }
        Range("Size", o.size, 40..112, " dp") { v -> edit { it.copy(size = v) } }
        Range("From right", o.x, 0..100) { v -> edit { it.copy(x = v) } }
        Range("From top", o.y, 0..100) { v -> edit { it.copy(y = v) } }
        Range("Opacity", o.opacity, 20..80) { v -> edit { it.copy(opacity = v) } }
        Hint("Release to apply. Opacity is limited for touch-through.")
    }
    PanelBox {
        Text("Battery colour", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            FilterChip(o.tint == 0, { edit { it.copy(tint = 0) } }, { Text("Auto") })
            listOf("Blue" to 0xFF72BCFF, "Mint" to 0xFF63E9BE, "Gold" to 0xFFFFCD69, "Pink" to 0xFFFF91CB)
                .forEach { (name, color) ->
                    Box(Modifier.size(44.dp).semantics { contentDescription = name; selected = o.tint == color.toInt() }
                        .clickable { edit { it.copy(tint = color.toInt()) } }.padding(5.dp)
                        .border(2.dp, if (o.tint == color.toInt()) Color.White else Color.Transparent, CircleShape)
                        .padding(5.dp).background(Color(color), CircleShape))
                }
        }
        Toggle("Show percentage", o.numbers) { v -> edit { it.copy(numbers = v) } }
        Toggle("Show character", o.character) { v -> edit { it.copy(character = v) } }
        Toggle("State animations", o.motion, "Brief reactions only") { v -> edit { it.copy(motion = v) } }
        Toggle("Hide in landscape", o.portraitOnly) { v -> edit { it.copy(portraitOnly = v) } }
    }
    OutlinedButton({ edit { Options(pack = it.pack, enabled = it.enabled, boot = it.boot, saver = it.saver) } },
        Modifier.fillMaxWidth()) { Text("Reset style to defaults") }
}

@Composable fun PreviewScreen(o: Options, saving: Boolean) {
    var pack by rememberSaveable { mutableStateOf(o.pack) }
    var level by rememberSaveable { mutableIntStateOf(65) }
    var charge by rememberSaveable { mutableStateOf(false) }
    var demo by remember { mutableStateOf(false) }
    var sample by remember { mutableStateOf<Mood?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) demo = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(demo) {
        sample = null
        if (demo) {
            Mood.entries.forEachIndexed { index, mood ->
                sample = mood
                delay(if (index == 6) 1426L else 1429L)
            }
            demo = false
        }
    }
    val simulated = (sample?.example() ?: Reading(level, charge)).copy(saving = saving)
    Hero(o.copy(pack = pack, character = true, numbers = true), simulated, false)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pack.entries.forEach { p ->
            FilterChip(pack == p, { pack = p }, { Text(p.title) })
        }
    }
    Button({ demo = !demo }, Modifier.fillMaxWidth().height(48.dp)) {
        Text(if (demo) "Stop demo" else "Play 10-second demo")
    }
    Hint("Only this preview changes. Your floating sticker stays live.")
    if (!demo) {
        PanelBox {
            Range("Simulated battery", level, 0..100, live = { level = it }) { level = it }
            Toggle("Charging", charge) { charge = it }
            Mood.entries.chunked(3).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    group.forEach { mood ->
                        FilterChip(simulated.mood == mood, {
                            level = mood.sample
                            charge = mood == Mood.CHARGING
                        }, { Text(mood.label, fontSize = 12.sp) })
                    }
                }
            }
        }
    }
}
