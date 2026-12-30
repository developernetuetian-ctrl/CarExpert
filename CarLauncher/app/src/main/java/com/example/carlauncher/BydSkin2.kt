package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

// DiLink 3.0 style: charcoal canvas, flat dark panels, colourful rounded app icons, persistent climate bar.
private val DBg = Color(0xFF0E1012)
private val DPanel = Color(0xFF1B1E22)
private val DPanel2 = Color(0xFF24282D)
private val DTeal = Color(0xFF19C3B1)
private val DBlue = Color(0xFF2F7BFF)
private val DDim = Color(0xFF8A9199)

private fun dGo(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show() }
}
private fun dGoPkg(ctx: Context, pkg: String, fail: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
    if (i != null) dGo(ctx, i, fail) else dGo(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")), fail)
}

@Composable
private fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val m = modifier.clip(RoundedCornerShape(18.dp)).background(DPanel)
    Box(if (onClick != null) m.clickable(onClick = onClick) else m, content = content)
}

@Composable
private fun AppIcon(d: CarData, key: String, cb: Cb, c1: Color, c2: Color, sz: androidx.compose.ui.unit.Dp = 46.dp, modifier: Modifier = Modifier) {
    val s = rememberSlot(d, key, cb)
    Column(modifier.clickable(onClick = s.run), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(sz).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) {
            SlotGlyph(s, sz * .56f)
        }
        Text(s.label.substringBefore(" settings").substringBefore(" /"), color = Color(0xFFD5DAE0), fontSize = 9.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun BydSkin2(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val ctx = LocalContext.current
    val cb = Cb(onApps, onThemes, onNav)
    val now by rememberNow()
    val k = if (d.useMph) 0.621371f else 1f
    var rename by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(DBg)) {
        Column(Modifier.fillMaxSize()) {
            // ---- status bar
            Row(Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
                Text(SimpleDateFormat("EEE, d MMM", Locale.US).format(now), color = DDim, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                d.tempC?.let { Text("$it°C", color = Color.White, fontSize = 12.sp); Spacer(Modifier.width(12.dp)) }
                Icon(Icons.Default.Wifi, null, tint = if (d.wifiOn) Color.White else Color(0xFF454B53), modifier = Modifier.size(15.dp).clickable { dGo(ctx, Intent(Settings.ACTION_WIFI_SETTINGS), "Can't open Wi-Fi settings") })
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.Bluetooth, null, tint = if (d.btOn) Color.White else Color(0xFF454B53), modifier = Modifier.size(15.dp).clickable { dGo(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Can't open Bluetooth settings") })
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.Palette, null, tint = Color.White, modifier = Modifier.size(17.dp).clickable(onClick = onThemes))
            }
            // ---- body
            Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp).padding(top = 4.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // left: vehicle status
                Panel(Modifier.weight(.30f).fillMaxHeight()) {
                    Column(Modifier.fillMaxSize().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (d.speed < 1f) "P" else "D", color = DTeal, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(d.carName, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.clickable { rename = true })
                        }
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CarViewer(Modifier.fillMaxSize())
                        }
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${(d.speed * k).roundToInt()}", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light, lineHeight = 30.sp)
                            Text(if (d.useMph) " mph" else " km/h", color = DDim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 3.dp).clickable { d.useMph = !d.useMph })
                            Spacer(Modifier.weight(1f))
                            Text("${d.battPct}%", color = DTeal, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        Canvas(Modifier.fillMaxWidth().height(6.dp).padding(top = 2.dp)) {
                            drawRoundRect(DPanel2, Offset.Zero, size, CornerRadius(size.height / 2))
                            drawRoundRect(Brush.horizontalGradient(listOf(DTeal, Color(0xFF7CE38B))), Offset.Zero, Size(size.width * d.battery.coerceIn(0f, 1f), size.height), CornerRadius(size.height / 2))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            DStat("TRIP", "%.1f %s".format(d.tripKm * k, if (d.useMph) "mi" else "km"))
                            DStat("TIME", fmtTrip(d.tripSec))
                            DStat("ALT", "${d.altitude.roundToInt()} m")
                        }
                    }
                }
                // centre: map
                Panel(Modifier.weight(.40f).fillMaxHeight(), onClick = onNav) {
                    MapPanel(d, Modifier.fillMaxSize())
                    Row(Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xE61B1E22)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (d.navManeuver.isNotEmpty()) maneuverVector(d.navManeuver) else Icons.Default.Navigation, null, tint = DTeal, modifier = Modifier.size(22.dp))
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(d.navTitle.ifEmpty { "Where to?" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp))
                            Text(if (d.navActive) listOf(d.navText, d.navSub).filter { it.isNotEmpty() }.joinToString(" · ") else "Tap to search", color = DDim, fontSize = 9.sp, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp))
                        }
                    }
                }
                // right: apps + music
                Column(Modifier.weight(.30f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Panel(Modifier.fillMaxWidth().weight(.58f)) {
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                          val sz = ((maxHeight - 12.dp) / 2 - 16.dp).coerceIn(26.dp, 46.dp)
                          Column(Modifier.fillMaxSize().padding(vertical = 6.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                AppIcon(d, "byd2.1", cb, Color(0xFF2F7BFF), Color(0xFF1B4FB8), sz)
                                AppIcon(d, "byd2.2", cb, Color(0xFF2BD66B), Color(0xFF14994A), sz)
                                AppIcon(d, "byd2.3", cb, Color(0xFF8E6CFF), Color(0xFF5A3FD0), sz)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                AppIcon(d, "byd2.4", cb, Color(0xFFFF8A3D), Color(0xFFD65A10), sz)
                                AppIcon(d, "byd2.5", cb, Color(0xFF8A9199), Color(0xFF555B63), sz)
                                AppIcon(d, "byd2.6", cb, Color(0xFF19C3B1), Color(0xFF0E8A7D), sz)
                            }
                          }
                        }
                    }
                    Panel(Modifier.fillMaxWidth().weight(.42f)) {
                        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(DPanel2), contentAlignment = Alignment.Center) {
                                    val a = d.art
                                    if (a != null) Image(a, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    else Icon(Icons.Default.MusicNote, null, tint = DDim, modifier = Modifier.size(18.dp))
                                }
                                Column(Modifier.padding(start = 8.dp)) {
                                    Text(d.title.ifEmpty { "Nothing playing" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                    Text(if (d.title.isNotEmpty()) d.artist else "Radio, BT or USB", color = DDim, fontSize = 9.sp, maxLines = 1)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(24.dp).clickable { d.prev() })
                                Box(Modifier.size(34.dp).clip(CircleShape).background(DTeal).clickable { d.playPause() }, contentAlignment = Alignment.Center) {
                                    Icon(if (d.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp).clickable { d.next() })
                            }
                        }
                    }
                }
            }
            // ---- persistent climate bar (DiLink hallmark)
            Row(Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 10.dp).padding(top = 0.dp, bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(DPanel).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                BarBtn(Icons.Default.Home, false) { onApps() }
                SlotIco(d, "byd2.b1", cb, 24.dp, Color.White, DTeal)
                SlotIco(d, "byd2.b2", cb, 24.dp, Color.White, DTeal)
                SlotIco(d, "byd2.b3", cb, 24.dp, Color.White, DTeal)
                DTemp("VOL ${d.volPct}", { d.volStep(-.05f) }, { d.volStep(.05f) })
                SlotIco(d, "byd2.b4", cb, 22.dp, Color.White, DTeal)
                DTemp("LCD ${d.brightPct}", { d.brightStep(-.1f) }, { d.brightStep(.1f) })
                SlotIco(d, "byd2.b5", cb, 24.dp, Color.White, DTeal)
                SlotIco(d, "byd2.b6", cb, 24.dp, Color.White, DTeal)
                SlotIco(d, "byd2.b7", cb, 24.dp, Color.White, DTeal)
            }
        }
        if (rename) RenameDialog(d.carName, { d.renameCar(it) }) { rename = false }
    }
}

@Composable
private fun DStat(k: String, v: String) {
    Column { Text(k, color = DDim, fontSize = 8.sp); Text(v, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun BarBtn(icon: ImageVector, on: Boolean, onClick: () -> Unit) {
    Icon(icon, null, tint = if (on) DTeal else Color.White, modifier = Modifier.size(24.dp).clickable(onClick = onClick))
}

@Composable
private fun DTemp(text: String, dec: () -> Unit, inc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ChevronLeft, null, tint = DDim, modifier = Modifier.size(24.dp).clickable(onClick = dec))
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Light)
        Icon(Icons.Default.ChevronRight, null, tint = DDim, modifier = Modifier.size(24.dp).clickable(onClick = inc))
    }
}
