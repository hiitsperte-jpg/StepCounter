package com.stepcounter.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MainActivity : AppCompatActivity() {

    private lateinit var app: StepAppState
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        CrashLog.install(this)
        super.onCreate(savedInstanceState)
        app = StepAppState(applicationContext, scope)

        setContent {
            AppTheme {
                val hcLauncher = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract()
                ) { granted -> app.onPermissionsGranted(granted) }
                val actRecLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { _ -> app.startListening() }

                LaunchedEffect(Unit) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.ACTIVITY_RECOGNITION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) app.startListening()
                    else actRecLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }

                AppUi(app, requestHc = {
                    hcLauncher.launch(setOf(Health.readPermission, Health.writePermission))
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        app.refreshHcState()
        app.startListening()
    }

    override fun onPause() {
        super.onPause()
        app.stopListening()
        app.syncNow()
    }
}
