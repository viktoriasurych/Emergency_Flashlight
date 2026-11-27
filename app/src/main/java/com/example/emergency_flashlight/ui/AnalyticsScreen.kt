package com.example.emergency_flashlight.ui

import android.graphics.Color as AndroidColor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

import com.example.emergency_flashlight.data.local.SensorRecord

import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IAxisValueFormatter

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun AnalyticsScreen(
    records: List<SensorRecord>,
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {

    val background =
        Color(0xFF27262A)

    val cardColor =
        Color(0xFF1E1D22)

    val white =
        Color(0xFFF5F2F4)

    val grayText =
        Color(0xFFAEAAB1)

    val pink =
        Color(0xFFCC5C88)


    // ЛР5: Для LineChart використовуємо часовий ряд значень акселерометра.
    // Події MANUAL та FIREBASE також зберігаються у Room, але не створюють окремих точок графіка.
    val sensorRecords =
        records.filter { record ->

            record.triggerSource == "NONE" ||
                    record.triggerSource == "SENSOR" ||
                    record.triggerSource == "SENSOR_ON" ||
                    record.triggerSource == "SENSOR_OFF"
        }


    // ЛР5: Окремо отримуємо останні події керування ктуатором для відображення під графіком.
    val actuatorEvents =
        records
            .filter { record ->

                record.triggerSource != "NONE"
            }
            .takeLast(5)
            .reversed()


    // Формат часу для осі X та списку подій.
    val timeFormatter =
        remember {

            SimpleDateFormat(
                "HH:mm:ss",
                Locale.getDefault()
            )
        }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {

        Row(
            modifier =
                Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.SpaceBetween,

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Column {

                Text(
                    text = "Analytics",
                    color = white,
                    fontSize = 28.sp,
                    fontWeight =
                        FontWeight.SemiBold
                )


                Spacer(
                    modifier =
                        Modifier.height(4.dp)
                )


                Text(
                    text =
                        "Sensor activity history",
                    color = grayText,
                    fontSize = 14.sp
                )
            }


            TextButton(
                onClick = onBack
            ) {

                Text(
                    text = "Back",
                    color = pink
                )
            }
        }


        Spacer(
            modifier =
                Modifier.height(20.dp)
        )


        Text(
            text =
                "Last ${sensorRecords.size} sensor records",
            color = grayText,
            fontSize = 14.sp
        )


        Spacer(
            modifier =
                Modifier.height(10.dp)
        )


        // Якщо сенсорних даних немає, показуємо порожній стан.
        if (sensorRecords.isEmpty()) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(cardColor)
                    .padding(24.dp),

                verticalArrangement =
                    Arrangement.Center,

                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {

                Text(
                    text =
                        "No sensor data yet",
                    color = white,
                    fontSize = 18.sp,
                    fontWeight =
                        FontWeight.Medium
                )


                Spacer(
                    modifier =
                        Modifier.height(6.dp)
                )


                Text(
                    text =
                        "Move or shake the phone to create new records.",
                    color = grayText,
                    fontSize = 14.sp
                )
            }

        } else {

            // ЛР5: MPAndroidChart LineChart всередині Compose.
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),

                factory = { context ->

                    LineChart(context).apply {

                        // Прибираємо стандартний напис Description.
                        description.isEnabled =
                            false

                        // Легенда нам не потрібна,
                        // оскільки графік має одну серію.
                        legend.isEnabled =
                            false

                        // Використовуємо тільки ліву вісь Y.
                        axisRight.isEnabled =
                            false

                        // Інтенсивність не може бути нижче 0.
                        axisLeft.axisMinimum =
                            0f


                        // MPAndroidChart 4.x:
                        // властивості замість старих set... методів.
                        isTouchEnabled =
                            false

                        isScaleEnabled =
                            false

                        isPinchZoomEnabled =
                            false

                        isDragEnabled =
                            false


                        // Вісь часу внизу.
                        xAxis.position =
                            XAxis.XAxisPosition.BOTTOM

                        xAxis.granularity =
                            1f

                        xAxis.textColor =
                            AndroidColor.LTGRAY

                        axisLeft.textColor =
                            AndroidColor.LTGRAY

                        xAxis.gridColor =
                            AndroidColor.DKGRAY

                        axisLeft.gridColor =
                            AndroidColor.DKGRAY

                        xAxis.isAvoidFirstLastClippingEnabled =
                            true


                        // Текст, якщо графік не має даних.
                        noDataText =
                            "No sensor data yet"
                    }
                },


                // Цей блок виконується знову, коли Room повертає новий records.
                update = { chart ->

                    // X = порядковий номер запису.
                    // Y = інтенсивність сенсора.
                    val entries =
                        sensorRecords.mapIndexed {
                                index,
                                record ->

                            Entry(
                                index.toFloat(),
                                record.sensorValue
                            )
                        }


                    // Для кожної X-точки зберігаємо її реальний час.
                    val labels =
                        sensorRecords.map {
                                record ->

                            timeFormatter.format(
                                Date(
                                    record.timestamp
                                )
                            )
                        }


                    // Одна лінія інтенсивності.
                    val dataSet =
                        LineDataSet(
                            entries,
                            "Sensor intensity"
                        ).apply {

                            color =
                                AndroidColor.rgb(
                                    204,
                                    92,
                                    136
                                )

                            lineWidth =
                                2f

                            mode =
                                LineDataSet.Mode.LINEAR

                            // Не малюємо кружечки
                            // біля кожної точки.
                            isDrawCirclesEnabled =
                                false

                            // Не виводимо числове значення
                            // над кожною точкою.
                            isDrawValuesEnabled =
                                false
                        }


                    // Перетворюємо 0,1,2... на реальний час HH:mm:ss.
                    chart.xAxis.valueFormatter =
                        IAxisValueFormatter {
                                value,
                                _ ->

                            labels.getOrNull(
                                value.toInt()
                            ) ?: ""
                        }


                    // На осі X достатньо приблизно 5–6 часових підписів.
                    chart.xAxis.labelCount =
                        minOf(
                            6,
                            sensorRecords.size
                        )


                    // Передаємо нові дані графіку.
                    chart.data =
                        LineData(
                            dataSet
                        )


                    // MPAndroidChart 4.x: цей виклик сам перераховує осі та перемальовує графік.
                    chart.notifyDataSetChanged()
                }
            )
        }


        Spacer(
            modifier =
                Modifier.height(20.dp)
        )


        // ЛР5: Події актуатора також збережені в Room і відображаються окремою історією.
        Text(
            text =
                "Recent actuator events",
            color = white,
            fontSize = 17.sp,
            fontWeight =
                FontWeight.Medium
        )


        Spacer(
            modifier =
                Modifier.height(8.dp)
        )


        if (actuatorEvents.isEmpty()) {

            Text(
                text =
                    "No actuator events",
                color = grayText,
                fontSize = 14.sp
            )

        } else {

            actuatorEvents.forEach { record ->

                Row(
                    modifier =
                        Modifier.fillMaxWidth(),

                    horizontalArrangement =
                        Arrangement.SpaceBetween
                ) {

                    Text(
                        text =
                            record.triggerSource,
                        color = white,
                        fontSize = 13.sp
                    )


                    Text(
                        text =
                            timeFormatter.format(
                                Date(
                                    record.timestamp
                                )
                            ),
                        color = grayText,
                        fontSize = 13.sp
                    )
                }


                Spacer(
                    modifier =
                        Modifier.height(5.dp)
                )
            }
        }


        Spacer(
            modifier =
                Modifier.height(20.dp)
        )


        // ЛР5: Повністю очищаємо історію Room.
        Button(
            onClick =
                onClearHistory,

            modifier =
                Modifier.fillMaxWidth(),

            colors =
                ButtonDefaults.buttonColors(
                    containerColor = pink
                )
        ) {

            Text(
                text =
                    "Clear history",
                color = white
            )
        }
    }
}