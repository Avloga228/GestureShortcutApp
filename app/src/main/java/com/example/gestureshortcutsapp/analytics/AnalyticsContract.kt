package com.example.gestureshortcutsapp.analytics

import com.example.gestureshortcutsapp.repository.SensorRecord

data class AnalyticsState(
    val records: List<SensorRecord> = emptyList(),
    val maxAcceleration: Float = 0f,
    val triggeredCount: Int = 0,
    val unsyncedCount: Int = 0
)

sealed interface AnalyticsAction {
    data object SyncPendingClick : AnalyticsAction
    data object ClearHistoryClick : AnalyticsAction
}

sealed interface AnalyticsEvent {
    data class ShowToast(val message: String) : AnalyticsEvent
}