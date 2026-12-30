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
    val cb = Cb(onApps, onThemes, onNav)
    val now by rememberNow()
    val k = if (d.useMph) 0.621371f else 1f
    val su = if (d.useMph) "mph" else "km/h"
    var rename by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BBg1, BBg2)))) {
        val H = maxHeight
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
            // ---- status bar
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (d.speed < 1f) "P" else "D", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Text(if (d.live) "GPS" else "NO GPS", color = if (d.live) BGreen else Color(0xFFFFB020), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.weight(1f))
                d.tempC?.let { Text("$it°C", color = Color.White, fontSize = 13.sp); Spacer(Modifier.width(12.dp)) }
                Icon(Icons.Default.Wifi, null, tint = if (d.wifiOn) Color.White else Color(0xFF445066), modifier = Modifier.size(17.dp).clickable { go(ctx, Intent(Settings.ACTION_WIFI_SETTINGS), "Can't open Wi-Fi settings") })
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.Bluetooth, null, tint = if (d.btOn) Color.White else Color(0xFF445066), modifier = Modifier.size(17.dp).clickable { go(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Can't open Bluetooth settings") })
                Spacer(Modifier.width(12.dp))
                SlotIco(d, "byd.dnd", cb, 19.dp, Color.White, BBlue)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.Palette, null, tint = Color.White, modifier = Modifier.size(19.dp).clickable(onClick = onThemes))
            }
            // ---- main
            Row(Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        BStat("ALT", "${d.altitude.roundToInt()} m")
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
                            BTemp("VOL ${d.volPct}", { d.volStep(-.05f) }, { d.volStep(.05f) })
                            SlotIco(d, "byd.torch", cb, 24.dp, Color.White, BBlue)
                            Text(rememberSlot(d, "byd.torch", cb).label, color = BDim, fontSize = 10.sp, maxLines = 1, modifier = Modifier.widthIn(max = 70.dp))
                            SlotIco(d, "byd.hot", cb, 22.dp, Color.White, BBlue)
                            BTemp("LCD ${d.brightPct}", { d.brightStep(-.1f) }, { d.brightStep(.1f) })
                        }
                    }
                }
            }
            // ---- dock
            GCard(Modifier.fillMaxWidth().height(58.dp)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    BDock(Icons.Default.Home, "Home") { onApps() }
                    BSlot(d, "byd.1", cb)
                    BSlot(d, "byd.2", cb)
                    BSlot(d, "byd.3", cb)
                    BSlot(d, "byd.4", cb)
                    BSlot(d, "byd.5", cb)
                    BSlot(d, "byd.6", cb)
                    BSlot(d, "byd.7", cb)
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
private fun BTemp(text: String, dec: () -> Unit, inc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = dec))
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Light)
        Icon(Icons.Default.ChevronRight, null, tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = inc))
    }
}

@Composable
private fun BSlot(d: CarData, key: String, cb: Cb) {
    val s = rememberSlot(d, key, cb)
    Column(Modifier.clickable(onClick = s.run).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SlotGlyph(s, 22.dp, Color(0xFFE8EEFA))
        Text(s.label.substringBefore(" settings").substringBefore(" /"), color = BDim, fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun BDock(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFFE8EEFA), modifier = Modifier.size(22.dp))
        Text(label, color = BDim, fontSize = 8.sp, maxLines = 1)
    }
}
