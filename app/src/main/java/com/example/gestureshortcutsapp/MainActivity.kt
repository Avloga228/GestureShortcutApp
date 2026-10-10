package com.example.gestureshortcutsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gestureshortcutsapp.sensor.AccelerometerManager
import com.example.gestureshortcutsapp.viewmodel.MainViewModel
import com.example.gestureshortcutsapp.model.GestureType

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GestureDashboardScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun GestureDashboardScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Підписка на реактивний потік стану з ViewModel
    val state by viewModel.sensorState.collectAsState()

    // Ініціалізація менеджера сенсорів
    val accelerometerManager = remember {
        AccelerometerManager(context) { x, y, z ->
            viewModel.updateSensorData(x, y, z)
        }
    }

    // Керування життєвим циклом: реєстрація в ON_RESUME та зупинка в ON_PAUSE
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> accelerometerManager.startListening()
                Lifecycle.Event.ON_PAUSE -> accelerometerManager.stopListening()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            accelerometerManager.stopListening()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "App Gesture Shortcuts",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Картка поточного стану системи
        val isTriggered = state.currentGesture != GestureType.IDLE
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isTriggered) Color(0xFF1E4620) else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Поточний стан системи (Threshold Detection):",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = state.currentGesture.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.currentGesture.shortcutAction,
                    fontSize = 15.sp,
                    color = if (isTriggered) Color(0xFF81C784) else Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Картка поточних координат X, Y, Z з ProgressBar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Координати акселерометра (м/с²):", fontWeight = FontWeight.SemiBold)
                AxisIndicatorRow("Вісь X (Боковий нахил)", state.x, Color(0xFFEF5350))
                AxisIndicatorRow("Вісь Y (Поздовжній нахил)", state.y, Color(0xFF66BB6A))
                AxisIndicatorRow("Вісь Z (Вертикальна вісь)", state.z, Color(0xFF42A5F5))
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Модуль |a|: %.2f м/с² (Поріг Shake: %.1f | Нахил: ±%.1f)".format(
                        state.magnitude, state.shakeThreshold, state.tiltThreshold
                    ),
                    fontSize = 13.sp
                )
            }
        }

        // 2D-індикатор просторового нахилу на Canvas
        Text(
            text = "Радар просторового відхилення (Canvas)",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )

        Box(
            modifier = Modifier
                .size(220.dp)
                .background(Color(0xFF1E1E1E), shape = RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2
                val centerY = size.height / 2
                val maxRadius = size.minDimension / 2 - 20.dp.toPx()

                // Зовнішнє коло
                drawCircle(
                    color = Color.DarkGray,
                    radius = maxRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Червоне коло порогового значення (Threshold = 7.0 м/с^2)
                val thresholdRadius = (state.tiltThreshold / 10f) * maxRadius
                drawCircle(
                    color = Color(0xFFFF5252).copy(alpha = 0.6f),
                    radius = thresholdRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 2.dp.toPx())
                )

                // Координатні осі
                drawLine(Color.DarkGray, Offset(centerX, 0f), Offset(centerX, size.height), 1.dp.toPx())
                drawLine(Color.DarkGray, Offset(0f, centerY), Offset(size.width, centerY), 1.dp.toPx())

                // Позиція курсора залежно від X та Y
                val scale = maxRadius / 10f
                val ballX = (centerX - state.x * scale).coerceIn(20f, size.width - 20f)
                val ballY = (centerY + state.y * scale).coerceIn(20f, size.height - 20f)

                drawCircle(
                    color = if (isTriggered) Color(0xFFFFD54F) else Color.Cyan,
                    radius = 13.dp.toPx(),
                    center = Offset(ballX, ballY)
                )
            }
        }
    }
}

@Composable
fun AxisIndicatorRow(label: String, value: Float, color: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 14.sp)
            Text(
                text = "%.2f".format(value),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        val progress = ((value + 10f) / 20f).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = color,
            trackColor = Color.DarkGray
        )
    }
}