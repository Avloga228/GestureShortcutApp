package com.example.gestureshortcutsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import com.example.gestureshortcutsapp.monitor.MonitorAction
import com.example.gestureshortcutsapp.monitor.MonitorScreen
import com.example.gestureshortcutsapp.monitor.MonitorViewModel

class MainActivity : ComponentActivity() {

    private val vm: MonitorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MonitorScreen(vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onAction(MonitorAction.StartSensor)
    }

    override fun onPause() {
        vm.onAction(MonitorAction.StopSensor)
        super.onPause()
    }
}