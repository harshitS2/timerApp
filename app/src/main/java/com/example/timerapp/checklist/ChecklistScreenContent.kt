package com.example.timerapp.checklist

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.timerapp.data.ChecklistItem
import com.example.timerapp.data.UrgencyLevel
import androidx.compose.material3.MaterialTheme
import com.example.timerapp.ui.theme.TimerAppTypography
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Error

@Composable
fun ChecklistScreenContent(viewModel: ChecklistViewModel) {
    val allItems by viewModel.allItems.observeAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(ChecklistViewModel.ChecklistFilter.ALL) }
    var searchText by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val filteredItems = remember(allItems, filter, searchText) {
        viewModel.getFilteredItems(filter, allItems).filter { item ->
            searchText.isBlank() ||
            item.title.contains(searchText, ignoreCase = true) ||
            item.notes.contains(searchText, ignoreCase = true) ||
            (item.category?.contains(searchText, ignoreCase = true) == true)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Checklist") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    IconButton(onClick = {
                        showSearch = !showSearch
                        if (!showSearch) searchText = ""
                    }) {
                        Icon(
                            if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                            if (showSearch) "Close Search" else "Search"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, "Add Item")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (showSearch) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    label = { Text("Search tasks") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.padding(8.dp))
            }

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChecklistViewModel.ChecklistFilter.values().forEach { f ->
                    Text(
                        text = f.name,
                        color = if (filter == f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (filter == f) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .background(
                                color = if (filter == f) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { filter = f }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.padding(12.dp))

            if (filteredItems.isEmpty()) {
                EmptyState(
                    icon = getFilterIcon(filter),
                    title = getFilterEmptyTitle(filter),
                    subtitle = getFilterEmptySubtitle(filter)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        ChecklistCard(
                            item = item,
                            onToggle = { viewModel.toggleItem(item) },
                            onDelete = { viewModel.deleteItem(item) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddChecklistItemDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, notes, dueDate, reminderOffset, priority, category ->
                viewModel.createItem(title, notes, dueDate, reminderOffset, priority, category)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.padding(16.dp))
        Text(text = title, style = TimerAppTypography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.padding(8.dp))
        Text(text = subtitle, style = TimerAppTypography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), textAlign = TextAlign.Center)
    }
}

@Composable
fun ChecklistCard(
    item: ChecklistItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val urgencyColor = when (item.getUrgencyLevel()) {
        UrgencyLevel.CRITICAL -> Color.Red
        UrgencyLevel.WARNING -> Color(0xFFFF9800.toInt())
        UrgencyLevel.SOON -> Color.Blue
        UrgencyLevel.OVERDUE -> Color(0xFFB71C1C.toInt())
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val priorityColor = when (item.priority) {
        ChecklistItem.Priority.URGENT -> Color.Red
        ChecklistItem.Priority.HIGH -> Color(0xFFFF9800.toInt())
        ChecklistItem.Priority.NORMAL -> Color.Blue
        ChecklistItem.Priority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isCompleted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Checkbox(
                checked = item.isCompleted,
                onCheckedChange = { onToggle() },
                colors = androidx.compose.material3.CheckboxDefaults.colors(
                    checkedColor = Color(0xFF388E3C),
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            // Content
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = item.title,
                    style = TimerAppTypography.bodyLarge,
                    color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null
                )

                if (item.notes.isNotBlank()) {
                    Text(
                        text = item.notes,
                        style = TimerAppTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                // Due date and urgency
                if (item.dueDate != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = urgencyColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Due " + formatDate(item.dueDate),
                                style = TimerAppTypography.labelSmall,
                                color = urgencyColor
                            )
                        }
                        item.getFormattedTimeRemaining()?.let { remaining ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    getUrgencyIcon(item.getUrgencyLevel()),
                                    contentDescription = null,
                                    tint = urgencyColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = remaining,
                                    style = TimerAppTypography.labelSmall,
                                    color = urgencyColor
                                )
                            }
                        }
                        if (item.priority != ChecklistItem.Priority.NORMAL) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PriorityHigh, contentDescription = null, tint = priorityColor, modifier = Modifier.size(14.dp))
                                Text(
                                    text = item.priority.label,
                                    style = TimerAppTypography.labelSmall,
                                    color = priorityColor
                                )
                            }
                        }
                    }
                }
            }

            // Menu
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (item.isCompleted) "Mark Pending" else "Mark Done") },
                        onClick = {
                            showMenu = false
                            onToggle()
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

private fun formatDate(instant: Long): String {
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = instant
    return "${calendar.get(java.util.Calendar.MONTH) + 1}/${calendar.get(java.util.Calendar.DAY_OF_MONTH)}/${calendar.get(java.util.Calendar.YEAR)} ${String.format("%02d:%02d", calendar.get(java.util.Calendar.HOUR_OF_DAY), calendar.get(java.util.Calendar.MINUTE))}"
}

private fun getUrgencyIcon(level: UrgencyLevel) = when (level) {
    UrgencyLevel.CRITICAL -> Icons.Filled.Warning
    UrgencyLevel.WARNING -> Icons.Filled.Schedule
    UrgencyLevel.SOON -> Icons.Filled.Schedule
    UrgencyLevel.OVERDUE -> Icons.Filled.Error
    else -> Icons.Filled.Schedule
}

private fun getFilterIcon(filter: ChecklistViewModel.ChecklistFilter) = when (filter) {
    ChecklistViewModel.ChecklistFilter.ALL -> Icons.Filled.Checklist
    ChecklistViewModel.ChecklistFilter.PENDING -> Icons.Filled.Checklist
    ChecklistViewModel.ChecklistFilter.COMPLETED -> Icons.Filled.Checklist
    ChecklistViewModel.ChecklistFilter.OVERDUE -> Icons.Filled.Warning
    ChecklistViewModel.ChecklistFilter.UPCOMING -> Icons.Filled.Schedule
}

private fun getFilterEmptyTitle(filter: ChecklistViewModel.ChecklistFilter) = when (filter) {
    ChecklistViewModel.ChecklistFilter.ALL -> "No Items"
    ChecklistViewModel.ChecklistFilter.PENDING -> "Nothing Pending"
    ChecklistViewModel.ChecklistFilter.COMPLETED -> "Nothing Completed"
    ChecklistViewModel.ChecklistFilter.OVERDUE -> "Nothing Overdue"
    ChecklistViewModel.ChecklistFilter.UPCOMING -> "Nothing Upcoming"
}

private fun getFilterEmptySubtitle(filter: ChecklistViewModel.ChecklistFilter) = when (filter) {
    ChecklistViewModel.ChecklistFilter.ALL -> "Add your first checklist item"
    ChecklistViewModel.ChecklistFilter.PENDING -> "All caught up! 🎉"
    ChecklistViewModel.ChecklistFilter.COMPLETED -> "Complete some items to see them here"
    ChecklistViewModel.ChecklistFilter.OVERDUE -> "No overdue items"
    ChecklistViewModel.ChecklistFilter.UPCOMING -> "No items due this week"
}

@Composable
fun AddChecklistItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long?, ChecklistItem.ReminderOffset, ChecklistItem.Priority, String?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var hasDueDate by remember { mutableStateOf(false) }
    var reminderOffset by remember { mutableStateOf(ChecklistItem.ReminderOffset.ONE_DAY) }
    var priority by remember { mutableStateOf(ChecklistItem.Priority.NORMAL) }
    var category by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Item") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.padding(8.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.padding(8.dp))

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.padding(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = hasDueDate,
                        onCheckedChange = {
                            hasDueDate = it
                            if (it && dueDate == null) {
                                dueDate = System.currentTimeMillis() + 3_600_000L
                            }
                        }
                    )
                    Text("Set Due Date")
                }

                if (hasDueDate) {
                    Spacer(modifier = Modifier.padding(4.dp))
                    OutlinedButton(
                        onClick = {
                            val cal = java.util.Calendar.getInstance()
                            dueDate?.let { cal.timeInMillis = it }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(java.util.Calendar.YEAR, year)
                                    cal.set(java.util.Calendar.MONTH, month)
                                    cal.set(java.util.Calendar.DAY_OF_MONTH, day)
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
                                            cal.set(java.util.Calendar.MINUTE, minute)
                                            cal.set(java.util.Calendar.SECOND, 0)
                                            dueDate = cal.timeInMillis
                                        },
                                        cal.get(java.util.Calendar.HOUR_OF_DAY),
                                        cal.get(java.util.Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH),
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(dueDate?.let { "Due: ${formatDate(it)}" } ?: "Pick Date & Time")
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val values = ChecklistItem.ReminderOffset.values()
                                val nextIndex = (values.indexOf(reminderOffset) + 1) % values.size
                                reminderOffset = values[nextIndex]
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Remind Me:")
                        Text(reminderOffset.label, style = TimerAppTypography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.padding(8.dp))

                // Priority selection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Priority:")
                    ChecklistItem.Priority.values().forEach { p ->
                        Text(
                            text = p.label,
                            color = if (priority == p) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (priority == p) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .background(
                                    color = if (priority == p) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { priority = p }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, notes, if (hasDueDate) dueDate else null, reminderOffset, priority, category.ifBlank { null })
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}