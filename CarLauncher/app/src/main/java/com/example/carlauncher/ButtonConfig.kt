package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap

/** Callbacks into the launcher UI for actions that are not plain intents. */
class Cb(val apps: () -> Unit, val themes: () -> Unit, val nav: () -> Unit)

class ActionDef(val id: String, val label: String, val icon: ImageVector)

val ACTIONS = listOf(
    ActionDef("nav", "Navigation", Icons.Outlined.Navigation),
    ActionDef("music", "Music player", Icons.Outlined.MusicNote),
    ActionDef("playpause", "Play / pause", Icons.Outlined.PlayArrow),
    ActionDef("next", "Next track", Icons.Outlined.SkipNext),
    ActionDef("prev", "Previous track", Icons.Outlined.SkipPrevious),
    ActionDef("vol_up", "Volume up", Icons.Outlined.VolumeUp),
    ActionDef("vol_down", "Volume down", Icons.Outlined.VolumeDown),
    ActionDef("volume", "Volume panel", Icons.Outlined.VolumeUp),
    ActionDef("phone", "Phone dialer", Icons.Outlined.Phone),
    ActionDef("files", "Files", Icons.Outlined.Folder),
    ActionDef("video", "Video recorder", Icons.Outlined.Videocam),
    ActionDef("torch", "Flashlight", Icons.Outlined.FlashlightOn),
    ActionDef("androidauto", "Android Auto", Icons.Outlined.PhoneAndroid),
    ActionDef("wifi", "Wi-Fi settings", Icons.Outlined.Wifi),
    ActionDef("bt", "Bluetooth settings", Icons.Outlined.Bluetooth),
    ActionDef("hotspot", "Hotspot / wireless settings", Icons.Outlined.WifiTethering),
    ActionDef("network", "Network settings", Icons.Outlined.Language),
    ActionDef("location", "Location settings", Icons.Outlined.LocationOn),
    ActionDef("sound", "Sound settings", Icons.Outlined.Tune),
    ActionDef("dnd", "Do Not Disturb settings", Icons.Outlined.DoNotDisturbOn),
    ActionDef("settings", "Android settings", Icons.Outlined.Settings),
    ActionDef("voice", "Voice assistant", Icons.Outlined.Mic),
    ActionDef("radio", "FM radio", Icons.Outlined.Radio),
    ActionDef("maps", "Google Maps", Icons.Outlined.Map),
    ActionDef("youtube", "YouTube", Icons.Outlined.SmartDisplay),
    ActionDef("bright_up", "Brightness up", Icons.Outlined.BrightnessHigh),
    ActionDef("bright_down", "Brightness down", Icons.Outlined.BrightnessLow),
    ActionDef("apps", "All apps", Icons.Outlined.Apps),
    ActionDef("themes", "Theme picker", Icons.Outlined.Palette),
)

class SlotDef(val key: String, val title: String, val def: String)

private fun d(key: String, title: String, def: String) = SlotDef(key, title, def)

fun slotDefs(l: Layout): List<SlotDef> = when (l) {
    Layout.TESLA -> listOf(d("tesla.top", "Top-left icon", "dnd"), d("tesla.1", "Dock button 1", "nav"), d("tesla.2", "Dock button 2", "music"),
        d("tesla.3", "Dock button 3", "phone"), d("tesla.4", "Dock button 4", "files"), d("tesla.5", "Centre dock button", "torch"))
    Layout.BYD -> listOf(d("byd.dnd", "Status bar icon", "dnd"), d("byd.hot", "Card icon (right)", "hotspot"), d("byd.torch", "Card icon (centre)", "torch"),
        d("byd.1", "Dock 1", "nav"), d("byd.2", "Dock 2", "music"), d("byd.3", "Dock 3", "phone"), d("byd.4", "Dock 4", "files"),
        d("byd.5", "Dock 5", "androidauto"), d("byd.6", "Dock 6", "bt"), d("byd.7", "Dock 7", "settings"))
    Layout.BYD2 -> listOf(d("byd2.1", "App icon 1", "nav"), d("byd2.2", "App icon 2", "phone"), d("byd2.3", "App icon 3", "androidauto"),
        d("byd2.4", "App icon 4", "files"), d("byd2.5", "App icon 5", "settings"), d("byd2.6", "App icon 6", "apps"),
        d("byd2.b1", "Bar button 1", "dnd"), d("byd2.b2", "Bar button 2", "hotspot"), d("byd2.b3", "Bar button 3", "sound"),
        d("byd2.b4", "Bar button (centre)", "torch"), d("byd2.b5", "Bar button 5", "wifi"), d("byd2.b6", "Bar button 6", "location"), d("byd2.b7", "Bar button 7", "settings"))
    Layout.ATTO -> listOf(d("atto.t1", "Top-right 1", "torch"), d("atto.t2", "Top-right 2", "video"), d("atto.t3", "Top-right 3", "network"),
        d("atto.1", "Bottom 1", "files"), d("atto.2", "Bottom 2", "hotspot"), d("atto.3", "Bottom (centre)", "wifi"), d("atto.4", "Bottom 4", "location"),
        d("atto.5", "Bottom 5", "phone"), d("atto.6", "Bottom 6", "bt"), d("atto.7", "Bottom 7", "dnd"))
    Layout.SHOWROOM -> listOf(d("sr.music", "Top-left icon", "music"), d("sr.star", "Top-right icon", "themes"), d("sr.sun", "Bottom-right icon", "bright_up"))
    Layout.TUNNEL -> listOf(d("tn.map", "Header left icon", "nav"), d("tn.sig", "Header right icon", "network"), d("tn.music", "Bottom-left icon", "music"),
        d("tn.rep", "Bottom-left icon 2", "bt"), d("tn.cam", "Bottom-right icon 1", "files"), d("tn.mic", "Bottom-right icon 2", "voice"))
    Layout.ROADMAP, Layout.CLASSIC -> listOf(d("rm.l", "Left side panel", "wifi"), d("rm.r", "Right side panel", "bt"), d("rm.rep", "Bottom icon", "sound"))
    Layout.SPLITMAP -> listOf(d("sm.music", "Bottom icon 1", "music"), d("sm.star", "Bottom icon 2", "themes"), d("sm.contrast", "Map corner icon", "bright_up"))
    Layout.HOME -> listOf(d("home.aa", "Green pill", "androidauto"), d("home.cp", "Dark pill", "phone"), d("home.map", "Map pill", "maps"), d("home.voice", "Dock voice button", "voice"),
        d("home.1", "Dock 1", "radio"), d("home.2", "Dock 2", "bt"), d("home.3", "Dock 3", "files"), d("home.4", "Dock 4", "youtube"), d("home.5", "Dock 5", "settings"))
    else -> emptyList()
}

