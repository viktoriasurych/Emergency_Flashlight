package com.example.emergency_flashlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

import java.util.Locale

import com.example.emergency_flashlight.ble.BleConnectionState
import com.example.emergency_flashlight.ble.BleDevice

import com.example.emergency_flashlight.cloud.CloudSyncState


@Composable
fun FlashlightScreen(
    x: Float,
    y: Float,
    z: Float,
    intensity: Float,
    threshold: Float,
    lightOn: Boolean,

    // ЛР6: поточний результат TensorFlow Lite.
    currentActivity: String,
    activityConfidence: Float,

    // ЛР3: поточний стан синхронізації з хмарою.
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
    onSendBleData: () -> Unit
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
        (intensity / threshold)
            .coerceIn(0f, 1f)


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
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = 28.dp,
                    bottom = 28.dp
                ),
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {

            // Назва
            Text(
                text = "Emergency Flashlight",
                color = white,
                fontSize = 28.sp,
                fontWeight =
                    FontWeight.SemiBold,
                textAlign =
                    TextAlign.Center
            )


            Spacer(
                modifier =
                    Modifier.height(8.dp)
            )


            // Підпис
            Text(
                text = "Shake-to-light",
                color = grayText,
                fontSize = 15.sp,
                textAlign =
                    TextAlign.Center
            )


            Spacer(
                modifier =
                    Modifier.height(26.dp)
            )


            // Велике коло ON / OFF
            Box(
                modifier =
                    Modifier.size(220.dp),
                contentAlignment =
                    Alignment.Center
            ) {

                // Яскравіше рожеве світіння,
                // тільки коли ON
                if (lightOn) {

                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .background(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                pinkSoft.copy(
                                                    alpha = 0.90f
                                                ),
                                                pink.copy(
                                                    alpha = 0.45f
                                                ),
                                                pink.copy(
                                                    alpha = 0.15f
                                                ),
                                                Color.Transparent
                                            )
                                    ),
                                shape =
                                    CircleShape
                            )
                    )


                    Box(
                        modifier = Modifier
                            .size(175.dp)
                            .background(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                pink.copy(
                                                    alpha = 0.40f
                                                ),
                                                Color.Transparent
                                            )
                                    ),
                                shape =
                                    CircleShape
                            )
                    )
                }


                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .clip(
                            CircleShape
                        )
                        .background(
                            Color(
                                0xFF5B575D
                            )
                        ),
                    contentAlignment =
                        Alignment.Center
                ) {

                    Text(
                        text =
                            if (lightOn) {
                                "ON"
                            } else {
                                "OFF"
                            },
                        color = white,
                        fontSize = 29.sp,
                        fontWeight =
                            FontWeight.SemiBold
                    )
                }
            }


            Spacer(
                modifier =
                    Modifier.height(24.dp)
            )


            // Відступ перед блоком
            // ручного керування.
            // ЛР4: ручне керування
            // виконавчим пристроєм.
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Row(
                    modifier =
                        Modifier.fillMaxWidth(),
                    verticalAlignment =
                        Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.SpaceBetween
                ) {

                    Column {

                        Text(
                            text =
                                "Manual Control",
                            color = white,
                            fontSize = 17.sp,
                            fontWeight =
                                FontWeight.Medium
                        )


                        Spacer(
                            modifier =
                                Modifier.height(6.dp)
                        )


                        // Поточний стан актуатора.
                        Text(
                            text =
                                if (lightOn) {
                                    "Actuator status: ON"
                                } else {
                                    "Actuator status: OFF"
                                },
                            color = grayText,
                            fontSize = 14.sp
                        )
                    }


                    // Ручне ввімкнення та
                    // вимкнення актуатора.
                    Switch(
                        checked =
                            lightOn,

                        onCheckedChange =
                            { enabled ->

                                if (enabled) {

                                    // Ручне ввімкнення.
                                    onManualLightOn()

                                } else {

                                    // Ручне вимкнення.
                                    onManualLightOff()
                                }
                            },

                        colors =
                            SwitchDefaults.colors(

                                // Увімкнений стан —
                                // рожевий.
                                checkedThumbColor =
                                    white,

                                checkedTrackColor =
                                    pink,

                                checkedBorderColor =
                                    pink,

                                // Вимкнений стан —
                                // сірий.
                                uncheckedThumbColor =
                                    grayText,

                                uncheckedTrackColor =
                                    Color(
                                        0xFF3C3940
                                    ),

                                uncheckedBorderColor =
                                    gray
                            )
                    )
                }
            }


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // ЛР5: перехід до екрана
            // аналітики, де відображається
            // історія значень із Room.
            Button(
                onClick =
                    onOpenAnalytics,
                modifier =
                    Modifier.fillMaxWidth(),
                colors =
                    ButtonDefaults
                        .buttonColors(
                            containerColor =
                                pink
                        )
            ) {

                Text(
                    text = "Analytics",
                    color = white
                )
            }


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // Блок X Y Z
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text =
                        "Accelerometer Data",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(18.dp)
                )


                Row(
                    modifier =
                        Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceEvenly
                ) {

                    AxisValue(
                        axis = "X",
                        value = x,
                        textColor = white,
                        secondaryText =
                            grayText
                    )


                    VerticalDivider()


                    AxisValue(
                        axis = "Y",
                        value = y,
                        textColor = white,
                        secondaryText =
                            grayText
                    )


                    VerticalDivider()


                    AxisValue(
                        axis = "Z",
                        value = z,
                        textColor = white,
                        secondaryText =
                            grayText
                    )
                }
            }


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // Блок інтенсивності
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text =
                        "Shake Intensity",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(16.dp)
                )


                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(
                            RoundedCornerShape(
                                20.dp
                            )
                        )
                        .background(
                            Color(
                                0xFF3C3940
                            )
                        )
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                progress
                            )
                            .fillMaxHeight()
                            .clip(
                                RoundedCornerShape(
                                    20.dp
                                )
                            )
                            .background(
                                Brush
                                    .horizontalGradient(
                                        colors =
                                            listOf(
                                                pinkSoft,
                                                pink
                                            )
                                    )
                            )
                    )
                }


                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )


                Text(
                    text =
                        String.format(
                            Locale.US,
                            "Current: %.1f",
                            intensity
                        ),
                    color = grayText,
                    fontSize = 14.sp
                )


                Spacer(
                    modifier =
                        Modifier.height(4.dp)
                )


                Text(
                    text =
                        String.format(
                            Locale.US,
                            "Threshold: %.1f",
                            threshold
                        ),
                    color = grayText,
                    fontSize = 14.sp
                )
            }


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // ЛР6:
            // Результат TensorFlow Lite
            // класифікації активності.
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "AI Insights",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(14.dp)
                )


                Text(
                    text =
                        "Current Activity",
                    color = grayText,
                    fontSize = 13.sp
                )


                Spacer(
                    modifier =
                        Modifier.height(5.dp)
                )


                Text(
                    text =
                        currentActivity,
                    color = pinkSoft,
                    fontSize = 22.sp,
                    fontWeight =
                        FontWeight.SemiBold
                )


                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )


                Text(
                    text =
                        String.format(
                            Locale.US,
                            "Confidence: %.1f%%",
                            activityConfidence *
                                    100f
                        ),
                    color = grayText,
                    fontSize = 14.sp
                )
            }


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // Блок статусу
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text = "Status",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(15.dp)
                )


                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    val statusColor =
                        if (lightOn) {
                            pink
                        } else {
                            gray
                        }


                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(
                                CircleShape
                            )
                            .background(
                                statusColor
                            )
                    )


                    Spacer(
                        modifier =
                            Modifier.width(17.dp)
                    )


                    Column {

                        Text(
                            text =
                                if (lightOn) {
                                    "Light On"
                                } else {
                                    "Light Off"
                                },
                            color = white,
                            fontSize = 19.sp,
                            fontWeight =
                                FontWeight.Medium
                        )


                        Spacer(
                            modifier =
                                Modifier.height(3.dp)
                        )


                        Text(
                            text =
                                if (lightOn) {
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


            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // ЛР3: блок стану
            // хмарної синхронізації.
            DarkCard(
                cardColor = cardColor,
                borderColor = cardBorder
            ) {

                Text(
                    text =
                        "Cloud synchronization",
                    color = white,
                    fontSize = 17.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )


                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    // Колір залежить від
                    // результату синхронізації.
                    val cloudColor =
                        when (
                            cloudSyncState
                        ) {

                            CloudSyncState.SUCCESS ->
                                Color(
                                    0xFF4CAF50
                                )

                            CloudSyncState.PENDING ->
                                Color(
                                    0xFFFFC107
                                )

                            CloudSyncState.ERROR ->
                                Color(
                                    0xFFF44336
                                )

                            CloudSyncState.SYNCING ->
                                Color(
                                    0xFF42A5F5
                                )

                            CloudSyncState.IDLE ->
                                gray
                        }


                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(
                                CircleShape
                            )
                            .background(
                                cloudColor
                            )
                    )


                    Spacer(
                        modifier =
                            Modifier.width(10.dp)
                    )


                    // Показує Waiting / Syncing /
                    // Synced / Pending / Error.
                    Text(
                        text =
                            cloudSyncState.label,
                        color = white,
                        fontSize = 15.sp
                    )
                }
            }


            // Відступ перед BLE-блоком
            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )


            // BLE-блок
            BleSection(
                state = bleState,
                devices = bleDevices,
                logs = bleLogs,
                lightOn = lightOn,
                onSearchDevices =
                    onSearchBleDevices,
                onConnect =
                    onConnectBleDevice,
                onDisconnect =
                    onDisconnectBle,
                onSendLightState =
                    onSendBleData
            )
        }
    }
}


@Composable
private fun DarkCard(
    cardColor: Color,
    borderColor: Color,
    content:
    @Composable ColumnScope.() -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    20.dp
                )
            )
            .background(
                cardColor
            )
            .border(
                width = 1.dp,
                color = borderColor,
                shape =
                    RoundedCornerShape(
                        20.dp
                    )
            )
            .padding(
                19.dp
            ),
        content = content
    )
}


@Composable
private fun AxisValue(
    axis: String,
    value: Float,
    textColor: Color,
    secondaryText: Color
) {

    Column(
        horizontalAlignment =
            Alignment.CenterHorizontally,
        modifier =
            Modifier.width(72.dp)
    ) {

        Text(
            text = axis,
            color = secondaryText,
            fontSize = 14.sp
        )


        Spacer(
            modifier =
                Modifier.height(5.dp)
        )


        Text(
            text =
                String.format(
                    Locale.US,
                    "%.2f",
                    value
                ),
            color = textColor,
            fontSize = 20.sp,
            fontWeight =
                FontWeight.Medium
        )
    }
}


@Composable
private fun VerticalDivider() {

    Box(
        modifier = Modifier
            .width(1.dp)
            .height(52.dp)
            .background(
                Color(
                    0xFF48454A
                )
            )
    )
}