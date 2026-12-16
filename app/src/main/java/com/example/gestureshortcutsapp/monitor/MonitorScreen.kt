package com.example.gestureshortcutsapp.monitor

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gestureshortcutsapp.repository.SensorRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonitorScreen(vm: MonitorViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            if (event is MonitorEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    MonitorContent(state = state, onAction = vm::onAction)
}

@Composable
fun MonitorContent(state: MonitorState, onAction: (MonitorAction) -> Unit) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Шапка та індикатор хмари
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Smart Gesture Dashboard", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                SyncBadge(state.syncStatus)
            }
        }

        // БЛОК 1: Сенсор та фільтр шумів (Л.Р. 1 + Л.Р. 7)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Сенсор (Фільтр шумів LPF)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = state.isNoiseFilterEnabled,
                            onCheckedChange = { onAction(MonitorAction.ToggleNoiseFilterClick(it)) }
                        )
                    }
                    Text(
                        text = "X: ${"%.2f".format(state.x)} | Y: ${"%.2f".format(state.y)} | Z: ${"%.2f".format(state.z)} м/с²",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    )
                    Text(
                        text = state.currentGesture.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.currentGesture != GestureType.IDLE) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // БЛОК 2: AI Insights - прогноз нейромережі TensorFlow Lite (Л.Р. 6)
        item {
            val confidencePct = (state.aiConfidence * 100).toInt()
            val isAnomaly = state.aiClassLabel == "ANOMALY_SHAKE"
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isAnomaly) Color(0xFF4A1818) else MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI Insights (TensorFlow Lite)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        if (state.isHighFreqDbMode) {
                            Text(
                                text = "DB: 100ms (Turbo)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF81C784)
                            )
                        }
                    }

                    Text(
                        text = "Current Activity: ${state.aiClassLabel} ($confidencePct%)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    LinearProgressIndicator(
                        progress = { state.aiConfidence.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
            }
        }

        // БЛОК 3: Налаштовуваний Smart-сценарій користувача (Л.Р. 7)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart-сценарій (Custom Rule)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "Якщо |X| > ${"%.1f".format(state.customXThreshold)} м/с² -> Вібрація + BLE",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = state.isCustomRuleEnabled,
                            onCheckedChange = { onAction(MonitorAction.ToggleCustomRuleClick(it)) }
                        )
                    }

                    Slider(
                        value = state.customXThreshold,
                        onValueChange = { onAction(MonitorAction.UpdateCustomThreshold(it)) },
                        valueRange = 5.0f..18.0f,
                        enabled = state.isCustomRuleEnabled
                    )
                }
            }
        }

        // БЛОК 4: Manual Control та Актуатори (Л.Р. 4)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Керування актуаторами (Manual Control)", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Авторежим тривоги", fontSize = 14.sp)
                        Switch(
                            checked = state.isAutoControlEnabled,
                            onCheckedChange = { onAction(MonitorAction.ToggleAutoModeClick(it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Прожектор (Ліхтарик)", fontSize = 14.sp)
                        Switch(
                            checked = state.isFlashlightOn,
                            onCheckedChange = { onAction(MonitorAction.ToggleFlashlightClick(it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAction(MonitorAction.TestAlarmClick) },
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Тест вібрації", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onAction(MonitorAction.ForceSyncClick) },
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Відправити в хмару", fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(if (state.remoteRelayOn) Color(0xFF00E5FF) else Color.Gray, CircleShape)
                            )
                            Text(
                                text = "Хмарне реле: ${if (state.remoteRelayOn) "ON" else "OFF"}",
                                fontSize = 13.sp
                            )
                        }
                        TextButton(
                            onClick = { onAction(MonitorAction.PollRemoteCommandClick) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Опитати", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // БЛОК 5: Останні 5 записів із БД Room у реальному часі (Л.Р. 5 + Л.Р. 7)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Останні 5 записів із БД Room (Live)", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    if (state.recentRecords.isEmpty()) {
                        Text("Записів у базі даних поки немає...", fontSize = 12.sp, color = Color.Gray)
                    } else {
                        state.recentRecords.forEach { rec: SensorRecord ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${timeFormat.format(Date(rec.timestamp))} | ${rec.gestureType}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${"%.1f".format(rec.sensorValue)} м/с² • ${if (rec.synced) "Cloud" else "Local"}",
                                    fontSize = 11.sp,
                                    color = if (rec.actionTriggered) Color(0xFFE53935) else Color.Gray,
                                    fontWeight = if (rec.actionTriggered) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // БЛОК 6: Bluetooth BLE Хаб (Л.Р. 2)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("IoT Хаб (BLE Mock)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        if (state.bleState == BleState.CONNECTED) {
                            OutlinedButton(
                                onClick = { onAction(MonitorAction.DisconnectBleClick) },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Відключити", fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = { onAction(MonitorAction.ScanBleClick) },
                                enabled = state.bleState != BleState.SCANNING,
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(if (state.bleState == BleState.SCANNING) "Пошук..." else "Знайти хаб", fontSize = 12.sp)
                            }
                        }
                    }

                    if (state.bleState == BleState.CONNECTED) {
                        Text("Підключено: ${state.connectedDevice}", color = Color(0xFF4CAF50), fontSize = 13.sp)
                    } else if (state.foundDevices.isNotEmpty()) {
                        state.foundDevices.forEach { device ->
                            OutlinedButton(
                                onClick = { onAction(MonitorAction.ConnectDeviceClick(device)) },
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            ) {
                                Text("Підключитися до $device", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // БЛОК 7: Системний термінал
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text("System & Actuator Terminal:", color = Color.Green, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                state.terminalLogs.forEach { log ->
                    Text("> $log", color = Color.LightGray, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun SyncBadge(status: SyncStatus) {
    val (color, text) = when (status) {
        SyncStatus.IDLE -> Color.Gray to "Очікування"
        SyncStatus.SYNCING -> Color(0xFFFFA000) to "Синхронізація..."
        SyncStatus.SUCCESS -> Color(0xFF4CAF50) to "Хмара OK"
        SyncStatus.ERROR -> Color(0xFFF44336) to "Offline (Pending)"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}