package com.babycare.tummytime.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.babycare.tummytime.ui.components.CaretakerAvatar
import com.babycare.tummytime.ui.theme.SkyBrush
import com.babycare.tummytime.viewmodel.MainViewModel

@Composable
fun HomeScreen(vm: MainViewModel, onStart: () -> Unit) {
    val quota by vm.quota.collectAsState()
    val progress by vm.todayProgress.collectAsState()
    val caretakers by vm.caretakers.collectAsState()
    val selectedId by vm.selectedCaretakerId.collectAsState()

    val targetSessions = quota.sessionsPerDay.coerceAtLeast(1)
    val done = progress.completedSessions
    val remaining = (targetSessions - done).coerceAtLeast(0)
    val totalSecondsTarget = quota.sessionMinutes * 60 * targetSessions
    val timeFraction = if (totalSecondsTarget == 0) 0f else (progress.totalSeconds.toFloat() / totalSecondsTarget).coerceIn(0f, 1f)
    val animFraction by animateFloatAsState(targetValue = timeFraction, animationSpec = tween(700), label = "progress")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyBrush)
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Tummy Time", style = MaterialTheme.typography.displayMedium)
        Text(
            "Little belly, big strength!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Today's Progress", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "$done / $targetSessions",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("sessions complete", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { animFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatPill("Done", "${progress.totalSeconds / 60} min")
                    StatPill("Goal", "${quota.sessionMinutes * targetSessions} min")
                    StatPill("Left", "$remaining sessions")
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text("Who's helping?", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(caretakers, key = { it.id }) { c ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { vm.selectCaretaker(if (selectedId == c.id) null else c.id) }
                        .padding(6.dp)
                ) {
                    CaretakerAvatar(c, size = 64.dp, selected = selectedId == c.id)
                    Spacer(Modifier.height(4.dp))
                    Text(c.name, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.weight(1f))

        val canStart = selectedId != null
        Button(
            onClick = onStart,
            enabled = canStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(bottom = 8.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (canStart) "Start Tummy Time" else "Pick a caretaker first",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}
