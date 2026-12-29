package com.example.carlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.*
import kotlin.math.roundToInt

private val Bg = Brush.radialGradient(listOf(Color(0xFF4A4A4F), Color(0xFF18181A), Color(0xFF030304)), Offset(1200f, 500f), 1500f)
private val Silver = Brush.verticalGradient(listOf(Color(0xFFF0F0F4), Color(0xFF7A7A82), Color(0xFFD8D8DC)))

@Composable
private fun IconBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, size: Int = 26, tint: Color = Color.White) {
    Icon(icon, null, tint = tint, modifier = Modifier.size(size.dp).clickable(onClick = onClick))
}

private val SlantTag = GenericShape { s, _ -> moveTo(0f, 0f); lineTo(s.width, 0f); lineTo(s.width - s.height * .5f, s.height); lineTo(0f, s.height); close() }
private val SlantTagR = GenericShape { s, _ -> moveTo(s.height * .5f, 0f); lineTo(s.width, 0f); lineTo(s.width, s.height); lineTo(0f, s.height); close() }

@Composable
private fun TripCard(d: CarData, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(8.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2A2A2E), Color(0xFF0C0C0E)))).clickable { d.resetTrip() }.padding(horizontal = 16.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("TRIP TIME/DISTANCE", color = Color(0xFF8A8A92), fontSize = 7.sp)
        Text(fmtTrip(d.tripSec), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
        Text("%.2f Km".format(d.tripKm), color = Color(0xFFB0B0B8), fontSize = 13.sp, fontFamily = Num)
    }
}

@Composable
private fun MediaRow(d: CarData, extraLeft: @Composable () -> Unit = {}, extraRight: @Composable () -> Unit = {}, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        extraLeft()
        MediaBar(d, showTitle = false)
        extraRight()
    }
}

@Composable
fun ShowroomSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit) {
    val now by rememberNow(); val cal = Calendar.getInstance().apply { time = now }
    val dateStr = android.text.format.DateFormat.format("EEEE, d MMMM", now).toString().uppercase()
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        val H = maxHeight
        Sparkline(Modifier.align(Alignment.CenterStart).offset(y = -H * .27f).fillMaxWidth(.4f).height(H * .16f), d.playing)
        HeaderPanel(Modifier.align(Alignment.TopCenter)) {
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Default.MusicNote, { d.playPause() }, 20, Color(0xFFB0B0B8))
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF2A2A2E)), contentAlignment = Alignment.Center) { IconBtn(Icons.Default.Home, onApps, 22) }
                IconBtn(Icons.Default.StarBorder, onThemes, 20, Color(0xFFB0B0B8))
            }
        }
        Column(Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 4.dp), horizontalAlignment = Alignment.End) {
            Text("%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, fontFamily = Num, lineHeight = 40.sp)
            Text(dateStr, color = Color.White, fontSize = 10.sp, fontFamily = Num)
        }
        Text("CARDASH", Modifier.align(Alignment.TopCenter).padding(top = H * .2f), style = TextStyle(brush = Silver, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp))
        Canvas(Modifier.align(Alignment.Center).offset(y = H * .2f).fillMaxWidth(.62f).height(H * .16f)) {
            drawOval(Brush.radialGradient(listOf(Color(0xFF6A6A70).copy(alpha = .55f), Color.Transparent), center, size.width * .5f), Offset.Zero, size)
        }
        CarViewer(Modifier.align(Alignment.Center).offset(y = H * .04f).fillMaxWidth(.44f).fillMaxHeight(.5f))
        Column(Modifier.align(Alignment.CenterStart).offset(y = -H * .02f)) {
            Text("SPEED", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Num, letterSpacing = 1.sp,
                modifier = Modifier.clip(SlantTag).background(Color(0xFF5A5A60)).padding(start = 12.dp, end = 26.dp, top = 2.dp, bottom = 2.dp))
            Text("${d.speed.roundToInt()}", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold, fontFamily = Num, lineHeight = 52.sp, modifier = Modifier.padding(start = 36.dp))
            Text(if (d.live) "Km/H" else "Km/H · DEMO", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(start = 52.dp))
        }
        Column(Modifier.align(Alignment.CenterEnd).offset(y = -H * .08f), horizontalAlignment = Alignment.End) {
            Text("TRIP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Num, letterSpacing = 1.sp,
                modifier = Modifier.clip(SlantTagR).background(Color(0xFF5A5A60)).padding(start = 26.dp, end = 12.dp, top = 2.dp, bottom = 2.dp))
            Text(fmtTrip(d.tripSec), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, fontFamily = Num, lineHeight = 40.sp, modifier = Modifier.padding(end = 14.dp).clickable { d.resetTrip() })
            Text("%.2f Km".format(d.tripKm), color = Color(0xFFB0B0B8), fontSize = 12.sp, fontFamily = Num, modifier = Modifier.padding(end = 18.dp))
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(Icons.Default.SatelliteAlt to (if (d.live) "FIX" else "0/0"), Icons.Default.Terrain to "${d.altitude.roundToInt()} m", Icons.Default.Explore to "${d.heading.roundToInt()}° ${listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((d.heading + 22.5f) / 45f).toInt() % 8]}").forEach { (ic, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(ic, null, tint = Color(0xFFB0B0B8), modifier = Modifier.size(14.dp)); Text(v, color = Color.White, fontSize = 10.sp, fontFamily = Num) }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("CARDASH", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = Num, modifier = Modifier.padding(end = 10.dp))
            IconBtn(Icons.Default.WbSunny, onThemes, 28); IconBtn(Icons.Default.Apps, onApps, 28); IconBtn(Icons.Default.Settings, onThemes, 28)
        }
        HeaderPanel(Modifier.align(Alignment.BottomCenter), fromTop = false) {
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Default.FastRewind, { d.prev() }, 26)
                IconBtn(if (d.playing) Icons.Default.Pause else Icons.Default.PlayArrow, { d.playPause() }, 30)
                IconBtn(Icons.Default.FastForward, { d.next() }, 26)
            }
        }
    }
}

