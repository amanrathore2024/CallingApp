package com.callingapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callingapp.state.CallState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch


class CallViewModel : ViewModel() {

    private val _callState = MutableStateFlow<CallState>(CallState.Idle)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _dialNumber = MutableStateFlow("")
    val dialNumber: StateFlow<String> = _dialNumber.asStateFlow()

    private var timerJob: Job? = null
    private var transitionJob: Job? = null

    fun onDigitPress(digit: String) {
        _dialNumber.update { if (it.length < 15) it + digit else it }
    }

    fun onBackspace() {
        _dialNumber.update { it.dropLast(1) }
    }

    // calling action
    fun onDial() {
        val number = _dialNumber.value.trim()
        if (number.isEmpty() || _callState.value !is CallState.Idle) return

        _callState.value = CallState.Calling(number)
        _dialNumber.value = ""

        // auto transition from calling to active
        transitionJob = viewModelScope.launch {
            delay(3_000L)
            if (_callState.value is CallState.Calling) {
                _callState.value = CallState.Active(number = number)
                startTimer()
            }
        }
    }

    //to stimulate proxy incoming call
    fun simulateIncomingCall() {
        if (_callState.value !is CallState.Idle) return
        _callState.value = CallState.Ringing(number = "+91 86753098xx")
    }

    fun onAnswer() {
        val current = _callState.value
        if (current !is CallState.Ringing) return

        transitionJob?.cancel() //
        _callState.value = CallState.Active(number = current.number)
        startTimer()
    }

    fun onDecline() {
        val current = _callState.value
        if (current !is CallState.Ringing) return
        endCallInternal(current.number)
    }

    fun onEndCall() {
        val number = when (val current = _callState.value) {
            is CallState.Calling -> current.number
            is CallState.Ringing -> current.number
            is CallState.Active -> current.number
            else -> return
        }
        endCallInternal(number)
    }

    fun onToggleMute() {
        _callState.update {
            if (it is CallState.Active) it.copy(isMuted = !it.isMuted) else it
        }
    }

    fun onToggleSpeaker() {
        _callState.update {
            if (it is CallState.Active) it.copy(isSpeakerOn = !it.isSpeakerOn) else it
        }
    }

    private fun endCallInternal(number: String) {
        cancelJobs()
        _callState.value = CallState.Ended(number)

        transitionJob = viewModelScope.launch {
            delay(2_000L)
            _callState.value = CallState.Idle
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                _callState.update { current ->
                    if (current is CallState.Active) {
                        current.copy(seconds = current.seconds + 1)
                    } else current
                }

                if (_callState.value !is CallState.Active) break
            }
        }
    }

    private fun cancelJobs() {
        timerJob?.cancel()
        timerJob = null
        transitionJob?.cancel()
        transitionJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelJobs()
    }
}
