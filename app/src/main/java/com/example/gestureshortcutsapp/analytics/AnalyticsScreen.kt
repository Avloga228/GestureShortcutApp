package com.example.gestureshortcutsapp.analytics

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gestureshortcutsapp.repository.SensorRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsScreen(vm: AnalyticsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is AnalyticsEvent.ShowToast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    AnalyticsContent(state = state, onAction = vm::onAction)
}

@Composable
fun AnalyticsContent(state: AnalyticsState, onAction: (AnalyticsAction) -> Unit) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Аналітика та Історія (Room DB)",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Картки зведеної статистики
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    title = "Макс. |a|",
                    value = "%.1f м/с²".format(state.maxAcceleration),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Актуатори",
                    value = "${state.triggeredCount} разів",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "В черзі",
                    value = "${state.unsyncedCount} шт.",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Лінійний графік (LineChart) останніх 50 вимірів
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Динаміка прискорення (останні 50)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Поріг: 17.5", fontSize = 12.sp, color = Color(0xFFEF5350))
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    SensorLineChart(
                        records = state.records,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )

                    if (state.records.size >= 2) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(timeFormat.format(Date(state.records.first().timestamp)), fontSize = 11.sp, color = Color.Gray)
                            Text("Час (вісь X)", fontSize = 11.sp, color = Color.Gray)
                            Text(timeFormat.format(Date(state.records.last().timestamp)), fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }

        // Керування локальною базою
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAction(AnalyticsAction.SyncPendingClick) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Синхронізувати (${state.unsyncedCount})", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { onAction(AnalyticsAction.ClearHistoryClick) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Очистити БД", fontSize = 13.sp)
                }
            }
        }

        item {
            Text("Останні записи в SQLite:", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        // Журнал записів у зворотному порядку (найновіші зверху)
        items(state.records.reversed().take(15), key = { it.id }) { record ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (record.actionTriggered) Color(0xFF3E1F1F) else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${record.gestureType} (${"%.2f".format(record.sensorValue)} м/с²)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Час: ${timeFormat.format(Date(record.timestamp))} | Актуатор: ${if (record.actionTriggered) "ТАК" else "Ні"}",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                    Text(
                        text = if (record.synced) "Cloud OK" else "Local",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (record.synced) Color(0xFF66BB6A) else Color(0xFFFFA726)
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 11.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SensorLineChart(records: List<SensorRecord>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color(0xFF141414), shape = RoundedCornerShape(8.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (records.size < 2) {
            Text("Покрутіть пристрій в емуляторі для збору точок...", color = Color.Gray, fontSize = 13.sp)
            return@Box
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val maxY = 20f // Максимальна шкала 20 м/с^2

            // Горизонтальні лінії сітки (5, 10, 15 м/с^2)
            listOf(5f, 10f, 15f).forEach { gridVal ->
                val yPos = height - (gridVal / maxY) * height
                drawLine(
                    color = Color.DarkGray.copy(alpha = 0.5f),
                    start = Offset(0f, yPos),
                    end = Offset(width, yPos),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Червона лінія критичного порогу тривоги (12.5 м/с^2)
            val thresholdY = height - (17.5f / maxY) * height
            drawLine(
                color = Color(0xFFEF5350).copy(alpha = 0.7f),
                start = Offset(0f, thresholdY),
                end = Offset(width, thresholdY),
                strokeWidth = 1.5.dp.toPx()
            )

            // Побудова кривої прискорення
            val stepX = width / (records.size - 1).coerceAtLeast(1)
            val path = Path()

            records.forEachIndexed { index, record ->
                val x = index * stepX
                val clampedVal = record.sensorValue.coerceIn(0f, maxY)
                val y = height - (clampedVal / maxY) * height

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = Color(0xFF29B6F6),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Точки на графіку (червоні - якщо спрацював актуатор)
            records.forEachIndexed { index, record ->
                val x = index * stepX
                val clampedVal = record.sensorValue.coerceIn(0f, maxY)
                val y = height - (clampedVal / maxY) * height

                drawCircle(
                    color = if (record.actionTriggered) Color(0xFFEF5350) else Color(0xFF81D4FA),
                    radius = if (record.actionTriggered) 4.5.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}