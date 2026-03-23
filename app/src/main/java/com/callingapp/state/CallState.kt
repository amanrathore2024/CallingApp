package com.callingapp.state

sealed class CallState {
    data object Idle : CallState() // Ideal state -> dial screen
    data class Calling(val number: String) : CallState() // -> outgoing call screen
    data class Ringing(val number: String) : CallState() // -> incoming call screen
    data class Active(
        val number: String,
        val seconds: Int = 0,
        val isMuted: Boolean = false,
        val isSpeakerOn: Boolean = false
    ) : CallState()  // -> active call screen

    data class Ended(val number: String) : CallState()
}
