package com.example.emergency_flashlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emergency_flashlight.ble.BleConnectionState
import com.example.emergency_flashlight.ble.BleDevice


// BLE-блок інтерфейсу.
@Composable
fun BleSection(
    state: BleConnectionState,          // Поточний стан BLE.
    devices: List<BleDevice>,           // Список знайдених пристроїв.
    logs: List<String>,                 // Повідомлення для Terminal.
    lightOn: Boolean,                   // Поточний стан ліхтарика.
    onSearchDevices: () -> Unit,        // Дія кнопки пошуку.
    onConnect: () -> Unit,              // Дія кнопки Connect.
    onDisconnect: () -> Unit,           // Дія кнопки Disconnect.
    onSendLightState: () -> Unit        // Відправлення LIGHT_ON / LIGHT_OFF.
) {

    val cardColor = Color(0xFF1E1D22)
    val cardBorder = Color(0xFF444147)
    val white = Color(0xFFF5F2F4)
    val grayText = Color(0xFFAEAAB1)
    val pink = Color(0xFFCC5C88)
    val terminalColor = Color(0xFF161519)

    // Вважаємо пристрій підключеним також під час передачі даних.
    val isConnected =
        state == BleConnectionState.CONNECTED ||
                state == BleConnectionState.TRANSFERRING


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .border(
                width = 1.dp,
                color = cardBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(19.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "BLE Smart Hub",
                color = white,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )


            // Показує поточний стан BLE.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            if (isConnected) {
                                pink
                            } else {
                                Color(0xFF77747A)
                            }
                        )
                )

                Spacer(
                    modifier = Modifier.size(7.dp)
                )

                Text(
                    text = state.label,
                    color = grayText,
                    fontSize = 13.sp
                )
            }
        }


        Spacer(
            modifier = Modifier.height(18.dp)
        )


        // Запускає пошук BLE-пристроїв.
        Button(
            onClick = onSearchDevices,

            // Під час пошуку або підключення кнопку натиснути не можна.
            enabled =
                state != BleConnectionState.SCANNING &&
                        state != BleConnectionState.CONNECTING,

            modifier = Modifier.fillMaxWidth(),

            colors = ButtonDefaults.buttonColors(
                containerColor = pink
            )
        ) {

            // Під час сканування показується індикатор завантаження.
            if (state == BleConnectionState.SCANNING) {

                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = white
                )

                Spacer(
                    modifier = Modifier.size(10.dp)
                )
            }

            Text(
                text =
                    if (state == BleConnectionState.SCANNING) {
                        "Searching..."
                    } else {
                        "Search Devices"
                    }
            )
        }


        // Список показується тільки якщо знайдено хоча б один пристрій.
        if (devices.isNotEmpty()) {

            Spacer(
                modifier = Modifier.height(18.dp)
            )

            Text(
                text = "Found devices",
                color = grayText,
                fontSize = 13.sp
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )


            // Показуємо кожен знайдений пристрій.
            devices.forEach { device ->

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF29272D))
                        .padding(14.dp),

                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            text = device.name,
                            color = white,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(
                            modifier = Modifier.height(3.dp)
                        )

                        Text(
                            text = device.address,
                            color = grayText,
                            fontSize = 11.sp
                        )
                    }


                    // Якщо ще не підключені — показуємо кнопку Connect.
                    if (!isConnected) {

                        Button(
                            onClick = {
                                onConnect()
                            },

                            enabled =
                                state != BleConnectionState.CONNECTING,

                            colors = ButtonDefaults.buttonColors(
                                containerColor = pink
                            )
                        ) {

                            Text(
                                if (state == BleConnectionState.CONNECTING) {
                                    "Connecting..."
                                } else {
                                    "Connect"
                                }
                            )
                        }

                    } else {

                        Text(
                            text = "Connected",
                            color = pink,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }


        // Після підключення показуються кнопки передачі та відключення.
        if (state == BleConnectionState.CONNECTED) {

            Spacer(
                modifier = Modifier.height(16.dp)
            )


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Відправляє поточний стан ліхтарика через BLE.
                Button(
                    onClick = onSendLightState,

                    enabled =
                        state == BleConnectionState.CONNECTED,

                    modifier = Modifier.weight(1f),

                    colors = ButtonDefaults.buttonColors(
                        containerColor = pink
                    )
                ) {

                    Text(
                        text =
                            if (lightOn) {
                                "Send LIGHT_ON"
                            } else {
                                "Send LIGHT_OFF"
                            }
                    )
                }


                // Розриває BLE-з'єднання.
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Disconnect",
                        color = white
                    )
                }
            }
        }


        Spacer(
            modifier = Modifier.height(20.dp)
        )


        Text(
            text = "Terminal",
            color = white,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )


        Spacer(
            modifier = Modifier.height(8.dp)
        )


        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(terminalColor)
                .padding(12.dp)
        ) {

            // Якщо логів ще немає — показуємо початкове повідомлення.
            if (logs.isEmpty()) {

                Text(
                    text = "> No BLE events yet",
                    color = grayText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )

            } else {

                // У Terminal показуються останні 6 повідомлень.
                logs
                    .takeLast(6)
                    .forEach { log ->

                        Text(
                            text = "> $log",
                            color = grayText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        Spacer(
                            modifier = Modifier.height(4.dp)
                        )
                    }
            }
        }
    }
}