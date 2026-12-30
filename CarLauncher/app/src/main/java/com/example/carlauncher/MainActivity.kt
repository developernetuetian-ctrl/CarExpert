package com.example.carlauncher

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    private lateinit var data: CarData
    private val perm = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { data.start() }

    private val audioPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) data.startLocal() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        data = CarData(this)
        data.requestAudioPerm = { audioPerm.launch(data.audioPermission()) }
        val need = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CALENDAR).filter { checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) perm.launch(need.toTypedArray())
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        setContent {
            var theme by remember { mutableStateOf(Themes.firstOrNull { it.id == prefs.getString("theme", null) } ?: Themes[0]) }
            LauncherScreen(theme, data) { theme = it; prefs.edit().putString("theme", it.id).apply() }
        }
    }
    override fun onStart() { super.onStart(); data.start() }
    override fun onStop() { super.onStop(); data.stop() }
}

