package com.example.gestureshortcutsapp.monitor

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("App Gesture Shortcuts", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

        // БЛОК 1: Стан Жестів (з Л.Р. 1)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = if (state.currentGesture != GestureType.IDLE) Color(0xFF1E4620) else MaterialTheme.colorScheme.surfaceVariant
        )) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Жест: ${state.currentGesture.title}", fontWeight = FontWeight.Bold, color = Color.White)
                Text("Координати: X:%.1f | Y:%.1f | Z:%.1f".format(state.x, state.y, state.z), fontSize = 14.sp)
            }
        }

        HorizontalDivider()

        // БЛОК 2: BLE Керування (Л.Р. 2)
        Text("Віртуальний Smart Hub (BLE)", fontWeight = FontWeight.SemiBold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Статус: ${state.bleState.name}", color = if (state.bleState == BleState.CONNECTED) Color.Green else Color.Gray)

            if (state.bleState == BleState.DISCONNECTED) {
                Button(onClick = { onAction(MonitorAction.ScanBleClick) }) { Text("Пошук") }
            } else if (state.bleState == BleState.CONNECTED) {
                Button(onClick = { onAction(MonitorAction.DisconnectBleClick) }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Відключити") }
            }
        }

        if (state.bleState == BleState.SCANNING) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Список знайдених пристроїв
        if (state.bleState == BleState.DISCONNECTED && state.foundDevices.isNotEmpty()) {
            LazyColumn {
                items(state.foundDevices) { device ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { onAction(MonitorAction.ConnectDeviceClick(device)) }) {
                        Text(text = device, modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }

        // Термінал (Логи обміну)
        Card(modifier = Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = Color.Black)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("BLE Terminal Output:", color = Color.Green, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                state.terminalLogs.forEach { log ->
                    Text("> $log", color = Color.LightGray, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        }
    }
}