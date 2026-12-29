package com.example.carlauncher

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.sin

/** Live vehicle/phone state shared by every skin. Falls back to a demo drive when there is no GPS fix. */
class Step(val text: String, val maneuver: String, val meters: Int, val endLat: Double, val endLng: Double)
class RouteState(val points: List<com.google.android.gms.maps.model.LatLng>, val steps: List<Step>, val totalM: Int, val totalSec: Int, val destName: String)

class CarData(private val ctx: Context) : LocationListener, SensorEventListener {
    var speed by mutableFloatStateOf(0f)        // km/h
    var heading by mutableFloatStateOf(0f)      // degrees, 0 = north
    var altitude by mutableFloatStateOf(0f)     // metres
    var tripKm by mutableFloatStateOf(0f)
    var tripSec by mutableIntStateOf(0)
    var battery by mutableFloatStateOf(0f)      // 0..1
    var batteryTemp by mutableFloatStateOf(0f)  // C
    var ram by mutableFloatStateOf(0f)          // 0..1 used
    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var playing by mutableStateOf(false)
    var mediaAccess by mutableStateOf(false)
    var navTitle by mutableStateOf("")
    var navText by mutableStateOf("")
    var navSub by mutableStateOf("")
    var navIcon by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    var lat by mutableDoubleStateOf(37.7749)
    var lng by mutableDoubleStateOf(-122.4194)
    var course by mutableFloatStateOf(0f)
    val navActive get() = navTitle.isNotEmpty() || navText.isNotEmpty()
    var live by mutableStateOf(false)
    var useMph by mutableStateOf(false)
    var tempL by mutableFloatStateOf(24.5f)
    var tempR by mutableFloatStateOf(24.5f)
    var fanLevel by mutableIntStateOf(0)       // 0 off .. 3
    var ventTop by mutableStateOf(false)
    var defFront by mutableStateOf(false)
    var defRear by mutableStateOf(false)
    var driveMode by mutableIntStateOf(1)      // 0 eco, 1 normal, 2 sport
    var locked by mutableStateOf(true)
    val battPct get() = (battery * 100).toInt()
    fun setVolume(frac: Float) { val mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); am.setStreamVolume(AudioManager.STREAM_MUSIC, (frac * mx).toInt().coerceIn(0, mx), 0) }
    fun volume(): Float = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    var route by mutableStateOf<RouteState?>(null)
    var stepIdx by mutableIntStateOf(0)
    var distToNext by mutableIntStateOf(0)
    var remainingM by mutableIntStateOf(0)
    var etaSec by mutableIntStateOf(0)
    var navManeuver by mutableStateOf("")
    var routing by mutableStateOf(false)
    var routeError by mutableStateOf("")
    private var simIdx = 0
    private var offCount = 0
    private var destLat = 0.0
    private var destLng = 0.0
    private var hasLoc = false
    private val prefs = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    var carName by mutableStateOf(prefs.getString("carName", "Wagon R") ?: "Wagon R")
    var oilKm by mutableFloatStateOf(prefs.getFloat("oilKm", 0f))
    var tempC by mutableStateOf<Int?>(null)
    var wifiOn by mutableStateOf(false)
    var btOn by mutableStateOf(false)
    var eventTitle by mutableStateOf("")
    var art by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    private var weatherAt = 0L
    fun renameCar(n: String) { carName = n; prefs.edit().putString("carName", n).apply() }
    fun resetOil() { oilKm = 0f; prefs.edit().putFloat("oilKm", 0f).apply() }

    private var controller: MediaController? = null
    private var lastLoc: Location? = null
    private var lastFix = 0L
    private var demoT = 0f
    private var ticks = 0
    private val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun hasLocation() = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        stop()
        if (hasLocation()) {
            runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this) }
            runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }
                .getOrNull()?.let { lat = it.latitude; lng = it.longitude; hasLoc = true }
        }
        sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        prefs.edit().putFloat("oilKm", oilKm).apply()
        runCatching { lm.removeUpdates(this) }
        sm.unregisterListener(this)
    }

    /** Called every 100 ms. */
    fun tick() {
        val now = System.currentTimeMillis()
        if (live && now - lastFix > 5000) live = false
        if (!live) {
            demoT += 0.03f
            speed = (62f + 45f * sin(demoT) + 10f * sin(demoT * 3.1f)).coerceAtLeast(0f)
            tripKm += speed / 36000f
        }
        if (route != null) updateNav()
        if (++ticks % 10 == 0) {
            if (speed > 1f) tripSec++
            refreshSystem(); refreshMedia()
        }
        if (ticks % 600 == 0) { prefs.edit().putFloat("oilKm", oilKm).apply(); refreshCalendar() }
        if (hasLoc && now - weatherAt > 15 * 60_000L) { weatherAt = now; fetchWeather() }
    }

    private fun fetchWeather() {
        val la = lat; val lo = lng
        Thread {
            runCatching {
                val u = java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m".format(java.util.Locale.US, la, lo))
                val cn = u.openConnection() as java.net.HttpURLConnection
                cn.connectTimeout = 6000; cn.readTimeout = 6000
                val j = org.json.JSONObject(cn.inputStream.bufferedReader().readText())
                tempC = Math.round(j.getJSONObject("current").getDouble("temperature_2m")).toInt()
            }
        }.start()
    }

    private fun refreshCalendar() {
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val now = System.currentTimeMillis(); val end = now + 24 * 3600_000L
            val cur = android.provider.CalendarContract.Instances.query(ctx.contentResolver, arrayOf(android.provider.CalendarContract.Instances.TITLE), now, end)
            eventTitle = if (cur.moveToFirst()) cur.getString(0).orEmpty() else ""
            cur.close()
        }
    }

    private fun refreshSystem() {
        runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            wifiOn = cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
            btOn = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter?.isEnabled == true
        }
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (i != null) {
            battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).toFloat()
            batteryTemp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        }
        val mi = ActivityManager.MemoryInfo()
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        ram = 1f - mi.availMem.toFloat() / mi.totalMem
    }

    private fun refreshMedia() {
        try {
            val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val list = msm.getActiveSessions(ComponentName(ctx, NotifListener::class.java))
            val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
            controller = c
            title = c?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            artist = c?.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            playing = c?.playbackState?.state == PlaybackState.STATE_PLAYING
            art = (c?.metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: c?.metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap()
            mediaAccess = true
        } catch (e: SecurityException) {
            mediaAccess = false; controller = null; playing = am.isMusicActive
        }
        if (route == null) {
            val n = NotifListener.navInfo()
            navTitle = n?.title.orEmpty(); navText = n?.text.orEmpty(); navSub = n?.sub.orEmpty()
            navIcon = n?.icon?.asImageBitmap(); navManeuver = ""
        }
    }

    fun playPause() = controller?.transportControls?.let { if (playing) it.pause() else it.play() } ?: key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next() = controller?.transportControls?.skipToNext() ?: key(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun prev() = controller?.transportControls?.skipToPrevious() ?: key(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    private fun key(code: Int) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }


    // ---------------- in-app navigation (Google Directions API) ----------------
    fun startRoute(dest: String, toLat: Double? = null, toLng: Double? = null) {
        if (BuildConfig.DIRECTIONS_KEY.isEmpty()) { routeError = "Add MAPS_API_KEY to local.properties"; return }
        routing = true; routeError = ""
        val oLat = lat; val oLng = lng
        Thread {
            try {
                val q = if (toLat != null && toLng != null) "$toLat,$toLng" else java.net.URLEncoder.encode(dest, "UTF-8")
                val u = java.net.URL("https://maps.googleapis.com/maps/api/directions/json?origin=$oLat,$oLng&destination=$q&mode=driving&key=${BuildConfig.DIRECTIONS_KEY}")
                val cn = u.openConnection() as java.net.HttpURLConnection
                cn.connectTimeout = 8000; cn.readTimeout = 8000
                val j = org.json.JSONObject(cn.inputStream.bufferedReader().readText())
                val status = j.optString("status")
                if (status != "OK") { routeError = j.optString("error_message").ifEmpty { status }; routing = false; return@Thread }
                val leg = j.getJSONArray("routes").getJSONObject(0).getJSONArray("legs").getJSONObject(0)
                val steps = ArrayList<Step>(); val pts = ArrayList<com.google.android.gms.maps.model.LatLng>()
                val arr = leg.getJSONArray("steps")
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i); val e = s.getJSONObject("end_location")
                    steps += Step(android.text.Html.fromHtml(s.optString("html_instructions"), android.text.Html.FROM_HTML_MODE_COMPACT).toString().trim(),
                        s.optString("maneuver"), s.getJSONObject("distance").getInt("value"), e.getDouble("lat"), e.getDouble("lng"))
                    pts += decodePoly(s.getJSONObject("polyline").getString("points"))
                }
                val end = leg.getJSONObject("end_location")
                destLat = end.getDouble("lat"); destLng = end.getDouble("lng")
                simIdx = 0; offCount = 0; stepIdx = 0
                route = RouteState(pts, steps, leg.getJSONObject("distance").getInt("value"), leg.getJSONObject("duration").getInt("value"),
                    leg.optString("end_address").substringBefore(",").ifEmpty { dest })
            } catch (e: Exception) { routeError = e.message ?: "Routing failed" }
            routing = false
        }.start()
    }

    fun stopRoute() { route = null; navTitle = ""; navText = ""; navSub = ""; navManeuver = ""; offCount = 0 }

    private fun dist(aLat: Double, aLng: Double, bLat: Double, bLng: Double): Float {
        val r = FloatArray(1); Location.distanceBetween(aLat, aLng, bLat, bLng, r); return r[0]
    }

    private fun updateNav() {
        val r = route ?: return
        if (!live) simulate(r)
        if (stepIdx > r.steps.lastIndex) stepIdx = r.steps.lastIndex
        val s = r.steps[stepIdx]
        distToNext = dist(lat, lng, s.endLat, s.endLng).toInt()
        if (distToNext < 25 && stepIdx < r.steps.lastIndex) stepIdx++
        val cur = r.steps[stepIdx]
        var rest = 0; for (i in stepIdx + 1..r.steps.lastIndex) rest += r.steps[i].meters
        remainingM = distToNext + rest
        etaSec = if (r.totalM > 0) (r.totalSec.toLong() * remainingM / r.totalM).toInt() else 0
        if (stepIdx == r.steps.lastIndex && distToNext < 30) { stopRoute(); navTitle = "You have arrived"; return }
        // maneuver shown is the one at the END of the current step = the next step's maneuver
        val next = r.steps.getOrNull(stepIdx + 1)
        navManeuver = next?.maneuver.orEmpty().ifEmpty { if (stepIdx == r.steps.lastIndex) "destination" else "straight" }
        navTitle = (next?.text ?: "Arrive at ${r.destName}")
        navText = "in " + fmtDist(distToNext)
        navSub = "${(etaSec + 59) / 60} min · ${fmtDist(remainingM)}"
        navIcon = null
        if (ticks % 10 == 0 && live) {
            var best = Float.MAX_VALUE
            for (p in r.points) { val d = dist(lat, lng, p.latitude, p.longitude); if (d < best) best = d }
            if (best > 80f) { if (++offCount >= 5) { offCount = 0; startRoute(r.destName, destLat, destLng) } } else offCount = 0
        }
    }

    private fun simulate(r: RouteState) {
        val pts = r.points
        var move = speed / 3.6f * 0.1f
        while (move > 0f && simIdx < pts.size - 1) {
            val b = pts[simIdx + 1]; val d = dist(lat, lng, b.latitude, b.longitude)
            val br = FloatArray(2); Location.distanceBetween(lat, lng, b.latitude, b.longitude, br)
            if (d <= move) { lat = b.latitude; lng = b.longitude; move -= d; simIdx++ }
            else { val f = move / d; lat += (b.latitude - lat) * f; lng += (b.longitude - lng) * f; move = 0f }
            val res = FloatArray(3); Location.distanceBetween(lat, lng, b.latitude, b.longitude, res)
            if (res[0] > 0.5f) course = (res[1] + 360f) % 360f
        }
    }

    private fun decodePoly(enc: String): List<com.google.android.gms.maps.model.LatLng> {
        val out = ArrayList<com.google.android.gms.maps.model.LatLng>(); var i = 0; var la = 0; var lo = 0
        while (i < enc.length) {
            var sh = 0; var res = 0; var b: Int
            do { b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5 } while (b >= 32)
            la += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            sh = 0; res = 0
            do { b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5 } while (b >= 32)
            lo += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            out += com.google.android.gms.maps.model.LatLng(la / 1e5, lo / 1e5)
        }
        return out
    }

    fun resetTrip() { tripKm = 0f; tripSec = 0 }

    override fun onLocationChanged(loc: Location) {
        live = true; lastFix = System.currentTimeMillis()
        speed = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
        altitude = loc.altitude.toFloat()
        lat = loc.latitude; lng = loc.longitude; hasLoc = true
        if (loc.hasBearing() && speed > 2f) course = loc.bearing
        lastLoc?.let { if (speed > 1f) { val dk = it.distanceTo(loc) / 1000f; tripKm += dk; oilKm += dk } }
        lastLoc = loc
    }
    @Deprecated("legacy") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}

    private val rot = FloatArray(9); private val ori = FloatArray(3)
    override fun onSensorChanged(e: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(rot, e.values)
        SensorManager.getOrientation(rot, ori)
        val az = ((Math.toDegrees(ori[0].toDouble()) + 360) % 360).toFloat()
        var d = az - heading; if (d > 180) d -= 360; if (d < -180) d += 360
        heading = (heading + d * 0.2f + 360) % 360
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}

fun fmtDist(m: Int) = if (m >= 1000) "%.1f km".format(m / 1000f) else "${(m / 10) * 10} m"
