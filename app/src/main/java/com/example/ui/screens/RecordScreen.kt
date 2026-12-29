package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CheckInRecord
import com.example.data.model.MoodType
import com.example.data.model.TaskCategory
import com.example.ui.components.CategoryBadge
import com.example.ui.components.LocalDrawableAsyncImage
import com.example.ui.components.RecordEditorDialog
import com.example.ui.components.dotGridBackground
import com.example.ui.state.JournalUiState
import com.example.util.DateUtils
import java.io.File

@Composable
fun RecordScreen(
    state: JournalUiState,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onToggleDateFilter: (String) -> Unit,
    onViewPhoto: (CheckInRecord) -> Unit,
    onAttachPhoto: (CheckInRecord) -> Unit,
    onUpdateRecord: (CheckInRecord, String, TaskCategory, MoodType, String) -> Unit,
    onDeleteRecord: (CheckInRecord) -> Unit,
    onGoCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    var editingRecord by remember { mutableStateOf<CheckInRecord?>(null) }
    var deletingRecord by remember { mutableStateOf<CheckInRecord?>(null) }

    val lastSevenDays = remember { DateUtils.lastSevenDayKeys() }

    val filteredRecords = remember(
        state.records,
        state.selectedCategoryFilter,
        state.selectedDateFilter,
    ) {
        state.records.filter { record ->
            val matchCat = state.selectedCategoryFilter == null ||
                record.categoryId == state.selectedCategoryFilter.id
            val matchDate = state.selectedDateFilter == null ||
                record.dateKey == state.selectedDateFilter
            matchCat && matchDate
        }
    }

    val groupedByDate = remember(filteredRecords) {
        filteredRecords.groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dotGridBackground(isDark = isDark),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.record_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // Stats Overview Grid
            item(key = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.CalendarMonth,
                            label = stringResource(R.string.record_stat_days),
                            value = "${state.stats.totalDays} 天",
                            accent = MaterialTheme.colorScheme.secondary,
                            bg = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.Star,
                            label = stringResource(R.string.record_stat_points),
                            value = "${state.stats.totalPoints} 分",
                            accent = MaterialTheme.colorScheme.tertiary,
                            bg = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = stringResource(R.string.record_stat_streak),
                            value = "${state.stats.currentStreak} 天",
                            accent = MaterialTheme.colorScheme.primary,
                            bg = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.TrendingUp,
                            label = stringResource(R.string.record_stat_today_rate),
                            value = if (state.stats.todayTotalPlans == 0) "--" else "${state.stats.todayRatePercent}%",
                            accent = Color(0xFF6366F1),
                            bg = if (isDark) Color(0xFF2B2D4E) else Color(0xFFEDEEFF),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 7-Day Footprint Strip (Interactive Date Filter)
            item(key = "week_strip") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.record_week_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (state.selectedDateFilter != null) {
                                TextButton(
                                    onClick = { onToggleDateFilter(state.selectedDateFilter) },
                                ) {
                                    Text(stringResource(R.string.record_filter_all))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            lastSevenDays.forEach { dayKey ->
                                val count = state.recordCountsByDay[dayKey] ?: 0
                                val isSelected = state.selectedDateFilter == dayKey
                                val isToday = dayKey == state.todayKey

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                count > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else -> Color.Transparent
                                            },
                                        )
                                        .clickable { onToggleDateFilter(dayKey) }
                                        .padding(vertical = 8.dp)
                                        .testTag("week_day_$dayKey"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = DateUtils.formatShortWeekLabel(dayKey),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    Text(
                                        text = DateUtils.formatDayNumber(dayKey),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = if (isToday || count > 0) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected && count > 0 -> Color.White
                                                    count > 0 -> MaterialTheme.colorScheme.primary
                                                    else -> Color.Transparent
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Filters
            item(key = "cat_filters") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedCategoryFilter == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text(stringResource(R.string.record_filter_all)) },
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategoryFilter == cat,
                            onClick = {
                                onCategoryFilterChange(
                                    if (state.selectedCategoryFilter == cat) null else cat,
                                )
                            },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            // Empty states
            if (state.records.isEmpty()) {
                item(key = "empty_all") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LocalDrawableAsyncImage(
                                drawableRes = R.drawable.img_empty_records,
                                contentDescription = stringResource(R.string.record_empty_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(168.dp)
                                    .clip(RoundedCornerShape(24.dp)),
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.record_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.record_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onGoCheckIn,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("record_empty_go_checkin_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.record_empty_cta))
                            }
                        }
                    }
                }
            } else if (groupedByDate.isEmpty()) {
                item(key = "empty_filter") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.record_filter_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                groupedByDate.forEach { (dateKey, dayRecords) ->
                    item(key = "date_$dateKey") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateUtils.friendlyDateLabel(dateKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.record_day_count_format, dayRecords.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    items(dayRecords, key = { "record_${it.id}" }) { record ->
                        JournalRecordCard(
                            record = record,
                            onViewPhoto = { onViewPhoto(record) },
                            onAttachPhoto = { onAttachPhoto(record) },
                            onEdit = { editingRecord = record },
                            onDelete = { deletingRecord = record },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    editingRecord?.let { target ->
        RecordEditorDialog(
            record = target,
            onDismiss = { editingRecord = null },
            onSave = { title, cat, mood, note ->
                onUpdateRecord(target, title, cat, mood, note)
                editingRecord = null
            },
        )
    }

    deletingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text(stringResource(R.string.record_delete_title)) },
            text = { Text(stringResource(R.string.record_delete_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(target)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun StatMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun JournalRecordCard(
    record: CheckInRecord,
    onViewPhoto: () -> Unit,
    onAttachPhoto: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val category = TaskCategory.fromId(record.categoryId)
    val mood = MoodType.fromId(record.moodId)
    val photoFile = record.photoPath?.let { File(it) }
    val hasPhoto = photoFile != null && photoFile.exists()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Polaroid Thumbnail (click to view full photo or attach one)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(category.softBgColor)
                    .clickable(onClick = if (hasPhoto) onViewPhoto else onAttachPhoto)
                    .testTag("record_photo_${record.id}"),
                contentAlignment = Alignment.Center,
            ) {
                if (hasPhoto) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = record.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = stringResource(R.string.home_snack_add_photo),
                            tint = category.accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "补照片",
                            style = MaterialTheme.typography.labelSmall,
                            color = category.accentColor,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryBadge(category = category)
                    Text(
                        text = "${DateUtils.formatTime(record.timestamp)} · +1分",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (record.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = mood.icon,
                            contentDescription = null,
                            tint = mood.tint,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("record_edit_${record.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("record_delete_${record.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
