package com.example.timerapp.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timerapp.data.TimerEntity
import androidx.compose.material3.MaterialTheme
import com.example.timerapp.ui.theme.TimerAppTypography
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer

@Composable
fun TimerScreenContent(viewModel: TimerViewModel) {
    val activeTimers by viewModel.activeTimers.observeAsState(emptyList())
    val allTimers by viewModel.allTimers.observeAsState(emptyList())
    val completedTimers by viewModel.completedTimers.observeAsState(emptyList())

    // Filter idle timers (not running, not paused, not completed)
    val idleTimers = remember(allTimers) {
        allTimers.filter { !it.isRunning && !it.isPaused && it.completedAt == null }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Timers") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, "Add Timer")
            }
        }
    ) { padding ->
        if (activeTimers.isEmpty() && idleTimers.isEmpty() && completedTimers.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.padding(16.dp))
                Text("No Timers", style = TimerAppTypography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.padding(8.dp))
                Text("Add your first timer", style = TimerAppTypography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeTimers.isNotEmpty()) {
                    item {
                        Text("Active", style = TimerAppTypography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(activeTimers, key = { "active_${it.id}" }) { timer ->
                        TimerCard(
                            timer = timer,
                            onStart = { viewModel.startTimer(timer) },
                            onPause = { viewModel.pauseTimer(timer) },
                            onReset = { viewModel.resetTimer(timer) },
                            onDelete = { viewModel.deleteTimer(timer) }
                        )
                    }
                }

                if (idleTimers.isNotEmpty()) {
                    item {
                        if (activeTimers.isNotEmpty()) Spacer(modifier = Modifier.padding(8.dp))
                        Text("Timers", style = TimerAppTypography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    items(idleTimers, key = { "idle_${it.id}" }) { timer ->
                        TimerCard(
                            timer = timer,
                            onStart = { viewModel.startTimer(timer) },
                            onPause = { viewModel.pauseTimer(timer) },
                            onReset = { viewModel.resetTimer(timer) },
                            onDelete = { viewModel.deleteTimer(timer) }
                        )
                    }
                }

                if (completedTimers.isNotEmpty()) {
                    item {
                        if (activeTimers.isNotEmpty() || idleTimers.isNotEmpty()) Spacer(modifier = Modifier.padding(8.dp))
                        Text("Completed", style = TimerAppTypography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    items(completedTimers, key = { "completed_${it.id}" }) { timer ->
                        TimerCard(
                            timer = timer,
                            onStart = { viewModel.startTimer(timer) },
                            onPause = { viewModel.pauseTimer(timer) },
                            onReset = { viewModel.resetTimer(timer) },
                            onDelete = { viewModel.deleteTimer(timer) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTimerDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, duration, timerType, repeats ->
                viewModel.createTimer(name.ifBlank { "Timer" }, duration, timerType, repeats)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TimerCard(
    timer: TimerEntity,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = timer.progress
    val formattedTime = timer.formattedDuration
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Timer name and type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timer.name,
                    style = TimerAppTypography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = timer.timerType.value + if (timer.repeats) " • Repeat" else "",
                    style = TimerAppTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.padding(8.dp))

            // Progress indicator for countdown
            if (timer.timerType == TimerEntity.TimerType.COUNTDOWN) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(80.dp),
                        strokeWidth = 8.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                Spacer(modifier = Modifier.padding(8.dp))
            }

            // Time display
            Text(
                text = formattedTime,
                fontSize = 36.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.padding(12.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (timer.isRunning) {
                    Button(
                        onClick = onPause,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause")
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Pause")
                    }
                } else {
                    Button(
                        onClick = onStart,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Start")
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Start")
                    }
                }

                if (timer.isPaused || (!timer.isRunning && (timer.remainingDuration < timer.totalDuration || timer.completedAt != null))) {
                    Button(
                        onClick = onReset,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset")
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Reset")
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reset") },
                            onClick = {
                                showMenu = false
                                onReset()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddTimerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long, TimerEntity.TimerType, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(0) }
    var hours by remember { mutableStateOf(0) }
    var minutes by remember { mutableStateOf(5) }
    var seconds by remember { mutableStateOf(0) }
    var timerType by remember { mutableStateOf(TimerEntity.TimerType.COUNTDOWN) }
    var repeats by remember { mutableStateOf(false) }

    val presets = listOf(
        "1m" to 60_000L,
        "5m" to 300_000L,
        "15m" to 900_000L,
        "30m" to 1_800_000L,
        "1h" to 3_600_000L
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Timer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Timer Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.padding(8.dp))

                // Quick presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (label, millis) ->
                        OutlinedButton(
                            onClick = {
                                val totalSecs = (millis / 1000).toInt()
                                days = totalSecs / 86400
                                hours = (totalSecs % 86400) / 3600
                                minutes = (totalSecs % 3600) / 60
                                seconds = totalSecs % 60
                            }
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.padding(8.dp))

                // Duration picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = days.toString(),
                        onValueChange = { days = (it.toIntOrNull() ?: 0).coerceAtLeast(0) },
                        label = { Text("D") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hours.toString(),
                        onValueChange = { hours = (it.toIntOrNull() ?: 0).coerceIn(0, 23) },
                        label = { Text("H") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minutes.toString(),
                        onValueChange = { minutes = (it.toIntOrNull() ?: 0).coerceIn(0, 59) },
                        label = { Text("M") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = seconds.toString(),
                        onValueChange = { seconds = (it.toIntOrNull() ?: 0).coerceIn(0, 59) },
                        label = { Text("S") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.padding(8.dp))

                // Timer type
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Type:")
                    TimerEntity.TimerType.values().forEach { t ->
                        Text(
                            text = t.value,
                            color = if (timerType == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (timerType == t) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .background(
                                    color = if (timerType == t) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { timerType = t }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.padding(6.dp))

                // Repeat option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = repeats,
                        onCheckedChange = { repeats = it }
                    )
                    Text("Repeat timer")
                }
            }
        },
        confirmButton = {
            val totalMillis = ((days * 86400L) + (hours * 3600L) + (minutes * 60L) + seconds) * 1000L
            Button(
                onClick = {
                    if (totalMillis > 0 || timerType == TimerEntity.TimerType.COUNTUP) {
                        onConfirm(name, totalMillis, timerType, repeats)
                    }
                },
                enabled = totalMillis > 0 || timerType == TimerEntity.TimerType.COUNTUP
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}