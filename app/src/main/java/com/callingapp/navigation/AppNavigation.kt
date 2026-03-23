package com.callingapp.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.callingapp.state.CallState
import com.callingapp.ui.screens.ActiveCallScreen
import com.callingapp.ui.screens.DialPadScreen
import com.callingapp.ui.screens.OutgoingCallScreen
import com.callingapp.ui.theme.DarkBackground
import com.callingapp.ui.theme.TextLightGray
import com.callingapp.viewmodel.CallViewModel
import com.callingapp.ui.screens.IncomingCallScreen

private object Routes {
    const val DIAL_PAD = "dialpad"
    const val OUTGOING = "outgoing"
    const val INCOMING = "incoming"
    const val ACTIVE = "active"
    const val ENDED = "ended"
}

@Composable
fun AppNavigation(viewModel: CallViewModel = viewModel()) {
    val navController = rememberNavController()
    val callState by viewModel.callState.collectAsStateWithLifecycle()
    val dialNumber by viewModel.dialNumber.collectAsStateWithLifecycle()

    LaunchedEffect(callState) {
        val targetRoute = when (callState) {
            is CallState.Idle -> Routes.DIAL_PAD
            is CallState.Calling -> Routes.OUTGOING
            is CallState.Ringing -> Routes.INCOMING
            is CallState.Active -> Routes.ACTIVE
            is CallState.Ended -> Routes.ENDED
        }

        val currentRoute = navController.currentDestination?.route
        if (currentRoute != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.DIAL_PAD
    ) {
        composable(Routes.DIAL_PAD) {
            DialPadScreen(
                dialNumber = dialNumber,
                onDigitPress = viewModel::onDigitPress,
                onBackspace = viewModel::onBackspace,
                onDial = viewModel::onDial,
                onSimulateIncoming = viewModel::simulateIncomingCall
            )
        }

        composable(Routes.OUTGOING) {
            val state = callState
            if (state is CallState.Calling) {
                OutgoingCallScreen(
                    number = state.number,
                    onEndCall = viewModel::onEndCall
                )
            }
        }

        composable(Routes.INCOMING) {
            val state = callState
            if (state is CallState.Ringing) {
                IncomingCallScreen(
                    number = state.number,
                    onAnswer = viewModel::onAnswer,
                    onDecline = viewModel::onDecline
                )
            }
        }

        composable(Routes.ACTIVE) {
            val state = callState
            if (state is CallState.Active) {
                ActiveCallScreen(
                    number = state.number,
                    seconds = state.seconds,
                    isMuted = state.isMuted,
                    isSpeakerOn = state.isSpeakerOn,
                    onToggleMute = viewModel::onToggleMute,
                    onToggleSpeaker = viewModel::onToggleSpeaker,
                    onEndCall = viewModel::onEndCall
                )
            }
        }

        composable(Routes.ENDED) {
            val state = callState
            if (state is CallState.Ended) {
                EndedScreen()
            }
        }
    }
}

@Composable
private fun EndedScreen() {
    val transition = rememberInfiniteTransition(label = "fade")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "endedAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Call Ended",
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp
            ),
            color = TextLightGray,
            modifier = Modifier.alpha(alpha)
        )
    }
}