@Composable
fun TunnelSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val now by rememberNow(); val cal = Calendar.getInstance().apply { time = now }
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        val H = maxHeight; val big = H * .56f
        Bezel(Modifier.fillMaxSize())
        SideBars(d.playing, Modifier.align(Alignment.CenterStart).width(22.dp).height(H * .55f).offset(y = H * .1f))
        SideBars(d.playing, Modifier.align(Alignment.CenterEnd).width(22.dp).height(H * .55f).offset(y = H * .1f), fromRight = true)
        Row(Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("RAM", color = Color(0xFF8A8A92), fontSize = 8.sp); Spacer(Modifier.width(4.dp))
            Box(Modifier.width(90.dp).height(4.dp).background(Color(0xFF2A2A2E))) { Box(Modifier.fillMaxHeight().fillMaxWidth(d.ram).background(Orange)) }
        }
        Row(Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(90.dp).height(4.dp).background(Color(0xFF2A2A2E))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (d.live) 1f else .1f).background(Color(0xFF2EC24A))) }
            Spacer(Modifier.width(4.dp)); Text("GPS", color = Color(0xFF8A8A92), fontSize = 8.sp)
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 30.dp).padding(top = 12.dp, bottom = 40.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(Modifier.height(10.dp))
                CompassDial(d.heading, d.altitude, big)
                TripCard(d)
            }
            Column(Modifier.weight(1.1f), horizontalAlignment = Alignment.CenterHorizontally) {
                HeaderPanel(Modifier.offset(y = (-12).dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            IconBtn(Icons.Default.Map, onNav, 16, Color(0xFFB0B0B8))
                            Text("%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
                            IconBtn(Icons.Default.SignalCellularAlt, {}, 16, Color(0xFFB0B0B8))
                        }
                        WeekStrip(cal)
                    }
                }
                NavBlock(d, speedSize = 40, onClick = onNav)
                RoadCar(d.speed, true, Modifier.fillMaxWidth().weight(1f))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(Modifier.height(10.dp))
                AnalogClock(big, watch = true)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmallGauge(d.battery, "BAT", "${(d.battery * 100).roundToInt()}%", H * .19f, Color(0xFF2EC24A))
                    SmallGauge(d.batteryTemp / 60f, "TMP", "${d.batteryTemp.roundToInt()}°", H * .19f, Color(0xFFFFA000))
                    SmallGauge(d.ram, "RAM", "${(d.ram * 100).roundToInt()}%", H * .19f)
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).fillMaxWidth(.86f), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Default.MusicNote, { d.playPause() }); MediaBar(d, showTitle = false); IconBtn(Icons.Default.Repeat, {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Default.PhotoCamera, {}); IconBtn(Icons.Default.Mic, {}); IconBtn(Icons.Default.Settings, onThemes); IconBtn(Icons.Default.Apps, onApps)
            }
        }
    }
}

