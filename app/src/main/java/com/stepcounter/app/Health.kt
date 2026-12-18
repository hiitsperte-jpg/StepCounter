package com.stepcounter.app

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import java.time.Instant

object Health {

    const val STATUS_UNAVAILABLE = 0
    const val STATUS_NEEDS_PROVIDER_UPDATE = 1
    const val STATUS_AVAILABLE = 2

    fun sdkStatus(context: Context): Int {
        val s = HealthConnectClient.getSdkStatus(context)
        return when (s) {
            HealthConnectClient.SDK_AVAILABLE -> STATUS_AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> STATUS_NEEDS_PROVIDER_UPDATE
            else -> STATUS_UNAVAILABLE
        }
    }

    val readPermission: String get() = HealthPermission.getReadPermission(StepsRecord::class)
    val writePermission: String get() = HealthPermission.getWritePermission(StepsRecord::class)

    suspend fun granted(context: Context): Set<String> {
        val client = HealthConnectClient.getOrCreate(context)
        return client.permissionController.getGrantedPermissions()
    }

    suspend fun insertSteps(context: Context, count: Long, start: Instant, end: Instant) {
        val client = HealthConnectClient.getOrCreate(context)
        client.insertRecords(listOf(StepsRecord(startTime = start, startZoneOffset = null, endTime = end, endZoneOffset = null, count = count, metadata = Metadata.manualEntry())))
    }
}