private val allDefs: Map<String, String> by lazy { Layout.values().flatMap { slotDefs(it) }.associate { it.key to it.def } }

private val iconCache = HashMap<String, ImageBitmap?>()
private fun appIcon(ctx: Context, pkg: String): ImageBitmap? = iconCache.getOrPut(pkg) {
    runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
}
private fun appLabel(ctx: Context, pkg: String): String =
    runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

class SlotView(val id: String, val label: String, val vec: ImageVector?, val bmp: ImageBitmap?, val run: () -> Unit)

private fun toast(ctx: Context, m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()
private fun launch(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { toast(ctx, fail) }
}

private fun launchPkgOrStore(ctx: Context, pkg: String, fail: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
    launch(ctx, i ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")), fail)
}

/** Opens the user's default navigation / maps application. */
fun openNavApp(ctx: Context) {
    val i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
        launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")), "No navigation app found")
    }
}

/** Opens the user's default audio player. */
fun openMusicPlayer(ctx: Context) {
    val i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
        launch(ctx, Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER), "No music player found")
    }
}

private val FILE_APPS = listOf("com.google.android.apps.nbu.files", "com.google.android.documentsui", "com.android.documentsui",
    "com.sec.android.app.myfiles", "com.mi.android.globalFileexplorer", "com.coloros.filemanager", "com.oneplus.filemanager",
    "com.android.fileexplorer", "com.huawei.hidisk", "com.vivo.filemanager", "com.asus.filemanager")

/** Opens the device's default file explorer. */
fun openFiles(ctx: Context) {
    val i = FILE_APPS.firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) }
    if (i != null) launch(ctx, i, "No file manager found")
    else launch(ctx, Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS), "No file manager found")
}

fun runAction(ctx: Context, d: CarData, rawId: String, cb: Cb) {
    val id = if (rawId == "camera") "files" else rawId
    if (id.startsWith("app:")) {
        val pkg = id.removePrefix("app:")
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) launch(ctx, i, "Can't open app") else toast(ctx, "App not installed")
        return
    }
    when (id) {
        "nav" -> openNavApp(ctx)
        "apps" -> cb.apps()
        "themes" -> cb.themes()
        "music" -> openMusicPlayer(ctx)
        "playpause" -> d.playPause()
        "next" -> d.next()
        "prev" -> d.prev()
        "vol_up" -> d.volStep(1f)
        "vol_down" -> d.volStep(-1f)
        "volume" -> d.showVolumeUi()
        "torch" -> d.toggleTorch()
        "bright_up" -> d.brightStep(.1f)
        "bright_down" -> d.brightStep(-.1f)
        "voice" -> launch(ctx, Intent(Intent.ACTION_VOICE_COMMAND), "No voice assistant")
        "radio" -> {
            val i = listOf("com.android.fmradio", "com.caf.fmradio", "com.oneplus.fmradio", "com.mediatek.fmradio").firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) }
            if (i != null) launch(ctx, i, "No FM radio app found") else toast(ctx, "No FM radio app found")
        }
        "maps" -> launchPkgOrStore(ctx, "com.google.android.apps.maps", "Google Maps unavailable")
        "youtube" -> launchPkgOrStore(ctx, "com.google.android.youtube", "YouTube unavailable")
        "phone" -> launch(ctx, Intent(Intent.ACTION_DIAL), "No dialer")
        "files" -> openFiles(ctx)
        "video" -> launch(ctx, Intent(MediaStore.ACTION_VIDEO_CAPTURE), "No camera app")
        "androidauto" -> launchPkgOrStore(ctx, "com.google.android.projection.gearhead", "Android Auto unavailable")
        "wifi" -> launch(ctx, Intent(Settings.ACTION_WIFI_SETTINGS), "Can't open Wi-Fi settings")
        "bt" -> launch(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Can't open Bluetooth settings")
        "hotspot", "network" -> launch(ctx, Intent(Settings.ACTION_WIRELESS_SETTINGS), "Can't open network settings")
        "location" -> launch(ctx, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), "Can't open location settings")
        "sound" -> launch(ctx, Intent(Settings.ACTION_SOUND_SETTINGS), "Can't open sound settings")
        "dnd" -> launch(ctx, Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS), "Can't open Do Not Disturb")
        "settings" -> launch(ctx, Intent(Settings.ACTION_SETTINGS), "Can't open Settings")
    }
}

