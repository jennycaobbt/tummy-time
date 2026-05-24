package com.babycare.tummytime.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.babycare.tummytime.data.Caretaker
import com.babycare.tummytime.data.DateUtil
import com.babycare.tummytime.data.FirestoreRepository
import com.babycare.tummytime.data.Quota
import com.babycare.tummytime.data.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayProgress(
    val date: String,
    val completedSessions: Int,
    val incompleteSessions: Int,
    val totalSeconds: Int,
    val sessions: List<Session>
)

class MainViewModel : ViewModel() {

    private val repo = FirestoreRepository()

    val caretakers: StateFlow<List<Caretaker>> = repo.observeCaretakers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val quota: StateFlow<Quota> = repo.observeQuota()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Quota())

    val sessions: StateFlow<List<Session>> = repo.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedCaretakerId = MutableStateFlow<String?>(null)

    val todayProgress: StateFlow<DayProgress> = sessions
        .combine(MutableStateFlow(DateUtil.today())) { list, today ->
            val today = DateUtil.today()
            val todays = list.filter { it.date == today }
            DayProgress(
                date = today,
                completedSessions = todays.count { it.completed },
                incompleteSessions = todays.count { !it.completed },
                totalSeconds = todays.sumOf { it.durationSeconds },
                sessions = todays
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            DayProgress(DateUtil.today(), 0, 0, 0, emptyList())
        )

    init {
        viewModelScope.launch {
            runCatching { repo.ensureDefaultCaretakers() }
            runCatching { repo.ensureDefaultQuota() }
        }
    }

    fun selectCaretaker(id: String?) {
        selectedCaretakerId.value = id
    }

    fun addCaretaker(name: String, color: Long, photoBase64: String?) {
        viewModelScope.launch { repo.addCaretaker(name, color, photoBase64) }
    }

    fun updateCaretakerPhoto(id: String, photoBase64: String) {
        viewModelScope.launch { repo.updateCaretakerPhoto(id, photoBase64) }
    }

    fun updateCaretaker(id: String, name: String, color: Long) {
        viewModelScope.launch { repo.updateCaretaker(id, name, color) }
    }

    fun deleteCaretaker(id: String) {
        viewModelScope.launch { repo.deleteCaretaker(id) }
    }

    fun setQuota(sessionMinutes: Int, sessionsPerDay: Int) {
        viewModelScope.launch { repo.setQuota(sessionMinutes, sessionsPerDay) }
    }

    fun clearAllSessions() {
        viewModelScope.launch { repo.clearAllSessions() }
    }

    fun logSession(
        caretaker: Caretaker,
        startedAt: Long,
        endedAt: Long,
        durationSeconds: Int,
        targetSeconds: Int,
        completed: Boolean
    ) {
        val s = Session(
            caretakerId = caretaker.id,
            caretakerName = caretaker.name,
            date = DateUtil.key(startedAt),
            startedAt = startedAt,
            endedAt = endedAt,
            durationSeconds = durationSeconds,
            targetSeconds = targetSeconds,
            completed = completed
        )
        viewModelScope.launch { repo.logSession(s) }
    }

    fun groupHistory(): List<DayProgress> {
        val all = sessions.value
        return all.groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, list) ->
                DayProgress(
                    date = date,
                    completedSessions = list.count { it.completed },
                    incompleteSessions = list.count { !it.completed },
                    totalSeconds = list.sumOf { it.durationSeconds },
                    sessions = list.sortedByDescending { it.startedAt }
                )
            }
    }
}
