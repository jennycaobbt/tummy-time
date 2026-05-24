package com.babycare.tummytime.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.babycare.tummytime.timer.TimerService
import com.babycare.tummytime.ui.theme.SkyBrush
import com.babycare.tummytime.viewmodel.MainViewModel

@Composable
fun TimerScreen(vm: MainViewModel, onExit: () -> Unit) {
    val quota by vm.quota.collectAsState()
    val caretakers by vm.caretakers.collectAsState()
    val selectedId by vm.selectedCaretakerId.collectAsState()
    val caretaker = remember(selectedId, caretakers) { caretakers.firstOrNull { it.id == selectedId } }

    val context = LocalContext.current
    val timerState by TimerService.state.collectAsState()

    // Capture start time once when this screen is first composed.
    // Used only to launch the service; all display uses timerState from the service.
    val localStartedAt = remember { System.currentTimeMillis() }
    val localTargetSec = quota.sessionMinutes * 60

    // Start the foreground service the first time this screen appears.
    LaunchedEffect(Unit) {
        if (!TimerService.state.value.isRunning) {
            val intent = Intent(context, TimerService::class.java).apply {
                putExtra(TimerService.EXTRA_TARGET_SEC, localTargetSec)
                putExtra(TimerService.EXTRA_STARTED_AT, localStartedAt)
                putExtra(TimerService.EXTRA_CARETAKER_NAME, caretaker?.name ?: "")
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    // Values from the running service (authoritative source of truth)
    val elapsedSec = timerState.elapsedSec
    val finished = timerState.finished
    val effectiveTargetSec = timerState.targetSec.takeIf { it > 0 } ?: localTargetSec
    val sessionStartedAt = timerState.startedAt.takeIf { it > 0 } ?: localStartedAt

    var stoppedEarly by remember { mutableStateOf(false) }

    // Back: when finished → log complete & exit; otherwise → show stop dialog
    BackHandler(enabled = true) {
        if (finished) {
            context.stopService(Intent(context, TimerService::class.java))
            caretaker?.let {
                vm.logSession(
                    caretaker = it,
                    startedAt = sessionStartedAt,
                    endedAt = System.currentTimeMillis(),
                    durationSeconds = elapsedSec,
                    targetSeconds = effectiveTargetSec,
                    completed = true
                )
            }
            onExit()
        } else {
            stoppedEarly = true
        }
    }

    // Arc: fills 0→1 during countdown; locked at full once goal is hit
    val fraction = when {
        finished -> 1f
        effectiveTargetSec == 0 -> 0f
        else -> (elapsedSec.toFloat() / effectiveTargetSec).coerceIn(0f, 1f)
    }
    val anim by animateFloatAsState(targetValue = fraction, label = "ring")
    val bonusSec = if (finished) (elapsedSec - effectiveTargetSec).coerceAtLeast(0) else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyBrush)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            if (finished) "Goal reached! 🎉" else "Tummy time in progress",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            caretaker?.let { "With ${it.name}" } ?: timerState.caretakerName.let { if (it.isNotBlank()) "With $it" else "" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Spacer(Modifier.weight(1f))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 22.dp.toPx()
                val pad = stroke / 2
                drawArc(
                    color = Color.White.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (finished) Color(0xFF7DC383) else Color(0xFFFFA6BD),
                    startAngle = -90f,
                    sweepAngle = 360f * anim,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (finished) {
                    // Bonus time counting up in green
                    Text(
                        text = "+${formatMmSs(bonusSec)}",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        "Total: ${formatMmSs(elapsedSec)} 🌟",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                    )
                } else {
                    val remain = (effectiveTargetSec - elapsedSec).coerceAtLeast(0)
                    Text(
                        text = formatMmSs(remain),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "${quota.sessionMinutes} min goal",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (finished) {
            Button(
                onClick = {
                    context.stopService(Intent(context, TimerService::class.java))
                    caretaker?.let {
                        vm.logSession(
                            caretaker = it,
                            startedAt = sessionStartedAt,
                            endedAt = System.currentTimeMillis(),
                            durationSeconds = elapsedSec,
                            targetSeconds = effectiveTargetSec,
                            completed = true
                        )
                    }
                    onExit()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7DC383))
            ) {
                Icon(Icons.Filled.Done, null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Done!", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(
                onClick = { stoppedEarly = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Filled.Close, null)
                Spacer(Modifier.width(8.dp))
                Text("Stop session", fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    // Early-stop confirmation dialog (only while still counting down)
    if (stoppedEarly && !finished) {
        AlertDialog(
            onDismissRequest = { stoppedEarly = false },
            title = { Text("Stop early?") },
            text = { Text("This session will be logged as INCOMPLETE. Are you sure?") },
            confirmButton = {
                TextButton(onClick = {
                    context.stopService(Intent(context, TimerService::class.java))
                    caretaker?.let {
                        vm.logSession(
                            caretaker = it,
                            startedAt = sessionStartedAt,
                            endedAt = System.currentTimeMillis(),
                            durationSeconds = elapsedSec,
                            targetSeconds = effectiveTargetSec,
                            completed = false
                        )
                    }
                    onExit()
                }) { Text("Yes, stop") }
            },
            dismissButton = {
                TextButton(onClick = { stoppedEarly = false }) { Text("Keep going") }
            }
        )
    }
}

private fun formatMmSs(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
