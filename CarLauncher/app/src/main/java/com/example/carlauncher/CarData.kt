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
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlin.math.roundToInt

/** Live vehicle/phone state shared by every skin. Speed/position come only from GPS; all controls act on the phone. */
tailrec fun Context.findActivity(): android.app.Activity? = when (this) { is android.app.Activity -> this; is android.content.ContextWrapper -> baseContext.findActivity(); else -> null }

class Step(val text: String, val maneuver: String, val meters: Int, val endLat: Double, val endLng: Double)
class GeoPt(val latitude: Double, val longitude: Double)
class RouteState(val points: List<GeoPt>, val steps: List<Step>, val totalM: Int, val totalSec: Int, val destName: String)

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
    var vol by mutableFloatStateOf(0f)          // media volume 0..1
    var brightness by mutableFloatStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(0.5f))
    var torchOn by mutableStateOf(false)
    var sats by mutableIntStateOf(0)
    private val slots = mutableStateMapOf<String, String>()
    fun slotOf(key: String, def: String): String = slots[key] ?: prefs.getString("slot.$key", def) ?: def
    fun setSlot(key: String, id: String) { slots[key] = id; prefs.edit().putString("slot.$key", id).apply() }
    fun resetSlots(keys: List<String>) { keys.forEach { slots.remove(it) }; prefs.edit().apply { keys.forEach { remove("slot.$it") } }.apply() }
    val volPct get() = (vol * 100).roundToInt()
    val brightPct get() = (brightness * 100).roundToInt()
    /** One system volume step up/down; the system volume slider is shown. */
    fun volStep(delta: Float) {
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (delta > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        vol = volume()
    }
    /** Pops up the system volume slider. */
    fun showVolumeUi() {
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        vol = volume()
    }
    fun brightStep(delta: Float) {
        brightness = (brightness + delta).coerceIn(0.05f, 1f)
        ctx.findActivity()?.let { a -> a.window.attributes = a.window.attributes.also { it.screenBrightness = brightness } }
    }
    fun toggleTorch() {
        runCatching {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            cm.setTorchMode(id, !torchOn); torchOn = !torchOn
        }.onFailure { android.widget.Toast.makeText(ctx, "Flashlight unavailable", android.widget.Toast.LENGTH_SHORT).show() }
    }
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
        if (live && now - lastFix > 3000) { live = false; lastLoc = null }
        if (!live) speed = 0f   // no GPS fix -> no speed (never fake it)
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
        vol = volume()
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
        if (lp != null && controller?.playbackState?.state != PlaybackState.STATE_PLAYING) {
            title = localTitle; artist = localArtist; art = null
            playing = runCatching { lp?.isPlaying == true }.getOrDefault(false)
        }
        if (route == null) {
            val n = NotifListener.navInfo()
            navTitle = n?.title.orEmpty(); navText = n?.text.orEmpty(); navSub = n?.sub.orEmpty()
            navIcon = n?.icon?.asImageBitmap(); navManeuver = ""
        }
    }

    private val extState get() = controller?.playbackState?.state
    private val extPlaying get() = extState == PlaybackState.STATE_PLAYING
    private val extActive get() = extPlaying || extState == PlaybackState.STATE_PAUSED

    fun playPause() {
        val c = controller
        when {
            lp != null && !extPlaying -> toggleLocal()
            c != null && extPlaying -> c.transportControls.pause()
            c != null && extState == PlaybackState.STATE_PAUSED -> c.transportControls.play()
            c == null && am.isMusicActive -> key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            else -> startLocal()
        }
    }
    fun next() {
        val c = controller
        when {
            lp != null && !extPlaying -> stepLocal(1)
            c != null && extActive -> c.transportControls.skipToNext()
            c == null && am.isMusicActive -> key(KeyEvent.KEYCODE_MEDIA_NEXT)
            else -> startLocal()
        }
    }
    fun prev() {
        val c = controller
        when {
            lp != null && !extPlaying -> stepLocal(-1)
            c != null && extActive -> c.transportControls.skipToPrevious()
            c == null && am.isMusicActive -> key(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            else -> startLocal()
        }
    }

    // ---------------- built-in player for audio files on the device ----------------
    private class LocalTrack(val uri: android.net.Uri, val title: String, val artist: String)
    private var lp: android.media.MediaPlayer? = null
    private var lpList: List<LocalTrack> = emptyList()
    private var lpIdx = 0
    private var localTitle = ""
    private var localArtist = ""
    /** Set by the activity; asks the user for permission to read audio files. */
    var requestAudioPerm: (() -> Unit)? = null

    fun audioPermission() = if (android.os.Build.VERSION.SDK_INT >= 33) "android.permission.READ_MEDIA_AUDIO" else android.Manifest.permission.READ_EXTERNAL_STORAGE
    private fun hasAudioPerm() = ctx.checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED
    private fun toast(m: String) = android.widget.Toast.makeText(ctx, m, android.widget.Toast.LENGTH_SHORT).show()

    private fun scanAudio(musicOnly: Boolean): List<LocalTrack> = runCatching {
        val out = ArrayList<LocalTrack>()
        val col = android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val c = ctx.contentResolver.query(col, arrayOf(android.provider.MediaStore.Audio.Media._ID, android.provider.MediaStore.Audio.Media.TITLE, android.provider.MediaStore.Audio.Media.ARTIST),
            if (musicOnly) "${android.provider.MediaStore.Audio.Media.IS_MUSIC}!=0" else null, null, "${android.provider.MediaStore.Audio.Media.TITLE} COLLATE NOCASE")
        c?.use { while (it.moveToNext()) out += LocalTrack(android.content.ContentUris.withAppendedId(col, it.getLong(0)), it.getString(1).orEmpty(), it.getString(2).orEmpty().let { a -> if (a == "<unknown>") "" else a }) }
        out
    }.getOrDefault(emptyList())

    fun startLocal() {
        if (!hasAudioPerm()) { requestAudioPerm?.invoke(); return }
        if (lpList.isEmpty()) lpList = scanAudio(true).ifEmpty { scanAudio(false) }
        if (lpList.isEmpty()) { toast("No audio files found on this device"); return }
        playLocal(lpIdx.coerceIn(0, lpList.lastIndex))
    }

    private fun playLocal(i: Int) {
        val t = lpList[i]; lpIdx = i
        runCatching {
            lp?.release(); lp = null
            lp = android.media.MediaPlayer().apply {
                setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(ctx, t.uri)
                setOnCompletionListener { stepLocal(1) }
                setOnErrorListener { _, _, _ -> playing = false; true }
                prepare(); start()
            }
            localTitle = t.title; localArtist = t.artist
            title = t.title; artist = t.artist; art = null; playing = true
        }.onFailure { toast("Can't play ${t.title}") }
    }

    private fun stepLocal(dir: Int) { if (lpList.isNotEmpty()) playLocal((lpIdx + dir + lpList.size) % lpList.size) }

    private fun toggleLocal() {
        runCatching { lp?.let { if (it.isPlaying) it.pause() else it.start() }; playing = lp?.isPlaying == true }
    }

    private fun key(code: Int) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }


    // ---------------- in-app navigation (OpenRouteService) ----------------
    private fun orsType(t: Int) = when (t) {
        0 -> "turn-left"; 1 -> "turn-right"; 2 -> "turn-sharp-left"; 3 -> "turn-sharp-right"
        4 -> "turn-slight-left"; 5 -> "turn-slight-right"; 7, 8 -> "roundabout-right"; 9 -> "uturn-left"
        10 -> "destination"; 12 -> "keep-left"; 13 -> "keep-right"; else -> "straight"
    }

    private fun orsGet(url: String): org.json.JSONObject {
        val cn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        cn.connectTimeout = 8000; cn.readTimeout = 8000
        return org.json.JSONObject(cn.inputStream.bufferedReader().readText())
    }

    fun startRoute(dest: String, toLat: Double? = null, toLng: Double? = null) {
        val key = BuildConfig.ORS_KEY
        if (key.isEmpty()) { routeError = "Add ORS_API_KEY to local.properties"; return }
        routing = true; routeError = ""
        val oLat = lat; val oLng = lng
        Thread {
            try {
                var dLat = toLat; var dLng = toLng; var name = dest
                if (dLat == null || dLng == null) {
                    val g = orsGet("https://api.openrouteservice.org/geocode/search?api_key=$key&size=1&focus.point.lat=$oLat&focus.point.lon=$oLng&text=" + java.net.URLEncoder.encode(dest, "UTF-8"))
                    val f = g.optJSONArray("features")?.optJSONObject(0)
                    if (f == null) { routeError = "Destination not found"; routing = false; return@Thread }
                    val c = f.getJSONObject("geometry").getJSONArray("coordinates")
                    dLng = c.getDouble(0); dLat = c.getDouble(1)
                    name = f.getJSONObject("properties").optString("label", dest).substringBefore(",")
                }
                val cn = java.net.URL("https://api.openrouteservice.org/v2/directions/driving-car").openConnection() as java.net.HttpURLConnection
                cn.requestMethod = "POST"; cn.doOutput = true; cn.connectTimeout = 10000; cn.readTimeout = 10000
                cn.setRequestProperty("Authorization", key); cn.setRequestProperty("Content-Type", "application/json")
                cn.outputStream.use { it.write("""{"coordinates":[[$oLng,$oLat],[$dLng,$dLat]]}""".toByteArray()) }
                val txt = (if (cn.responseCode in 200..299) cn.inputStream else cn.errorStream).bufferedReader().readText()
                val j = org.json.JSONObject(txt)
                if (!j.has("routes")) {
                    val e = j.opt("error"); routeError = (if (e is org.json.JSONObject) e.optString("message") else e?.toString()).orEmpty().ifEmpty { "Routing failed" }
                    routing = false; return@Thread
                }
                val r = j.getJSONArray("routes").getJSONObject(0)
                val pts = decodePoly(r.getString("geometry"))
                val sum = r.getJSONObject("summary")
                val arr = r.getJSONArray("segments").getJSONObject(0).getJSONArray("steps")
                val steps = ArrayList<Step>()
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i); val wp = s.getJSONArray("way_points")
                    val e = pts[wp.getInt(1).coerceIn(0, pts.lastIndex)]
                    steps += Step(s.optString("instruction"), orsType(s.optInt("type")), s.getDouble("distance").toInt(), e.latitude, e.longitude)
                }
                destLat = dLat!!; destLng = dLng!!
                simIdx = 0; offCount = 0; stepIdx = 0
                route = RouteState(pts, steps, sum.getDouble("distance").toInt(), sum.getDouble("duration").toInt(), name)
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

    private fun decodePoly(enc: String): List<GeoPt> {
        val out = ArrayList<GeoPt>(); var i = 0; var la = 0; var lo = 0
        while (i < enc.length) {
            var sh = 0; var res = 0; var b: Int
            do { b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5 } while (b >= 32)
            la += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            sh = 0; res = 0
            do { b = enc[i++].code - 63; res = res or ((b and 31) shl sh); sh += 5 } while (b >= 32)
            lo += if (res and 1 != 0) (res shr 1).inv() else res shr 1
            out += GeoPt(la / 1e5, lo / 1e5)
        }
        return out
    }

    fun resetTrip() { tripKm = 0f; tripSec = 0 }

    override fun onLocationChanged(loc: Location) {
        live = true; lastFix = System.currentTimeMillis()
        val prev = lastLoc
        val ms = when {
            loc.hasSpeed() -> loc.speed
            prev != null && loc.time > prev.time -> prev.distanceTo(loc) / ((loc.time - prev.time) / 1000f)
            else -> 0f
        }
        speed = if (ms < 0.5f) 0f else ms * 3.6f   // GPS speed (m/s -> km/h), ignore standstill jitter
        altitude = loc.altitude.toFloat()
        sats = loc.extras?.getInt("satellites", 0) ?: 0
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
