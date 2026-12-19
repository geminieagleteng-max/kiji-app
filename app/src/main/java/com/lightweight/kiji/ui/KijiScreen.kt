package com.lightweight.kiji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightweight.kiji.model.CalendarMonth
import com.lightweight.kiji.model.ChecklistTask
import com.lightweight.kiji.model.DailyNote
import com.lightweight.kiji.model.KijiCategory
import com.lightweight.kiji.model.KijiDateUtils
import com.lightweight.kiji.model.NoteCheckItem
import com.lightweight.kiji.ui.components.SeriesAlertDialog
import com.lightweight.kiji.ui.components.SeriesEmptyState
import com.lightweight.kiji.ui.components.SeriesFilterChipRow
import com.lightweight.kiji.ui.components.SeriesFullScreenDetailDialog
import com.lightweight.kiji.ui.components.SeriesHeader
import com.lightweight.kiji.ui.components.SeriesHeaderPill
import com.lightweight.kiji.ui.components.SeriesListCard
import com.lightweight.kiji.ui.components.SeriesOutlinedButton
import com.lightweight.kiji.ui.components.SeriesPrimaryButton
import com.lightweight.kiji.ui.components.SeriesSearchField
import com.lightweight.kiji.ui.components.SeriesSectionCard
import com.lightweight.kiji.ui.components.SeriesSplashOverlay
import com.lightweight.kiji.ui.components.SeriesStatusBadge
import com.lightweight.kiji.ui.components.SeriesStatusBanner
import com.lightweight.kiji.ui.components.SeriesTabSwitcher
import com.lightweight.kiji.ui.components.SeriesTag
import com.lightweight.kiji.ui.theme.SeriesAccent
import com.lightweight.kiji.ui.theme.SeriesDimens
import com.lightweight.kiji.ui.theme.SeriesShapes
import com.lightweight.kiji.ui.theme.SeriesTheme

