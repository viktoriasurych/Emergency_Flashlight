
package com.example.emergency_flashlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.emergency_flashlight.ble.BleConnectionState
import com.example.emergency_flashlight.ble.BleDevice
import com.example.emergency_flashlight.cloud.CloudSyncState
import com.example.emergency_flashlight.data.local.SensorRecord

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun FlashlightScreen(
    x: Float,
    y: Float,
    z: Float,
    intensity: Float,
    threshold: Float,
    lightOn: Boolean,

    // ЛР6: результат TensorFlow Lite.
    currentActivity: String,
    activityConfidence: Float,

    // ЛР3: стан хмарної синхронізації.
    cloudSyncState: CloudSyncState,

    bleState: BleConnectionState,
    bleDevices: List<BleDevice>,
    bleLogs: List<String>,

    // ЛР4: ручне керування актуатором.
    onManualLightOn: () -> Unit,
    onManualLightOff: () -> Unit,

    // ЛР5: перехід до екрана аналітики.
    onOpenAnalytics: () -> Unit,

    onSearchBleDevices: () -> Unit,
    onConnectBleDevice: () -> Unit,
    onDisconnectBle: () -> Unit,
    onSendBleData: () -> Unit,

    // ЛР7: Dashboard та користувацькі сценарії.
    recentRecords: List<SensorRecord> = emptyList(),
    pendingCloudCount: Int = 0,
    smartRuleEnabled: Boolean = false,
    smartRuleThreshold: Float = 10f,
    onSmartRuleEnabledChange: (Boolean) -> Unit = {},
    onSmartRuleThresholdChange: (Float) -> Unit = {},
    systemCritical: Boolean = false,
    storageError: String? = null
) {

    val backgroundTop = Color(0xFF3D3A3F)
    val backgroundBottom = Color(0xFF27262A)

    val cardColor = Color(0xFF1E1D22)
    val cardBorder = Color(0xFF444147)

    val white = Color(0xFFF5F2F4)
    val grayText = Color(0xFFAEAAB1)
    val gray = Color(0xFF77747A)

    val pink = Color(0xFFCC5C88)
    val pinkSoft = Color(0xFFE98EB0)

    val progress =
        (intensity / threshold).coerceIn(0f, 1f)


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundTop,
                        backgroundBottom
                    )
                )
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = 28.dp,
                    bottom = 28.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // 1. Назва та підпис.

            Text(
                text = "Emergency Flashlight",
                color = white,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Shake-to-light",
                color = grayText,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))


            // 2. Велике коло ON / OFF.

            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {

                // Рожеве світіння в активному стані.
                if (lightOn) {

                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        pinkSoft.copy(alpha = 0.90f),
                                        pink.copy(alpha = 0.45f),
                                        pink.copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Box(
                        modifier = Modifier
                            .size(175.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        pink.copy(alpha = 0.40f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF5B575D)),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = if (lightOn) "ON" else "OFF",
                        color = white,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))


            // 3. Accelerometer Data.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Accelerometer Data",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {

                    AxisValue(
                        axis = "X",
                        value = x,
                        textColor = white,
                        secondaryText = grayText
                    )

                    VerticalDivider()

                    AxisValue(
                        axis = "Y",
                        value = y,
                        textColor = white,
                        secondaryText = grayText
                    )

                    VerticalDivider()

                    AxisValue(
                        axis = "Z",
                        value = z,
                        textColor = white,
                        secondaryText = grayText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 4. Shake Intensity.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Shake Intensity",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF3C3940))
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        pinkSoft,
                                        pink
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = String.format(
                        Locale.US,
                        "Current: %.1f",
                        intensity
                    ),
                    color = grayText,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = String.format(
                        Locale.US,
                        "Threshold: %.1f",
                        threshold
                    ),
                    color = grayText,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 5. ЛР5: кнопка Analytics.

            Button(
                onClick = onOpenAnalytics,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = pink
                )
            ) {

                Text(
                    text = "Analytics",
                    color = white
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 6. ЛР4: Manual Control.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Column {

                        Text(
                            text = "Manual Control",
                            color = white,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (lightOn) {
                                "Actuator status: ON"
                            } else {
                                "Actuator status: OFF"
                            },
                            color = grayText,
                            fontSize = 14.sp
                        )
                    }

                    Switch(
                        checked = lightOn,
                        onCheckedChange = { enabled ->

                            if (enabled) {
                                onManualLightOn()
                            } else {
                                onManualLightOff()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = white,
                            checkedTrackColor = pink,
                            checkedBorderColor = pink,

                            uncheckedThumbColor = grayText,
                            uncheckedTrackColor = Color(0xFF3C3940),
                            uncheckedBorderColor = gray
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 7. ЛР7: Smart Scenario.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = "Smart Scenario",
                        color = white,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Switch(
                        checked = smartRuleEnabled,
                        onCheckedChange = onSmartRuleEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = white,
                            checkedTrackColor = pink,
                            checkedBorderColor = pink,

                            uncheckedThumbColor = grayText,
                            uncheckedTrackColor = Color(0xFF3C3940),
                            uncheckedBorderColor = gray
                        )
                    )
                }

                Text(
                    text = "If X > ${smartRuleThreshold.toInt()}, trigger vibration",
                    color = grayText,
                    fontSize = 14.sp
                )

                // Налаштування порогу спрацювання.
                Slider(
                    value = smartRuleThreshold,
                    onValueChange = onSmartRuleThresholdChange,
                    valueRange = 1f..20f,
                    steps = 18,
                    enabled = smartRuleEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = pinkSoft,
                        activeTrackColor = pink,
                        inactiveTrackColor = gray
                    )
                )

                Text(
                    text = if (smartRuleEnabled) {
                        "Rule enabled"
                    } else {
                        "Rule disabled"
                    },
                    color = if (smartRuleEnabled) {
                        pinkSoft
                    } else {
                        grayText
                    },
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 8. ЛР6: AI Insights.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "AI Insights",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Current Activity",
                    color = grayText,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = currentActivity,
                    color = pinkSoft,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = String.format(
                        Locale.US,
                        "Confidence: %.1f%%",
                        activityConfidence * 100f
                    ),
                    color = grayText,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ЛР7: поточний стан системи.
                Text(
                    text = if (systemCritical) {
                        "System state: Critical"
                    } else {
                        "System state: Normal"
                    },
                    color = if (systemCritical) {
                        Color(0xFFFF7373)
                    } else {
                        grayText
                    },
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 9. ЛР3: Cloud synchronization.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Cloud synchronization",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    val cloudColor = when (cloudSyncState) {

                        CloudSyncState.SUCCESS ->
                            Color(0xFF4CAF50)

                        CloudSyncState.PENDING ->
                            Color(0xFFFFC107)

                        CloudSyncState.ERROR ->
                            Color(0xFFF44336)

                        CloudSyncState.SYNCING ->
                            Color(0xFF42A5F5)

                        CloudSyncState.IDLE ->
                            gray
                    }

                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(cloudColor)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = cloudSyncState.label,
                        color = white,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ЛР7: кількість невідправлених записів.
                Text(
                    text = "Pending records: $pendingCloudCount",
                    color = grayText,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 10. ЛР7: Recent Records.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Recent Records",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Відображення останніх п'яти записів.
                val latest = recentRecords
                    .sortedWith(
                        compareByDescending<SensorRecord> {
                            it.timestamp
                        }.thenByDescending {
                            it.id
                        }
                    )
                    .take(5)

                val timeFormatter =
                    SimpleDateFormat(
                        "HH:mm:ss",
                        Locale.getDefault()
                    )

                // Повідомлення про помилку локальної БД.
                storageError?.let {

                    Text(
                        text = it,
                        color = Color(0xFFFF7373),
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (latest.isEmpty()) {

                    Text(
                        text = "No records yet",
                        color = grayText,
                        fontSize = 14.sp
                    )

                } else {

                    latest.forEach { record ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    text = timeFormatter.format(
                                        Date(record.timestamp)
                                    ),
                                    color = white,
                                    fontSize = 14.sp
                                )

                                Text(
                                    text = if (
                                        record.triggerSource == "NONE"
                                    ) {
                                        "Sensor reading"
                                    } else {
                                        record.triggerSource
                                    },
                                    color = grayText,
                                    fontSize = 12.sp
                                )

                                Text(
                                    text = record.activityLabel +
                                            if (record.critical) {
                                                " • Critical"
                                            } else {
                                                " • Normal"
                                            },
                                    color = grayText,
                                    fontSize = 12.sp
                                )
                            }

                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.2f",
                                    record.sensorValue
                                ),
                                color = pinkSoft,
                                fontSize = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))


            // 11. ЛР2: BLE Smart.

            BleSection(
                state = bleState,
                devices = bleDevices,
                logs = bleLogs,
                lightOn = lightOn,
                onSearchDevices = onSearchBleDevices,
                onConnect = onConnectBleDevice,
                onDisconnect = onDisconnectBle,
                onSendLightState = onSendBleData
            )

            Spacer(modifier = Modifier.height(14.dp))


            // 12. Status.

            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Status",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(15.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    val statusColor =
                        if (lightOn) pink else gray

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )

                    Spacer(modifier = Modifier.width(17.dp))

                    Column {

                        Text(
                            text = if (lightOn) {
                                "Light On"
                            } else {
                                "Light Off"
                            },
                            color = white,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = if (lightOn) {
                                "Actuator is active"
                            } else {
                                "Shake your phone to activate"
                            },
                            color = grayText,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}


// Загальний стиль інформаційних блоків.
@Composable
private fun DarkCard(
    cardColor: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(19.dp),
        content = content
    )
}


// Відображення значення окремої осі акселерометра.
@Composable
private fun AxisValue(
    axis: String,
    value: Float,
    textColor: Color,
    secondaryText: Color
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp)
    ) {

        Text(
            text = axis,
            color = secondaryText,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = String.format(
                Locale.US,
                "%.2f",
                value
            ),
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}


// Вертикальний роздільник між осями.
@Composable
private fun VerticalDivider() {

    Box(
        modifier = Modifier
            .width(1.dp)
            .height(52.dp)
            .background(Color(0xFF48454A))
    )
}
