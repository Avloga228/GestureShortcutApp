package com.example.gestureshortcutsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.gestureshortcutsapp.analytics.AnalyticsScreen
import com.example.gestureshortcutsapp.analytics.AnalyticsViewModel
import com.example.gestureshortcutsapp.monitor.MonitorAction
import com.example.gestureshortcutsapp.monitor.MonitorScreen
import com.example.gestureshortcutsapp.monitor.MonitorViewModel

class MainActivity : ComponentActivity() {

    private val monitorVm: MonitorViewModel by viewModels()
    private val analyticsVm: AnalyticsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var selectedTab by remember { mutableIntStateOf(0) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Монітор") },
                                label = { Text("Монітор") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.Info, contentDescription = "Аналітика") },
                                label = { Text("Аналітика") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> MonitorScreen(monitorVm)
                            1 -> AnalyticsScreen(analyticsVm)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        monitorVm.onAction(MonitorAction.StartSensor)
    }

    override fun onPause() {
        monitorVm.onAction(MonitorAction.StopSensor)
        super.onPause()
    }
}