@Composable
fun rememberSlot(d: CarData, key: String, cb: Cb): SlotView {
    val ctx = LocalContext.current
    val id = d.slotOf(key, allDefs[key] ?: "settings").let { if (it == "camera") "files" else it }
    val run = { runAction(ctx, d, id, cb) }
    if (id.startsWith("app:")) {
        val pkg = id.removePrefix("app:")
        return SlotView(id, appLabel(ctx, pkg), if (appIcon(ctx, pkg) == null) Icons.Outlined.Apps else null, appIcon(ctx, pkg), run)
    }
    val a = ACTIONS.firstOrNull { it.id == id } ?: ACTIONS.first { it.id == "settings" }
    return SlotView(id, a.label, a.icon, null, run)
}

@Composable
fun SlotGlyph(s: SlotView, size: Dp, tint: Color = Color.White) {
    if (s.bmp != null) Image(s.bmp, s.label, Modifier.size(size))
    else Icon(s.vec ?: Icons.Outlined.Apps, s.label, tint = tint, modifier = Modifier.size(size))
}

/** A plain clickable icon button driven by a configurable slot. Highlights when it is the active flashlight. */
@Composable
fun SlotIco(d: CarData, key: String, cb: Cb, size: Dp, tint: Color = Color.White, active: Color = Color(0xFF4DA3FF)) {
    val s = rememberSlot(d, key, cb)
    val on = s.id == "torch" && d.torchOn
    Box(Modifier.clickable(onClick = s.run)) { SlotGlyph(s, size, if (on) active else tint) }
}

/** Full-screen page to choose the app or action behind every configurable button of the current skin. */
@Composable
fun ButtonSettings(d: CarData, layout: Layout, apps: List<AppEntry>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val slots = slotDefs(layout)
    var editing by remember { mutableStateOf<SlotDef?>(null) }
    val cb = Cb({}, {}, {})
    Box(Modifier.fillMaxSize().background(Color(0xF5000000)).clickable(enabled = false) {}) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (editing == null) "Customize buttons" else editing!!.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (editing == null && slots.isNotEmpty()) TextButton({ d.resetSlots(slots.map { it.key }) }) { Text("Reset all", color = Color(0xFF4DA3FF)) }
                TextButton({ if (editing != null) editing = null else onClose() }) { Text(if (editing != null) "Back" else "Close", color = Color.White) }
            }
            val e = editing
            if (e == null) {
                if (slots.isEmpty()) Text("This theme has no configurable buttons. Switch to Tesla, BYD or Atto.", color = Color(0xFFB8C0CC), modifier = Modifier.padding(top = 16.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(slots, key = { it.key }) { sd ->
                        val s = rememberSlot(d, sd.key, cb)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A1D22)).clickable { editing = sd }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            SlotGlyph(s, 28.dp)
                            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                Text(sd.title, color = Color(0xFFB8C0CC), fontSize = 12.sp)
                                Text(s.label, color = Color.White, fontSize = 16.sp)
                            }
                        }
                    }
                }
            } else {
                val cur = d.slotOf(e.key, e.def)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text("ACTIONS", color = Color(0xFF4DA3FF), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                    items(ACTIONS, key = { it.id }) { a ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (cur == a.id) Color(0xFF22406B) else Color(0xFF1A1D22))
                            .clickable { d.setSlot(e.key, a.id); editing = null }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(a.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Text(a.label, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                    item { Text("APPS", color = Color(0xFF4DA3FF), fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp)) }
                    items(apps, key = { "app:" + it.pkg }) { app ->
                        val id = "app:" + app.pkg
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (cur == id) Color(0xFF22406B) else Color(0xFF1A1D22))
                            .clickable { d.setSlot(e.key, id); editing = null }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(remember(app.pkg) { app.icon.toBitmap(72, 72).asImageBitmap() }, null, Modifier.size(28.dp))
                            Text(app.label, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        }
    }
}