@Composable
private fun WeekStrip(cal: Calendar) {
    val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, dd ->
            Text(dd, fontSize = 7.sp, color = if (i == dow) Color.Black else Color(0xFF8A8A92), fontWeight = FontWeight.Bold,
                modifier = if (i == dow) Modifier.background(Color(0xFFE0E0E4), RoundedCornerShape(2.dp)).padding(horizontal = 2.dp) else Modifier)
        }
    }
}

@Composable
fun RoadmapSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit, classic: Boolean) {
    val now by rememberNow(); val cal = Calendar.getInstance().apply { time = now }
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        val H = maxHeight; val big = H * .6f
        Bezel(Modifier.fillMaxSize())
        CornerBars(d.playing, Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 10.dp).width(60.dp).height(H * .22f))
        CornerBars(d.playing, Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 10.dp).width(60.dp).height(H * .22f), mirror = true)
        SidePanel(Icons.Default.Autorenew, {}, true, Modifier.align(Alignment.CenterStart))
        SidePanel(Icons.Default.Autorenew, {}, false, Modifier.align(Alignment.CenterEnd))
        Icon(Icons.Default.Settings, null, tint = Color(0xFF8A8A92), modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 14.dp).size(14.dp).clickable(onClick = onThemes))
        Row(Modifier.fillMaxSize().padding(horizontal = 40.dp).padding(top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AnalogSpeedo(d.speed, big)
                FlipDigits(d.speed.roundToInt(), 3, H * .13f)
                Column(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2A2A2E), Color(0xFF0C0C0E)))).clickable { d.resetTrip() }.padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmtTrip(d.tripSec), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
                    Text("TRIP", color = Color(0xFF8A8A92), fontSize = 8.sp)
                }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                HeaderPanel(Modifier.offset(y = (-10).dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
                        WeekStrip(cal)
                    }
                }
                if (classic) {
                    Text(d.navTitle.ifEmpty { "Tap to set destination" }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.clickable(onClick = onNav))
                    if (d.navText.isNotEmpty()) Text(d.navText, color = Color(0xFFD0D0D8), fontSize = 10.sp, maxLines = 1)
                    val ic = d.navIcon
                    if (d.navManeuver.isNotEmpty()) Icon(maneuverVector(d.navManeuver), null, tint = Color.White, modifier = Modifier.size(30.dp)) else if (ic != null) androidx.compose.foundation.Image(ic, null, Modifier.size(30.dp)) else Icon(Icons.Default.TurnRight, null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                RoadCar(d.speed, false, Modifier.fillMaxWidth().weight(1f).padding(bottom = 42.dp), skyline = false)
            }
            if (classic) Box(Modifier.weight(1f).padding(top = 6.dp), contentAlignment = Alignment.TopCenter) { AnalogClock(big, light = true) }
            else Box(Modifier.weight(1.15f).fillMaxHeight().padding(top = 34.dp, bottom = 44.dp)) { MapPanel(d, Modifier.fillMaxSize()); if (d.route == null) Box(Modifier.fillMaxSize().clickable(onClick = onNav)) }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Default.Apps, onApps); MediaBar(d, showTitle = false); IconBtn(Icons.Default.Repeat, {})
        }
    }
}

@Composable
fun SplitMapSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val now by rememberNow(); val cal = Calendar.getInstance().apply { time = now }
    Row(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2E2E31), Color(0xFF060607))))) {
        Column(Modifier.weight(.8f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Text("%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { IconBtn(Icons.Default.Settings, onThemes, 22) }
            }
            NavBlock(d, speedSize = 46, onClick = onNav)
            RoadCar(d.speed, false, Modifier.fillMaxWidth().weight(1f), skyline = true)
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                IconBtn(Icons.Default.MusicNote, { d.playPause() }); IconBtn(Icons.Default.Home, onApps); IconBtn(Icons.Default.StarBorder, onThemes)
            }
        }
        Box(Modifier.weight(1.2f).fillMaxHeight()) {
            MapPanel(d, Modifier.fillMaxSize())
            Icon(Icons.Default.Contrast, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp))
        }
    }
}