@Composable
fun KijiScreen(viewModel: KijiViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = SeriesTheme.colors

    var showSplash by remember { mutableStateOf(true) }
    var detailNoteId by remember { mutableStateOf<String?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val detailNote = detailNoteId?.let { id -> state.notes.firstOrNull { it.id == id } }

    Scaffold(
        containerColor = colors.paperBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = SeriesDimens.ScreenHorizontalPadding)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            SeriesHeader(
                trailing = {
                    SeriesHeaderPill(
                        label = "主題色",
                        icon = Icons.Outlined.Palette,
                        active = false,
                        onClick = { showThemeDialog = true }
                    )
                    SeriesStatusBadge(
                        text = if (state.pendingTaskCount > 0) "待辦 ${state.pendingTaskCount}" else "已清空",
                        highlighted = state.pendingTaskCount > 0
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))

            SeriesTabSwitcher(
                tabs = listOf(
                    if (state.pendingTaskCount > 0) "清單 (${state.pendingTaskCount})" else "清單",
                    "日曆",
                    "記事 (${state.notes.size})",
                    if (state.editingNoteId != null) "編輯" else "寫記事"
                ),
                selectedIndex = state.activeTab,
                onSelect = viewModel::selectTab
            )

            state.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                SeriesStatusBanner(message = msg)
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (state.activeTab) {
                0 -> ChecklistTab(
                    state = state,
                    onQuickTextChange = viewModel::updateQuickTaskText,
                    onQuickCategoryChange = viewModel::updateQuickTaskCategory,
                    onAddQuickTask = viewModel::addQuickTask,
                    onCategoryFilterChange = viewModel::setTaskCategoryFilter,
                    onToggleHideCompleted = viewModel::toggleHideCompletedTasks,
                    onToggleDone = viewModel::toggleTaskDone,
                    onDeleteTask = viewModel::deleteTask,
                    onClearCompleted = viewModel::clearCompletedTasks
                )
                1 -> CalendarTab(
                    state = state,
                    onPrevMonth = viewModel::prevCalendarMonth,
                    onNextMonth = viewModel::nextCalendarMonth,
                    onJumpToday = viewModel::jumpToToday,
                    onSelectDate = viewModel::selectCalendarDate,
                    onOpenDetail = { detailNoteId = it.id },
                    onAddNoteForDate = { viewModel.startNewNoteForDate(state.selectedDateKey, returnTab = 1) }
                )
                2 -> NotesListTab(
                    notes = state.filteredNotes,
                    searchQuery = state.noteSearchQuery,
                    categoryFilter = state.noteCategoryFilter,
                    onSearchChange = viewModel::setNoteSearchQuery,
                    onCategoryChange = viewModel::setNoteCategoryFilter,
                    onOpenDetail = { detailNoteId = it.id },
                    onGoWrite = {
                        viewModel.startNewNoteForDate(KijiDateUtils.todayDateKey(), returnTab = 2)
                    }
                )
                else -> NoteEditorTab(
                    state = state,
                    onTitleChange = viewModel::updateDraftTitle,
                    onBodyChange = viewModel::updateDraftBody,
                    onCategoryChange = viewModel::updateDraftCategory,
                    onDateChange = viewModel::updateDraftDateKey,
                    onTogglePinned = viewModel::toggleDraftPinned,
                    onNewSubTextChange = viewModel::updateDraftNewSubText,
                    onAddSubItem = viewModel::addDraftSubItem,
                    onRemoveSubItem = viewModel::removeDraftSubItem,
                    onCancelEdit = {
                        val backTab = state.returnTabAfterEditor
                        viewModel.clearDraft()
                        viewModel.selectTab(backTab)
                    },
                    onSave = viewModel::saveDraftNote
                )
            }
        }
    }

    detailNote?.let { note ->
        NoteDetailDialog(
            note = note,
            onToggleSubItem = { subId -> viewModel.toggleNoteSubItem(note.id, subId) },
            onTogglePin = { viewModel.toggleNotePinned(note.id) },
            onEdit = {
                detailNoteId = null
                viewModel.startEditingNote(note)
            },
            onDelete = {
                viewModel.deleteNote(note.id)
                detailNoteId = null
            },
            onDismiss = { detailNoteId = null }
        )
    }

    if (showThemeDialog) {
        SeriesAlertDialog(
            title = "切換系列印章色",
            icon = Icons.Outlined.Palette,
            confirmText = "完成",
            dismissText = "關閉",
            onConfirm = { showThemeDialog = false },
            onDismiss = { showThemeDialog = false }
        ) {
            Text(
                text = "選擇一款無印日式印章色作為《記日 KIJI》的主題色，設定會自動儲存在本機：",
                color = colors.inkSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeriesAccent.entries.forEach { accent ->
                    val selected = accent == state.accent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .background(accent.primary, SeriesShapes.Badge)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.inkPrimary else colors.hairline,
                                shape = SeriesShapes.Badge
                            )
                            .clickable { viewModel.selectAccent(accent) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    SeriesSplashOverlay(
        visible = showSplash,
        onFinished = { showSplash = false }
    )
}

@Composable
private fun ChecklistTab(
    state: KijiUiState,
    onQuickTextChange: (String) -> Unit,
    onQuickCategoryChange: (KijiCategory) -> Unit,
    onAddQuickTask: () -> Unit,
    onCategoryFilterChange: (KijiCategory?) -> Unit,
    onToggleHideCompleted: () -> Unit,
    onToggleDone: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit
) {
    val colors = SeriesTheme.colors

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick add bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardBg, SeriesShapes.Card)
                .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Card)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.quickTaskText,
                    onValueChange = onQuickTextChange,
                    placeholder = { Text("輸入日常待辦，按 + 立即加入…", fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddQuickTask() }),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(colors.accent, SeriesShapes.Button)
                        .clickable { onAddQuickTask() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "新增待辦",
                        tint = Color.White
                    )
                }
            }
            SeriesFilterChipRow(
                items = KijiCategory.entries,
                selectedItem = state.quickTaskCategory,
                labelOf = { it.label },
                onSelect = { selected -> if (selected != null) onQuickCategoryChange(selected) },
                allLabel = null
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter & actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.hideCompletedTasks,
                onClick = onToggleHideCompleted,
                label = { Text("只看未完成", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accent
                )
            )
            if (state.completedTaskCount > 0) {
                TextButton(
                    onClick = onClearCompleted,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "清除已完成 (${state.completedTaskCount})",
                        color = colors.inkSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        SeriesFilterChipRow(
            items = KijiCategory.entries,
            selectedItem = state.taskCategoryFilter,
            labelOf = { it.label },
            onSelect = onCategoryFilterChange,
            allLabel = "全部分類"
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (state.filteredTasks.isEmpty()) {
            SeriesEmptyState(
                title = if (state.tasks.isEmpty()) "還沒有待辦事項" else "這個分類目前都清空了",
                subtitle = "在上方輸入框寫下今天要做的事吧",
                icon = Icons.Outlined.CheckCircleOutline
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.filteredTasks, key = { it.id }) { task ->
                    ChecklistTaskRow(
                        task = task,
                        onToggle = { onToggleDone(task.id) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistTaskRow(
    task: ChecklistTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SeriesTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (task.isDone) colors.paperBg else colors.cardBg, SeriesShapes.Card)
            .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Card)
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MujiCheckBox(checked = task.isDone)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.text,
                color = if (task.isDone) colors.inkMuted else colors.inkPrimary,
                fontSize = 14.sp,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            SeriesTag(text = task.category.label)
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "刪除",
                tint = colors.inkMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MujiCheckBox(checked: Boolean) {
    val colors = SeriesTheme.colors
    Box(
        modifier = Modifier
            .size(20.dp)
            .background(
                if (checked) colors.accent else colors.cardBg,
                SeriesShapes.Badge
            )
            .border(
                width = 1.5.dp,
                color = if (checked) colors.accent else colors.inkMuted,
                shape = SeriesShapes.Badge
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun CalendarTab(
    state: KijiUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenDetail: (DailyNote) -> Unit,
    onAddNoteForDate: () -> Unit
) {
    val colors = SeriesTheme.colors
    val todayKey = remember { KijiDateUtils.todayDateKey() }
    val dayNotes = state.notesForSelectedDate

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            MujiMonthCalendarCard(
                month = state.calendarMonth,
                selectedDateKey = state.selectedDateKey,
                todayDateKey = todayKey,
                notesCountByDate = state.notesCountByDate,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth,
                onJumpToday = onJumpToday,
                onSelectDate = onSelectDate
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = KijiDateUtils.formatDisplayDate(state.selectedDateKey),
                        color = colors.inkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (dayNotes.isEmpty()) "尚無記事" else "共 ${dayNotes.size} 篇記事",
                        color = colors.inkMuted,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .background(colors.accent, SeriesShapes.CompactButton)
                        .clickable { onAddNoteForDate() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "寫這天",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (dayNotes.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.cardBg, SeriesShapes.Card)
                        .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Card)
                        .padding(vertical = 26.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "這天還沒有記事",
                        color = colors.inkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "點右上角「寫這天」留下當日紀錄或待辦",
                        color = colors.inkMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(dayNotes, key = { it.id }) { note ->
                val metaParts = buildList {
                    if (note.isPinned) add("置頂")
                    if (note.hasChecklist) add("清單 ${note.doneChecklistCount}/${note.checklist.size}")
                    add(note.formattedTime())
                }
                val previewText = note.body.ifBlank {
                    note.checklist.joinToString(" · ") { it.text }
                }
                SeriesListCard(
                    title = note.title,
                    tag = note.category.label,
                    metaText = metaParts.joinToString(" · "),
                    subtitle = previewText,
                    highlightMeta = note.isPinned,
                    onClick = { onOpenDetail(note) }
                )
            }
        }
    }
}

@Composable
private fun MujiMonthCalendarCard(
    month: CalendarMonth,
    selectedDateKey: String,
    todayDateKey: String,
    notesCountByDate: Map<String, Int>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val colors = SeriesTheme.colors
    val weekdays = listOf("日", "一", "二", "三", "四", "五", "六")
    val offset = month.firstDayOfWeekOffset()
    val daysInMonth = month.daysInMonth()
    val totalCells = ((offset + daysInMonth + 6) / 7) * 7
    val rowCount = totalCells / 7
    val isCurrentMonthAndToday = month == CalendarMonth.current() && selectedDateKey == todayDateKey

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.cardBg, SeriesShapes.Card)
            .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Card)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Month navigation row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "上個月",
                    tint = colors.inkPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = month.label(),
                    color = colors.inkPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
                if (!isCurrentMonthAndToday) {
                    Box(
                        modifier = Modifier
                            .background(colors.accentSoft, SeriesShapes.MicroTag)
                            .clickable { onJumpToday() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "今天",
                            color = colors.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "下個月",
                    tint = colors.inkPrimary
                )
            }
        }

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    color = if (idx == 0 || idx == 6) colors.accent.copy(alpha = 0.7f) else colors.inkMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(SeriesDimens.HairlineWidth)
                .background(colors.hairline)
        )

        // Calendar grid rows
        for (row in 0 until rowCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - offset + 1
                    if (day !in 1..daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(40.dp))
                    } else {
                        val dateKey = KijiDateUtils.dateKeyOf(month.year, month.month, day)
                        val isSelected = dateKey == selectedDateKey
                        val isToday = dateKey == todayDateKey
                        val noteCount = notesCountByDate[dateKey] ?: 0

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .background(
                                    color = when {
                                        isSelected -> colors.accent
                                        isToday -> colors.accentSoft
                                        else -> Color.Transparent
                                    },
                                    shape = SeriesShapes.Badge
                                )
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(
                                            SeriesDimens.HairlineWidth,
                                            colors.accent.copy(alpha = 0.45f),
                                            SeriesShapes.Badge
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectDate(dateKey) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = day.toString(),
                                    color = when {
                                        isSelected -> Color.White
                                        isToday -> colors.accent
                                        else -> colors.inkPrimary
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                if (noteCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .background(
                                                color = if (isSelected) Color.White else colors.accent,
                                                shape = CircleShape
                                            )
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesListTab(
    notes: List<DailyNote>,
    searchQuery: String,
    categoryFilter: KijiCategory?,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (KijiCategory?) -> Unit,
    onOpenDetail: (DailyNote) -> Unit,
    onGoWrite: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SeriesSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = "搜尋記事標題、內文或子清單…"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SeriesFilterChipRow(
            items = KijiCategory.entries,
            selectedItem = categoryFilter,
            labelOf = { it.label },
            onSelect = onCategoryChange
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (notes.isEmpty()) {
            SeriesEmptyState(
                title = "還沒有日常記事",
                subtitle = "記下生活靈感、採買清單或每日小結",
                actionLabel = "寫第一篇記事",
                onAction = onGoWrite
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    val metaParts = buildList {
                        add(KijiDateUtils.formatShortDate(note.dateKey))
                        if (note.isPinned) add("置頂")
                        if (note.hasChecklist) add("清單 ${note.doneChecklistCount}/${note.checklist.size}")
                    }
                    val previewText = note.body.ifBlank {
                        note.checklist.joinToString(" · ") { it.text }
                    }
                    SeriesListCard(
                        title = note.title,
                        tag = note.category.label,
                        metaText = metaParts.joinToString(" · "),
                        subtitle = previewText,
                        highlightMeta = note.isPinned,
                        onClick = { onOpenDetail(note) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEditorTab(
    state: KijiUiState,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onCategoryChange: (KijiCategory) -> Unit,
    onDateChange: (String) -> Unit,
    onTogglePinned: () -> Unit,
    onNewSubTextChange: (String) -> Unit,
    onAddSubItem: () -> Unit,
    onRemoveSubItem: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onSave: () -> Unit
) {
    val colors = SeriesTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = state.draftTitle,
            onValueChange = onTitleChange,
            label = { Text("記事標題") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Date selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.cardBg, SeriesShapes.Card)
                .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Card)
                .clickable { showDatePicker = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "記事日期：${KijiDateUtils.formatDisplayDate(state.draftDateKey)}",
                    color = colors.inkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "切換",
                color = colors.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.draftPinned,
                onClick = onTogglePinned,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = { Text(if (state.draftPinned) "已置頂" else "置頂", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.accentSoft,
                    selectedLabelColor = colors.accent,
                    selectedLeadingIconColor = colors.accent
                )
            )
            Box(modifier = Modifier.weight(1f)) {
                SeriesFilterChipRow(
                    items = KijiCategory.entries,
                    selectedItem = state.draftCategory,
                    labelOf = { it.label },
                    onSelect = { selected -> if (selected != null) onCategoryChange(selected) },
                    allLabel = null
                )
            }
        }

        OutlinedTextField(
            value = state.draftBody,
            onValueChange = onBodyChange,
            label = { Text("記事內容（選填）") },
            minLines = 4,
            maxLines = 10,
            modifier = Modifier.fillMaxWidth()
        )

        // Sub-checklist builder
        SeriesSectionCard(title = "附帶檢查清單（選填）") {
            state.draftSubItems.forEach { sub ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.paperBg, SeriesShapes.Badge)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MujiCheckBox(checked = sub.isDone)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sub.text,
                        color = colors.inkPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onRemoveSubItem(sub.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "移除項目",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.draftNewSubText,
                    onValueChange = onNewSubTextChange,
                    placeholder = { Text("新增一筆子清單項目…", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddSubItem() }),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.accentSoft, SeriesShapes.Button)
                        .border(SeriesDimens.HairlineWidth, colors.accent.copy(alpha = 0.3f), SeriesShapes.Button)
                        .clickable { onAddSubItem() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "加入子項目",
                        tint = colors.accent
                    )
                }
            }
        }

        SeriesPrimaryButton(
            text = if (state.editingNoteId != null) "儲存變更" else "存入記事本",
            onClick = onSave
        )

        if (state.editingNoteId != null) {
            SeriesOutlinedButton(
                text = "取消編輯",
                onClick = onCancelEdit
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showDatePicker) {
        var pickerMonth by remember(state.draftDateKey) {
            mutableStateOf(CalendarMonth.fromDateKey(state.draftDateKey))
        }
        val todayKey = remember { KijiDateUtils.todayDateKey() }

        SeriesAlertDialog(
            title = "選擇記事日期",
            icon = Icons.Outlined.CalendarMonth,
            confirmText = "完成",
            dismissText = "關閉",
            onConfirm = { showDatePicker = false },
            onDismiss = { showDatePicker = false }
        ) {
            MujiMonthCalendarCard(
                month = pickerMonth,
                selectedDateKey = state.draftDateKey,
                todayDateKey = todayKey,
                notesCountByDate = state.notesCountByDate,
                onPrevMonth = { pickerMonth = pickerMonth.prevMonth() },
                onNextMonth = { pickerMonth = pickerMonth.nextMonth() },
                onJumpToday = {
                    pickerMonth = CalendarMonth.current()
                    onDateChange(todayKey)
                },
                onSelectDate = { picked ->
                    onDateChange(picked)
                    showDatePicker = false
                }
            )
        }
    }
}

@Composable
private fun NoteDetailDialog(
    note: DailyNote,
    onToggleSubItem: (String) -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SeriesTheme.colors

    SeriesFullScreenDetailDialog(
        title = note.title,
        tag = note.category.label,
        onDismiss = onDismiss,
        trailingAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "置頂",
                        tint = if (note.isPinned) colors.accent else colors.inkMuted
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "編輯",
                        tint = colors.inkPrimary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "刪除",
                        tint = colors.inkMuted
                    )
                }
            }
        }
    ) {
        Text(
            text = "日期：${KijiDateUtils.formatDisplayDate(note.dateKey)} · 更新：${note.formattedTime()}${if (note.isPinned) " · 已置頂" else ""}",
            color = colors.inkMuted,
            fontSize = 11.sp
        )

        if (note.body.isNotBlank()) {
            SeriesSectionCard(title = "一、記事內文") {
                Text(
                    text = note.body,
                    color = colors.inkPrimary,
                    fontSize = 15.sp,
                    lineHeight = 24.sp
                )
            }
        }

        if (note.hasChecklist) {
            SeriesSectionCard(
                title = "二、檢查清單 (${note.doneChecklistCount}/${note.checklist.size})"
            ) {
                note.checklist.forEach { sub: NoteCheckItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (sub.isDone) colors.paperBg else colors.cardBg,
                                SeriesShapes.Badge
                            )
                            .border(SeriesDimens.HairlineWidth, colors.hairline, SeriesShapes.Badge)
                            .clickable { onToggleSubItem(sub.id) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MujiCheckBox(checked = sub.isDone)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = sub.text,
                            color = if (sub.isDone) colors.inkMuted else colors.inkPrimary,
                            fontSize = 14.sp,
                            textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
