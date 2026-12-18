package com.lexi.raf

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lexi.raf.ui.HomeScreen
import com.lexi.raf.ui.PermissionScreen
import com.lexi.raf.ui.RafTheme
import com.lexi.raf.update.Updater

class MainActivity : ComponentActivity() {
    private var hasAccess by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RafTheme {
                if (hasAccess) HomeScreen() else PermissionScreen(onGrant = ::openAccessSettings)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // İzin Ayarlar'dan verilip geri dönülünce ekran kendiliğinden değişir
        hasAccess = Environment.isExternalStorageManager()
        Updater.check()
    }

    private fun openAccessSettings() {
        val forApp = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
        try { startActivity(forApp) } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}
