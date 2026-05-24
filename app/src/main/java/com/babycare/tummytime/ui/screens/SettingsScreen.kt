package com.babycare.tummytime.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.babycare.tummytime.viewmodel.MainViewModel

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val quota by vm.quota.collectAsState()

    var sessionMinutes by remember(quota) { mutableIntStateOf(quota.sessionMinutes) }
    var sessionsPerDay by remember(quota) { mutableIntStateOf(quota.sessionsPerDay) }
    var savedSnackbar by remember { mutableStateOf(false) }

    val dirty = sessionMinutes != quota.sessionMinutes || sessionsPerDay != quota.sessionsPerDay

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Text("Daily Quota", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Set how much tummy time we're aiming for each day.",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(20.dp)) {
                StepperRow(
                    label = "Minutes per session",
                    value = sessionMinutes,
                    onDec = { if (sessionMinutes > 1) sessionMinutes-- },
                    onInc = { if (sessionMinutes < 60) sessionMinutes++ },
                    unit = if (sessionMinutes == 1) "min" else "mins"
                )
                Spacer(Modifier.height(20.dp))
                StepperRow(
                    label = "Sessions per day",
                    value = sessionsPerDay,
                    onDec = { if (sessionsPerDay > 1) sessionsPerDay-- },
                    onInc = { if (sessionsPerDay < 20) sessionsPerDay++ },
                    unit = if (sessionsPerDay == 1) "session" else "sessions"
                )
                Spacer(Modifier.height(20.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))
                Text("Total daily goal", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Text(
                    "${sessionMinutes * sessionsPerDay} minutes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                vm.setQuota(sessionMinutes, sessionsPerDay)
                savedSnackbar = true
            },
            enabled = dirty,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(if (dirty) "Save Quota" else "Saved", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (savedSnackbar) {
            LaunchedEffect(savedSnackbar) {
                kotlinx.coroutines.delay(1500)
                savedSnackbar = false
            }
            Spacer(Modifier.height(12.dp))
            Text("✓ Quota saved", color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit,
    unit: String
) {
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledIconButton(onClick = onDec) { Text("–", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$value",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(unit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Spacer(Modifier.width(20.dp))
            FilledIconButton(onClick = onInc) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
