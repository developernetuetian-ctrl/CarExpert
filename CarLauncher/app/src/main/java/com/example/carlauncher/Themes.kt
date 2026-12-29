package com.example.carlauncher

import androidx.compose.ui.graphics.Color

enum class Layout { DUAL_GAUGE, SINGLE_GAUGE, TILES, MEDIA, SHOWROOM, TUNNEL, ROADMAP, SPLITMAP, CLASSIC, HOME, ATTO, BYD, BYD2, TESLA }
val Layout.isSkin get() = this == Layout.HOME || this == Layout.ATTO || this == Layout.BYD || this == Layout.BYD2 || this == Layout.TESLA || this == Layout.SHOWROOM || this == Layout.TUNNEL || this == Layout.ROADMAP || this == Layout.SPLITMAP || this == Layout.CLASSIC
enum class GaugeStyle { ARC, NEEDLE, SEGMENTS }

/** One entry per visual theme; modelled on the theme families seen in CarWebGuru's theme thumbnails. */
data class CarTheme(
    val id: String, val name: String, val layout: Layout, val gauge: GaugeStyle,
    val bgTop: Color, val bgBottom: Color, val panel: Color,
    val accent: Color, val accent2: Color, val text: Color, val subText: Color,
)

fun skin(id:String,n:String,l:Layout)=CarTheme(id,n,l,GaugeStyle.NEEDLE,Color(0xFF3A3A3E),Color(0xFF020203),Color(0xFF17171A),Color(0xFFFFA000),Color(0xFFE53935),Color.White,Color(0xFF8A8A90))
val Themes = listOf(
    skin("tesla","Tesla",Layout.TESLA), skin("home","Home Dashboard",Layout.HOME), skin("atto","Atto Dash",Layout.ATTO), skin("byd","BYD DiLink",Layout.BYD), skin("byd2","BYD DiLink 3.0",Layout.BYD2),
    skin("showroom","Showroom",Layout.SHOWROOM), skin("tunnel","Tunnel",Layout.TUNNEL), skin("roadmap","Roadmap",Layout.ROADMAP),
    skin("splitmap","Split Map",Layout.SPLITMAP), skin("classic","Classic Dash",Layout.CLASSIC),
)




