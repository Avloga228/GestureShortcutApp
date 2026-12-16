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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun MonitorScreen(vm: MonitorViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is MonitorEvent.ShowToast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    MonitorContent(state = state, onAction = vm::onAction)
}

@Composable
fun MonitorContent(state: MonitorState, onAction: (MonitorAction) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Заголовок та індикатор хмари
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App Gesture Shortcuts",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Cloud", fontSize = 12.sp, color = Color.Gray)
                    val statusColor = when (state.syncStatus) {
                        SyncStatus.IDLE -> Color.Gray
                        SyncStatus.SYNCING -> Color(0xFFFFA000)
                        SyncStatus.SUCCESS -> Color(0xFF4CAF50)
                        SyncStatus.ERROR -> Color(0xFFE53935)
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
            }
        }

        // БЛОК 1: Сенсор та жести (Л.Р. 1 + Л.Р. 3)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.currentGesture != GestureType.IDLE) Color(0xFF1E4620)
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Жест: ${state.currentGesture.title}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Координати: X:%.1f | Y:%.1f | Z:%.1f м/с²".format(state.x, state.y, state.z),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onAction(MonitorAction.ForceSyncClick) },
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        Text("Відправити дані в хмару", fontSize = 13.sp)
                    }
                }
            }
        }

        // БЛОК 1.5: AI Insights - прогноз нейромережі TensorFlow Lite (Л.Р. 6)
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

        // БЛОК 2: Manual Control та Cloud-to-Device (Л.Р. 4)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Manual Control та Актуатори (Л.Р. 4)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )

                    // Перемикач ліхтарика
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Прожектор (Ліхтарик)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (state.isFlashlightOn) "Статус: УВІМКНЕНО" else "Статус: Вимкнено",
                                fontSize = 12.sp,
                                color = if (state.isFlashlightOn) Color(0xFFFFD54F) else Color.Gray
                            )
                        }
                        Switch(
                            checked = state.isFlashlightOn,
                            onCheckedChange = { onAction(MonitorAction.ToggleFlashlightClick(it)) }
                        )
                    }

                    // Перемикач автоматичної реакції DecisionEngine
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Авторежим (DecisionEngine)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Реакція на струшування та нахили", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = state.isAutoControlEnabled,
                            onCheckedChange = { onAction(MonitorAction.ToggleAutoModeClick(it)) }
                        )
                    }

                    // Кнопка тесту вібрації
                    OutlinedButton(
                        onClick = { onAction(MonitorAction.TestAlarmClick) },
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        Text("Тест тривожної вібрації (500 мс)", fontSize = 13.sp)
                    }

                    HorizontalDivider()

                    // Індикатор Cloud-to-Device (Віртуальне реле з хмари)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (state.remoteRelayOn) Color(0xFF29B6F6) else Color.DarkGray)
                            )
                            Column {
                                Text("Cloud-to-Device (Реле)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (state.remoteRelayOn) "Команда сервера: ON" else "Команда сервера: OFF",
                                    fontSize = 12.sp,
                                    color = if (state.remoteRelayOn) Color(0xFF29B6F6) else Color.Gray
                                )
                            }
                        }

                        TextButton(onClick = { onAction(MonitorAction.PollRemoteCommandClick) }) {
                            Text("Опитати", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // БЛОК 3: BLE Керування (Л.Р. 2)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Smart Hub (BLE)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                text = "Статус: ${state.bleState.name}",
                                fontSize = 12.sp,
                                color = if (state.bleState == BleState.CONNECTED) Color.Green else Color.Gray
                            )
                        }

                        if (state.bleState == BleState.DISCONNECTED) {
                            Button(onClick = { onAction(MonitorAction.ScanBleClick) }) {
                                Text("Пошук")
                            }
                        } else if (state.bleState == BleState.CONNECTED) {
                            Button(
                                onClick = { onAction(MonitorAction.DisconnectBleClick) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                            ) {
                                Text("Відключити")
                            }
                        }
                    }

                    if (state.bleState == BleState.SCANNING) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (state.bleState == BleState.DISCONNECTED && state.foundDevices.isNotEmpty()) {
                        state.foundDevices.forEach { device ->
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onAction(MonitorAction.ConnectDeviceClick(device)) }
                            ) {
                                Text(text = device, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // БЛОК 4: Системний термінал логів
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "System & Actuator Terminal:",
                        color = Color.Green,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    state.terminalLogs.forEach { log ->
                        Text(
                            text = "> $log",
                            color = Color.LightGray,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}