package com.example.gestureshortcutsapp.analytics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestureshortcutsapp.repository.AppContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AnalyticsViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = AppContainer.provideRepository(app)

    private val _state = MutableStateFlow(AnalyticsState())
    val state: StateFlow<AnalyticsState> = _state.asStateFlow()

    private val _events = Channel<AnalyticsEvent>()
    val events = _events.receiveAsFlow()

    init {
        // Реактивне спостереження за змінами в базі даних Room
        viewModelScope.launch {
            repository.history(50).collect { latestRecords ->
                val chronological = latestRecords.reversed()
                val maxVal = chronological.maxOfOrNull { it.sensorValue } ?: 0f
                val triggers = chronological.count { it.actionTriggered }
                val unsynced = chronological.count { !it.synced }

                _state.update {
                    it.copy(
                        records = chronological,
                        maxAcceleration = maxVal,
                        triggeredCount = triggers,
                        unsyncedCount = unsynced
                    )
                }
            }
        }
    }

    fun onAction(action: AnalyticsAction) {
        when (action) {
            AnalyticsAction.SyncPendingClick -> syncPendingRecords()
            AnalyticsAction.ClearHistoryClick -> clearDatabase()
        }
    }

    private fun syncPendingRecords() {
        viewModelScope.launch {
            val count = repository.syncPending()
            _events.send(AnalyticsEvent.ShowToast("Синхронізовано записів: $count"))
        }
    }

    private fun clearDatabase() {
        viewModelScope.launch {
            repository.clearHistory()
            _events.send(AnalyticsEvent.ShowToast("Історію БД очищено"))
        }
    }
}