package com.bytemastermind.smartalarm

import android.Manifest.permission.ACTIVITY_RECOGNITION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import java.util.Date
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private val STEP = 15.minutes

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ringing by RingService.ringing.collectAsState()
            LaunchedEffect(ringing) {
                if (ringing) window.addFlags(FLAG_KEEP_SCREEN_ON) else window.clearFlags(FLAG_KEEP_SCREEN_ON)
            }
            MaterialTheme {
                AppScaffold {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (ringing) RingScreen { stopService(Intent(this@MainActivity, RingService::class.java)) }
                        else AlarmScreen(smartAlarm)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.RingScreen(onStop: () -> Unit) {
    Text("Time to wake up", style = MaterialTheme.typography.titleLarge)
    EdgeButton(onStop, Modifier.align(Alignment.BottomCenter)) { Text("Stop") }
}

@Composable
private fun BoxScope.AlarmScreen(alarm: SmartAlarm) {
    val state by alarm.state.collectAsState()
    var denied by remember { mutableStateOf(false) }
    val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) { granted ->
        denied = !granted.values.all { it }
        if (!denied) alarm.setEnabled(true)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton("−", "Sleep less") { alarm.update { it.withTarget(it.target - STEP) } }
            Text(state.target.hoursAndMinutes(), style = MaterialTheme.typography.numeralSmall)
            StepButton("+", "Sleep more") { alarm.update { it.withTarget(it.target + STEP) } }
        }
        Text(
            if (denied) "Allow permissions\nin watch settings" else statusText(state),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    EdgeButton(
        onClick = {
            if (state.enabled) alarm.setEnabled(false)
            else permissions.launch(arrayOf(ACTIVITY_RECOGNITION, POST_NOTIFICATIONS))
        },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) { Text(if (state.enabled) "Turn off" else "Turn on") }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick, Modifier.semantics { contentDescription = description }) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun statusText(state: SleepState): String {
    val format = DateFormat.getTimeFormat(LocalContext.current)
    val asleepSince = state.asleepSince
    val ringAt = state.ringAt
    return when {
        !state.enabled -> "Alarm is off"
        asleepSince != null && ringAt != null ->
            "Asleep since ${format.format(Date(asleepSince))}\nRings at ${format.format(Date(ringAt))}"
        state.slept > Duration.ZERO -> "Awake\nSlept ${state.slept.hoursAndMinutes()}"
        else -> "Waiting for\nyou to fall asleep"
    }
}

private fun Duration.hoursAndMinutes() = toComponents { hours, minutes, _, _ -> "%d:%02d".format(hours, minutes) }
