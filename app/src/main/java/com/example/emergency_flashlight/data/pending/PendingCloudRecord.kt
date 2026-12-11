package com.example.emergency_flashlight.data.pending

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.emergency_flashlight.cloud.SensorPayload

// ЛР7: таблиця записів, які ще не були відправлені у Firebase.
@Entity(tableName = "pending_cloud_records")
data class PendingCloudRecord(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val deviceId: String,
    val timestamp: Long,
    val value: Float,
    val type: String,
    val x: Float,
    val y: Float,
    val z: Float,

    @ColumnInfo(defaultValue = "'Waiting'")
    val activityLabel: String = "Waiting",

    @ColumnInfo(defaultValue = "0")
    val activityConfidence: Float = 0f,

    @ColumnInfo(defaultValue = "0")
    val critical: Boolean = false,

    @ColumnInfo(defaultValue = "0")
    val lightOn: Boolean = false,

    @ColumnInfo(defaultValue = "'NONE'")
    val triggerSource: String = "NONE",

    @ColumnInfo(defaultValue = "''")
    val syncKey: String
) {

    // Перетворення локального запису на звіт для Firebase.
    fun toPayload() = SensorPayload(
        deviceId = deviceId,
        timestamp = timestamp,
        value = value,
        type = type,
        x = x,
        y = y,
        z = z,
        activityLabel = activityLabel,
        activityConfidence = activityConfidence,
        critical = critical,
        lightOn = lightOn,
        triggerSource = triggerSource,
        syncKey = syncKey
    )

    companion object {

        // Перетворення звіту на запис локальної БД.
        fun fromPayload(payload: SensorPayload) =
            PendingCloudRecord(
                deviceId = payload.deviceId,
                timestamp = payload.timestamp,
                value = payload.value,
                type = payload.type,
                x = payload.x,
                y = payload.y,
                z = payload.z,
                activityLabel = payload.activityLabel,
                activityConfidence = payload.activityConfidence,
                critical = payload.critical,
                lightOn = payload.lightOn,
                triggerSource = payload.triggerSource,
                syncKey = payload.syncKey
            )
    }
}