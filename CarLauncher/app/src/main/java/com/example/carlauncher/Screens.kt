package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.sin

data class AppEntry(val label: String, val pkg: String, val icon: Drawable)

fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
        .filter { it.pkg != ctx.packageName }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun rememberDemoSpeed(): State<Float> {
    val s = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var t = 0f
        while (true) { t += 0.03f; s.floatValue = 70f + 55f * sin(t) + 15f * sin(t * 3.1f); delay(40) }
    }
    return s
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(theme: CarTheme, data: CarData, onTheme: (CarTheme) -> Unit) {
    val ctx = LocalContext.current
    val apps = remember { loadApps(ctx) }
    val pager = rememberPagerState(pageCount = { 2 })
    var picker by remember { mutableStateOf(false) }
    var showApps by remember { mutableStateOf(false) }
    var navDlg by remember { mutableStateOf(false) }
    val onNav = { navDlg = true }
    LaunchedEffect(Unit) { while (true) { data.tick(); delay(100) } }
    if (theme.layout.isSkin) {
        Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
            when (theme.layout) {
                Layout.TESLA -> TeslaSkin(data, { showApps = true }, { picker = true }, onNav)
                Layout.BYD2 -> BydSkin2(data, { showApps = true }, { picker = true }, onNav)
                Layout.BYD -> BydSkin(data, { showApps = true }, { picker = true }, onNav)
                Layout.ATTO -> AttoSkin(data, { showApps = true }, { picker = true })
                Layout.HOME -> HomeSkin(data, { showApps = true }, { picker = true }, onNav)
                Layout.SHOWROOM -> ShowroomSkin(data, { showApps = true }, { picker = true })
                Layout.TUNNEL -> TunnelSkin(data, { showApps = true }, { picker = true }, onNav)
                Layout.ROADMAP -> RoadmapSkin(data, { showApps = true }, { picker = true }, onNav, false)
                Layout.SPLITMAP -> SplitMapSkin(data, { showApps = true }, { picker = true }, onNav)
                else -> RoadmapSkin(data, { showApps = true }, { picker = true }, onNav, true)
            }
            if (showApps) Box(Modifier.fillMaxSize().background(Color(0xEE000000))) {
                AppGrid(theme, apps)
                IconButton({ showApps = false }, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
            }
            if (picker) ThemePicker(theme, onTheme) { picker = false }
            if (navDlg) NavDialog(data, { q ->
                if (BuildConfig.DIRECTIONS_KEY.isNotEmpty()) data.startRoute(q)
                else runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("google.navigation:q=" + android.net.Uri.encode(q))).setPackage("com.google.android.apps.maps")) }
            }) { navDlg = false }
        }
        return
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom))).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(theme) { picker = true }
            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                if (page == 0) Dashboard(theme) else AppGrid(theme, apps)
            }
            Dock(theme, pager.currentPage)
        }
        if (picker) ThemePicker(theme, onTheme) { picker = false }
    }
}

@Composable
fun TopBar(theme: CarTheme, onThemes: () -> Unit) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now), color = theme.subText, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = theme.text, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        IconButton(onThemes) { Icon(Icons.Default.Palette, "Themes", tint = theme.accent) }
    }
}

@Composable
fun Dashboard(theme: CarTheme) {
    val speed by rememberDemoSpeed()
    val rpm = speed * 38f
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        when (theme.layout) {
            Layout.DUAL_GAUGE -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Gauge(speed, 240f, "km/h", theme, 260.dp, theme.accent2)
                MusicCard(theme, Modifier.width(240.dp))
                Gauge(rpm, 8000f, "rpm", theme, 260.dp, theme.accent)
            }
            Layout.SINGLE_GAUGE -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Gauge(speed, 240f, "km/h", theme, 300.dp)
                MusicCard(theme, Modifier.width(300.dp))
            }
            Layout.TILES -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile(theme, Modifier.weight(1f)) { Gauge(speed, 240f, "km/h", theme, 120.dp) }
                    Tile(theme, Modifier.weight(1f)) { MusicCard(theme, Modifier) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile(theme, Modifier.weight(1f)) { Stat("Fuel", "62 %", theme) }
                    Tile(theme, Modifier.weight(1f)) { Stat("Trip", "148 km", theme) }
                }
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Equalizer(theme, Modifier.fillMaxWidth().height(110.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    MusicCard(theme, Modifier.weight(1f))
                    Gauge(speed, 240f, "km/h", theme, 200.dp)
                }
            }
        }
    }
}

@Composable
fun Tile(theme: CarTheme, modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(theme.panel), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun Stat(label: String, value: String, theme: CarTheme) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = theme.text, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(label, color = theme.subText, fontSize = 14.sp)
    }
}

@Composable
fun MusicCard(theme: CarTheme, modifier: Modifier) {
    var playing by remember { mutableStateOf(true) }
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(theme.panel.copy(alpha = .85f)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Night Drive", color = theme.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text("Demo Artist", color = theme.subText, fontSize = 14.sp)
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton({}) { Icon(Icons.Default.SkipPrevious, null, tint = theme.text) }
            IconButton({ playing = !playing }, Modifier.clip(CircleShape).background(theme.accent)) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = theme.bgBottom)
            }
            IconButton({}) { Icon(Icons.Default.SkipNext, null, tint = theme.text) }
        }
    }
}

@Composable
fun Equalizer(theme: CarTheme, modifier: Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { t += 0.15f; delay(50) } }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        repeat(48) { i ->
            val h = (abs(sin(t + i * 0.45f)) * 0.7f + abs(sin(t * 0.6f + i * 1.3f)) * 0.3f).coerceIn(0.05f, 1f)
            Box(Modifier.weight(1f).fillMaxHeight(h).background(theme.accent.copy(alpha = .35f + .65f * h)))
        }
    }
}

@Composable
fun AppGrid(theme: CarTheme, apps: List<AppEntry>) {
    val ctx = LocalContext.current
    LazyVerticalGrid(GridCells.Adaptive(110.dp), Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(apps, key = { it.pkg }) { app ->
            Column(Modifier.clip(RoundedCornerShape(14.dp)).background(theme.panel)
                .clickable { ctx.packageManager.getLaunchIntentForPackage(app.pkg)?.let(ctx::startActivity) }
                .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(app.icon.toBitmap(96, 96).asImageBitmap(), app.label, Modifier.size(56.dp))
                Text(app.label, color = theme.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
fun Dock(theme: CarTheme, page: Int) {
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(2) { i ->
            Box(Modifier.padding(4.dp).size(if (i == page) 28.dp else 8.dp, 8.dp).clip(CircleShape)
                .background(if (i == page) theme.accent else theme.subText.copy(alpha = .5f)))
        }
    }
}

@Composable
fun ThemePicker(current: CarTheme, onPick: (CarTheme) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .7f)).clickable(onClick = onClose),
        contentAlignment = Alignment.Center) {
        val ctx = LocalContext.current
        Column(Modifier.widthIn(max = 720.dp).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton({ ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Enable music + navigation info (notification access)", color = Color.White) }
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.weight(1f, false),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Themes, key = { it.id }) { t ->
                Column(Modifier.clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(t.bgTop, t.bgBottom)))
                    .clickable { onPick(t); onClose() }.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(t.accent, t.accent2, t.panel).forEach { Box(Modifier.size(22.dp).clip(CircleShape).background(it)) }
                    }
                    Text(t.name, color = if (t.id == "lime") t.accent else t.text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                    if (t.id == current.id) Text("Active", color = t.accent, fontSize = 12.sp)
                }
            }
        }
    }
    }
}









