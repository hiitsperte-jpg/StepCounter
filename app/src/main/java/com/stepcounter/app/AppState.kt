package com.stepcounter.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class StepAppState(
    private val context: Context,
    val scope: CoroutineScope
) : SensorEventListener {

    private val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)

    // Sensor values
    var sensorAvailable: Boolean by mutableStateOf(false)
        private set
    var stepsToday: Long by mutableStateOf(0L)
        private set
    var unlogged: Long by mutableStateOf(0L)
        private set
    var lastSyncText: String by mutableStateOf("never")
        private set

    // Health Connect
    var hcState: String by mutableStateOf("loading")   // loading | unavailable | update | no_permission | connected | error
        private set

    var showAddDialog: Boolean by mutableStateOf(false)
    var toastText: String by mutableStateOf("")
        private set

    private var sensorManager: SensorManager? = null
    private var baseline: Long = prefs.getLong("baseline", -1L)
    private var lastWrite: Long = prefs.getLong("last_write", 0L)
    private var dayStamp: String = prefs.getString("day", "") ?: ""

    var crashLogText: String by mutableStateOf("")
    var hcDiag: String by mutableStateOf("")
        private set

    init {
        try {
        stepsToday = prefs.getLong("today", 0L)
        unlogged = prefs.getLong("unlogged", 0L)
        rollDayIfNeeded()
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor != null) {
            sensorAvailable = true
            sensorManager = sm
        }
        refreshHcState()
        lastSyncText = stampText(lastWrite)
        crashLogText = CrashLog.read(context)
        } catch (e: Exception) {
            crashLogText = "startup issue: " + e
        }
    }

    fun startListening() {
        val s = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        sensorManager?.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun stopListening() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val v = event.values.firstOrNull()?.toLong() ?: return
        onSensorValue(v)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun onSensorValue(v: Long) {
        synchronized(this) {
            if (baseline < 0) {
                // First reading since install: the counter is cumulative since boot,
                // and steps before now belong to other apps. Start from here.
                baseline = v
                saveAll()
                return
            }
            val delta = v - baseline
            if (delta < 0) {
                // Reboot resets the counter. Old steps were already logged.
                baseline = v
                saveAll()
                return
            }
            if (delta == 0L) return
            baseline = v
            rollDayIfNeeded()
            unlogged += delta
            stepsToday += delta
            saveAll()
            if (unlogged >= 200) scope.launch { syncNow() }
        }
    }

    private fun rollDayIfNeeded() {
        val today = LocalDate.now(ZoneId.systemDefault()).toString()
        if (dayStamp != today) {
            dayStamp = today
            stepsToday = 0L
        }
    }

    private fun saveAll() {
        prefs.edit()
            .putLong("baseline", baseline)
            .putLong("last_write", lastWrite)
            .putString("day", dayStamp)
            .putLong("today", stepsToday)
            .putLong("unlogged", unlogged)
            .apply()
    }

    private fun stampText(millis: Long): String {
        if (millis <= 0L) return "never"
        return java.time.Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }

    fun refreshHcState() {
        scope.launch {
            try {
            when (Health.sdkStatus(context)) {
                Health.STATUS_UNAVAILABLE -> { hcState = "unavailable"; return@launch }
                Health.STATUS_NEEDS_PROVIDER_UPDATE -> { hcState = "update"; return@launch }
            }
            try {
                val granted = Health.granted(context)
                hcDiag = "perms " + granted.size + ": " + granted.joinToString(",")
                hcState = if (Health.writePermission in granted) "connected" else "no_permission"
            } catch (e: Exception) {
                hcDiag = "check failed: " + e.javaClass.simpleName + ": " + (e.message ?: "")
                hcState = "error"
            }
            } catch (e: Exception) {
                hcDiag = "check crashed: " + e.javaClass.simpleName + ": " + (e.message ?: "")
                hcState = "error"
            }
        }
    }

    fun onPermissionsGranted(granted: Set<String>) {
        hcDiag = "returned " + granted.size + ": " + granted.joinToString(",")
        hcState = if (Health.writePermission in granted) "connected" else "no_permission"
        refreshHcState()
        scope.launch { syncNow() }
    }

    fun syncNow(onDone: (String) -> Unit = { toastText = it }) {
        scope.launch {
            try {
            if (Health.sdkStatus(context) != Health.STATUS_AVAILABLE) {
                onDone("Health Connect not available"); return@launch
            }
            if (hcState != "connected") {
                onDone("Connect Health Connect first"); return@launch
            }
            val count: Long
            synchronized(this@StepAppState) {
                count = unlogged
                if (count <= 0L) { onDone("Nothing new to sync"); return@launch }
                unlogged = 0L
            }
            val now = System.currentTimeMillis()
            val start = if (lastWrite > 0L) lastWrite else now - 60_000L
            try {
                Health.insertSteps(context, count, Instant.ofEpochMilli(start), Instant.ofEpochMilli(now))
                lastWrite = now
                saveAll()
                lastSyncText = stampText(now)
                onDone("Synced $count steps")
            } catch (e: Exception) {
                synchronized(this@StepAppState) { unlogged += count }
                saveAll()
                onDone("Sync failed, steps kept for retry")
            }
            } catch (e: Exception) {
                onDone("Sync crashed: " + e.javaClass.simpleName)
            }
        }
    }

    fun manualAdd(countText: String, onDone: (String) -> Unit = { toastText = it }) {
        val n = countText.trim().toLongOrNull() ?: 0L
        if (n <= 0L || n > 200_000L) { onDone("Enter a number between 1 and 200000"); return }
        scope.launch {
            if (Health.sdkStatus(context) != Health.STATUS_AVAILABLE || hcState != "connected") {
                onDone("Connect Health Connect first"); return@launch
            }
            val now = System.currentTimeMillis()
            try {
                Health.insertSteps(context, n, Instant.ofEpochMilli(now - 3_600_000L), Instant.ofEpochMilli(now))
                stepsToday += n
                lastSyncText = stampText(now)
                onDone("Logged $n steps")
            } catch (e: Exception) {
                onDone("Log failed: ${e.javaClass.simpleName}")
            }
        }
    }

    fun show(toast: String) { toastText = toast }
}
