package com.mehan.autosound.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehan.autosound.ui.theme.*
import java.util.UUID

enum class SoundMode(val label: String, val icon: ImageVector) {
    SILENT("Silent", Icons.AutoMirrored.Filled.VolumeOff),
    VIBRATE("Vibrate", Icons.Default.Vibration),
    SOUND("Sound", Icons.AutoMirrored.Filled.VolumeUp)
}

data class Schedule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: SoundMode,
    val startTime: String,
    val endTime: String,
    val selectedDays: Set<Int>,
    val enabled: Boolean = true
)

@Composable
fun ScheduleListScreen(
    schedules: List<Schedule>,
    onAddClick: () -> Unit,
    onToggleSchedule: (Schedule) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit
) {
    var scheduleToDelete by remember { mutableStateOf<Schedule?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ClockPrimary, ClockSecondary)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(64.dp))
            
            Text(
                text = "Schedules",
                color = ClockText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Manage your sound automations",
                color = ClockText.copy(alpha = 0.6f),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (schedules.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No schedules yet. Tap + to add one.",
                        color = ClockText.copy(alpha = 0.4f),
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(schedules, key = { it.id }) { schedule ->
                        ScheduleItem(
                            schedule = schedule,
                            onToggle = { onToggleSchedule(schedule) },
                            onDelete = { scheduleToDelete = schedule }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(32.dp),
            containerColor = ClockAccent,
            contentColor = ClockPrimary,
            shape = CircleShape
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Schedule")
        }

        if (scheduleToDelete != null) {
            AlertDialog(
                onDismissRequest = { scheduleToDelete = null },
                containerColor = ClockSecondary,
                titleContentColor = ClockText,
                textContentColor = ClockText.copy(alpha = 0.7f),
                title = {
                    Text(text = "Delete Schedule", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(text = "Are you sure you want to delete \"${scheduleToDelete?.name}\"? This action cannot be undone.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scheduleToDelete?.let { onDeleteSchedule(it) }
                            scheduleToDelete = null
                        }
                    ) {
                        Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { scheduleToDelete = null }) {
                        Text("Cancel", color = ClockText)
                    }
                },
                shape = RoundedCornerShape(28.dp)
            )
        }
    }
}

@Composable
fun ScheduleItem(
    schedule: Schedule,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = ClockSecondary.copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, ClockText.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ClockAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = schedule.mode.icon,
                            contentDescription = null,
                            tint = ClockAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = schedule.name,
                            color = ClockText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${schedule.startTime} - ${schedule.endTime} • ${schedule.mode.label}",
                            color = ClockAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ClockPrimary,
                        checkedTrackColor = ClockAccent,
                        uncheckedThumbColor = ClockText.copy(alpha = 0.5f),
                        uncheckedTrackColor = ClockSecondary
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEachIndexed { index, day ->
                    val isSelected = schedule.selectedDays.contains(index)
                    Text(
                        text = day,
                        color = if (isSelected) ClockAccent else ClockText.copy(alpha = 0.3f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color.Red.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onDelete() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScheduleScreen(
    onSave: (Schedule) -> Unit,
    onBack: () -> Unit
) {
    var scheduleName by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(SoundMode.SILENT) }
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    var startTime by remember { mutableStateOf("10:00 AM") }
    var endTime by remember { mutableStateOf("07:00 PM") }

    var showTimePicker by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf(true) }

    val timePickerState = rememberTimePickerState(
        initialHour = 10,
        initialMinute = 0,
        is24Hour = false
    )

    val days = listOf("M", "T", "W", "T", "F", "S", "S")

    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amPm = if (timePickerState.hour < 12) "AM" else "PM"
                        val h = if (timePickerState.hour % 12 == 0) 12 else timePickerState.hour % 12
                        val formattedTime = "${h.toString().padStart(2, '0')}:${timePickerState.minute.toString().padStart(2, '0')} $amPm"
                        if (pickingStartTime) {
                            startTime = formattedTime
                        } else {
                            endTime = formattedTime
                        }
                        showTimePicker = false
                    }
                ) {
                    Text("OK", color = ClockAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = ClockText)
                }
            }
        ) {
            TimePicker(
                state = timePickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = ClockSecondary,
                    clockDialSelectedContentColor = ClockPrimary,
                    clockDialUnselectedContentColor = ClockText,
                    selectorColor = ClockAccent,
                    periodSelectorSelectedContainerColor = ClockAccent,
                    periodSelectorUnselectedContainerColor = ClockSecondary,
                    periodSelectorSelectedContentColor = ClockPrimary,
                    periodSelectorUnselectedContentColor = ClockText,
                    timeSelectorSelectedContainerColor = ClockAccent,
                    timeSelectorUnselectedContainerColor = ClockSecondary,
                    timeSelectorSelectedContentColor = ClockPrimary,
                    timeSelectorUnselectedContentColor = ClockText
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ClockPrimary, ClockSecondary)
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClockText)
            }
            
            Text(
                text = "New Schedule",
                color = ClockText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            // Name Input
            TextField(
                value = scheduleName,
                onValueChange = { scheduleName = it },
                label = { Text("Schedule Name", color = ClockText.copy(alpha = 0.5f)) },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = ClockSecondary.copy(alpha = 0.4f),
                    unfocusedContainerColor = ClockSecondary.copy(alpha = 0.4f),
                    focusedTextColor = ClockText,
                    unfocusedTextColor = ClockText,
                    cursorColor = ClockAccent,
                    focusedIndicatorColor = ClockAccent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Sound Mode Selection
            Text(
                text = "Sound Mode",
                color = ClockText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoundMode.values().forEach { mode ->
                    ModeCard(
                        mode = mode,
                        isSelected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Time Selection
            Text(
                text = "Time Range",
                color = ClockText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TimeBox(
                    label = "From", 
                    time = startTime, 
                    onClick = { 
                        pickingStartTime = true
                        showTimePicker = true 
                    },
                    modifier = Modifier.weight(1f)
                )
                TimeBox(
                    label = "To", 
                    time = endTime, 
                    onClick = { 
                        pickingStartTime = false
                        showTimePicker = true 
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Day Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Repeat",
                    color = ClockText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (selectedDays.size == 7) "Everyday" else "Custom",
                    color = ClockAccent,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable {
                        selectedDays = if (selectedDays.size == 7) emptySet() else (0..6).toSet()
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEachIndexed { index, day ->
                    DayCircle(
                        day = day,
                        isSelected = selectedDays.contains(index),
                        onClick = {
                            selectedDays = if (selectedDays.contains(index)) {
                                selectedDays - index
                            } else {
                                selectedDays + index
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    onSave(Schedule(
                        name = if (scheduleName.isBlank()) "Untitled" else scheduleName,
                        mode = selectedMode,
                        startTime = startTime,
                        endTime = endTime,
                        selectedDays = selectedDays
                    ))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClockAccent),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Save Schedule",
                    color = ClockPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ModeCard(
    mode: SoundMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        if (isSelected) ClockAccent else ClockSecondary.copy(alpha = 0.5f), label = ""
    )
    val contentColor by animateColorAsState(
        if (isSelected) ClockPrimary else ClockText, label = ""
    )
    val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, label = "")

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = mode.icon,
            contentDescription = mode.label,
            tint = contentColor,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mode.label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun TimeBox(label: String, time: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable { onClick() }) {
        Text(text = label, color = ClockText.copy(alpha = 0.5f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ClockSecondary.copy(alpha = 0.5f))
                .padding(16.dp)
        ) {
            Text(text = time, color = ClockText, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable (() -> Unit),
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        containerColor = ClockSecondary,
        titleContentColor = ClockText,
        textContentColor = ClockText,
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                content()
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun DayCircle(day: String, isSelected: Boolean, onClick: () -> Unit) {
    val backgroundColor by animateColorAsState(
        if (isSelected) ClockAccent else Color.Transparent, label = ""
    )
    val contentColor by animateColorAsState(
        if (isSelected) ClockPrimary else ClockText, label = ""
    )
    val borderStroke = if (isSelected) null else BorderStroke(1.dp, ClockText.copy(alpha = 0.2f))

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .then(
                if (borderStroke != null) Modifier.border(borderStroke, CircleShape) else Modifier
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}
