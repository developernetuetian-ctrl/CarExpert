package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

// BYD DiLink-inspired palette: deep navy glass cards, cool blue accent.
private val BBg1 = Color(0xFF0C1322)
private val BBg2 = Color(0xFF05080F)
private val BCard = Color(0xFF131C2E)
private val BCardHi = Color(0xFF1A2540)
private val BLine = Color(0x1FFFFFFF)
private val BBlue = Color(0xFF3D8BFF)
private val BGreen = Color(0xFF2BD66B)
private val BDim = Color(0xFF8E9BB3)

private fun go(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show() }
}
private fun goPkg(ctx: Context, pkg: String, fail: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
    if (i != null) go(ctx, i, fail) else go(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")), fail)
}

@Composable
private fun GCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val sh = RoundedCornerShape(22.dp)
    val m = modifier.clip(sh).background(Brush.linearGradient(listOf(BCardHi, BCard))).border(1.dp, BLine, sh)
    Box(if (onClick != null) m.clickable(onClick = onClick) else m, content = content)
}

@Composable
fun BydSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val k = if (d.useMph) 0.621371f else 1f
    val su = if (d.useMph) "mph" else "km/h"
    var rename by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BBg1, BBg2)))) {
        val H = maxHeight
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
            // ---- status bar
            Row(Modifier.fillMaxWidth().weight(.11f), verticalAlignment = Alignment.CenterVertically) {
                Text(if (d.speed < 1f) "P" else "D", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Text(if (d.live) "READY" else "DEMO", color = if (d.live) BGreen else Color(0xFFFFB020), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.weight(1f))
                d.tempC?.let { Text("$it°C", color = Color.White, fontSize = 13.sp); Spacer(Modifier.width(12.dp)) }
                Icon(Icons.Default.Wifi, null, tint = if (d.wifiOn) Color.White else Color(0xFF445066), modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.Bluetooth, null, tint = if (d.btOn) Color.White else Color(0xFF445066), modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(12.dp))
                Icon(if (d.locked) Icons.Default.Lock else Icons.Default.LockOpen, null, tint = if (d.locked) Color.White else BBlue,
                    modifier = Modifier.size(19.dp).clickable { d.locked = !d.locked; Toast.makeText(ctx, if (d.locked) "Doors locked" else "Doors unlocked", Toast.LENGTH_SHORT).show() })
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.GridView, null, tint = Color.White, modifier = Modifier.size(19.dp).clickable(onClick = onThemes))
            }
            // ---- main
            Row(Modifier.fillMaxWidth().weight(.75f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // left: vehicle
                GCard(Modifier.weight(.46f).fillMaxHeight()) {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x553D8BFF), Color.Transparent), Offset(300f, 420f), 520f)))
                    CarViewer(Modifier.align(Alignment.Center).offset(y = -H * .02f).fillMaxWidth(.9f).fillMaxHeight(.6f))
                    Text(d.carName.uppercase(), Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 12.dp).clickable { rename = true },
                        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Row(Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 10.dp), verticalAlignment = Alignment.Bottom) {
                        Text("${(d.speed * k).roundToInt()}", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light, lineHeight = 34.sp)
                        Text(" $su", color = BDim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp).clickable { d.useMph = !d.useMph })
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        BStat("BATTERY", "${d.battPct}%")
                        BStat("TRIP", "%.1f %s".format(d.tripKm * k, if (d.useMph) "mi" else "km"))
                        BStat("TIME", fmtTrip(d.tripSec))
                        BStat("MODE", listOf("ECO", "NORMAL", "SPORT")[d.driveMode.coerceIn(0, 2)])
                    }
                }
                // right: cards
                Column(Modifier.weight(.54f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GCard(Modifier.fillMaxWidth().weight(.4f), onClick = onNav) {
                        Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF173060)), contentAlignment = Alignment.Center) {
                                val ic = d.navIcon
                                if (d.navManeuver.isNotEmpty()) Icon(maneuverVector(d.navManeuver), null, tint = BBlue, modifier = Modifier.size(34.dp))
                                else if (ic != null) Image(ic, null, Modifier.size(34.dp))
                                else Icon(Icons.Default.Navigation, null, tint = BBlue, modifier = Modifier.size(32.dp))
                            }
                            Column(Modifier.padding(start = 14.dp)) {
                                Text("NAVIGATION", color = BBlue, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                                Text(d.navTitle.ifEmpty { "Where to?" }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(if (d.navActive) listOf(d.navText, d.navSub).filter { it.isNotEmpty() }.joinToString(" · ") else "Tap to search a destination", color = BDim, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                    GCard(Modifier.fillMaxWidth().weight(.34f)) {
                        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF22304F)), contentAlignment = Alignment.Center) {
                                val a = d.art
                                if (a != null) Image(a, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Icon(Icons.Default.MusicNote, null, tint = BDim, modifier = Modifier.fillMaxSize(.5f))
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(d.title.ifEmpty { "Nothing playing" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(if (d.title.isNotEmpty()) d.artist else "Radio, Bluetooth or USB", color = BDim, fontSize = 10.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable { d.prev() })
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.size(40.dp).clip(CircleShape).background(BBlue).clickable { d.playPause() }, contentAlignment = Alignment.Center) {
                                Icon(if (d.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable { d.next() })
                        }
                    }
                    GCard(Modifier.fillMaxWidth().weight(.26f)) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            BTemp(d.tempL, { d.tempL = (d.tempL - .5f).coerceAtLeast(16f) }, { d.tempL = (d.tempL + .5f).coerceAtMost(30f) })
                            Icon(Icons.Default.Air, null, tint = if (d.fanLevel > 0) BBlue else Color.White, modifier = Modifier.size(24.dp).clickable { d.fanLevel = (d.fanLevel + 1) % 4 })
                            Text(if (d.fanLevel == 0) "OFF" else "FAN ${d.fanLevel}", color = BDim, fontSize = 10.sp)
                            Icon(Icons.Default.Window, null, tint = if (d.defFront) BBlue else Color.White, modifier = Modifier.size(22.dp).clickable { d.defFront = !d.defFront })
                            BTemp(d.tempR, { d.tempR = (d.tempR - .5f).coerceAtLeast(16f) }, { d.tempR = (d.tempR + .5f).coerceAtMost(30f) })
                        }
                    }
                }
            }
            // ---- dock
            GCard(Modifier.fillMaxWidth().weight(.14f).padding(top = 0.dp)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    BDock(Icons.Default.Home, "Home") { onApps() }
                    BDock(Icons.Default.Navigation, "Navi", onNav)
                    BDock(Icons.Default.MusicNote, "Music") { d.playPause() }
                    BDock(Icons.Default.Phone, "Phone") { go(ctx, Intent(Intent.ACTION_DIAL), "No dialer") }
                    BDock(Icons.Default.PhotoCamera, "Camera") { go(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "No camera app") }
                    BDock(Icons.Default.PhoneAndroid, "Android Auto") { goPkg(ctx, "com.google.android.projection.gearhead", "Android Auto unavailable") }
                    BDock(Icons.Default.Bluetooth, "Bluetooth") { go(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Can't open Bluetooth") }
                    BDock(Icons.Default.Settings, "Settings") { go(ctx, Intent(Settings.ACTION_SETTINGS), "Can't open Settings") }
                    BDock(Icons.Default.Apps, "Apps", onApps)
                }
            }
        }
        if (rename) RenameDialog(d.carName, { d.renameCar(it) }) { rename = false }
    }
}

@Composable
private fun BStat(k: String, v: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(k, color = BDim, fontSize = 8.sp)
        Text(v, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BTemp(v: Float, dec: () -> Unit, inc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = dec))
        Text("%.1f".format(v), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light)
        Icon(Icons.Default.ChevronRight, null, tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = inc))
    }
}

@Composable
private fun BDock(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFFE8EEFA), modifier = Modifier.size(22.dp))
        Text(label, color = BDim, fontSize = 8.sp, maxLines = 1)
    }
}
