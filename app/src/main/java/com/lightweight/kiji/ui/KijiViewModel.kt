package com.lightweight.kiji.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lightweight.kiji.data.KijiRepository
import com.lightweight.kiji.data.KijiSnapshot
import com.lightweight.kiji.model.CalendarMonth
import com.lightweight.kiji.model.ChecklistTask
import com.lightweight.kiji.model.DailyNote
import com.lightweight.kiji.model.IdeaCategory
import com.lightweight.kiji.model.InspirationItem
import com.lightweight.kiji.model.KijiCategory
import com.lightweight.kiji.model.KijiDateUtils
import com.lightweight.kiji.model.NoteCheckItem
import com.lightweight.kiji.ui.theme.SeriesAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KijiUiState(
    val activeTab: Int = 0, // 0 = 日曆 (預設首頁), 1 = 待辦, 2 = 靈感集
    val accent: SeriesAccent = SeriesAccent.MUJI_CRIMSON,
    val tasks: List<ChecklistTask> = emptyList(),
    val notes: List<DailyNote> = emptyList(),
    val ideas: List<InspirationItem> = emptyList(),

    // Tab 0: Calendar state
    val calendarMonth: CalendarMonth = CalendarMonth.current(),
    val selectedDateKey: String = KijiDateUtils.todayDateKey(),

    // Tab 1: Checklist state
    val quickTaskText: String = "",
    val taskCategoryFilter: KijiCategory? = null,
    val hideCompletedTasks: Boolean = false,

    // Tab 2: Ideas state
    val ideaCategoryFilter: IdeaCategory? = null,
    val isIdeaDialogOpen: Boolean = false,
    val editingIdeaId: String? = null,
    val draftIdeaContent: String = "",
    val draftIdeaCategory: IdeaCategory = IdeaCategory.SPARK,

    // All-notes search dialog state
    val noteSearchQuery: String = "",
    val noteCategoryFilter: KijiCategory? = null,

    // Full-screen Note Editor dialog state
    val isEditorOpen: Boolean = false,
    val editingNoteId: String? = null,
    val draftTitle: String = "",
    val draftBody: String = "",
    val draftCategory: KijiCategory = KijiCategory.LIFE,
    val draftDateKey: String = KijiDateUtils.todayDateKey(),
    val draftPinned: Boolean = false,
    val draftSubItems: List<NoteCheckItem> = emptyList(),
    val draftNewSubText: String = "",

    val statusMessage: String? = null
) {
    val pendingTaskCount: Int get() = tasks.count { !it.isDone }
    val completedTaskCount: Int get() = tasks.count { it.isDone }

    val notesCountByDate: Map<String, Int>
        get() = notes.groupingBy { it.dateKey }.eachCount()

    val notesForSelectedDate: List<DailyNote>
        get() = notes
            .filter { it.dateKey == selectedDateKey }
            .sortedWith(compareByDescending<DailyNote> { it.isPinned }.thenByDescending { it.updatedAt })

    val filteredIdeas: List<InspirationItem>
        get() = ideas
            .filter { idea -> ideaCategoryFilter == null || idea.category == ideaCategoryFilter }
            .sortedByDescending { it.createdAt }

    val filteredTasks: List<ChecklistTask>
        get() = tasks
            .filter { task ->
                val matchCat = taskCategoryFilter == null || task.category == taskCategoryFilter
                val matchDone = !hideCompletedTasks || !task.isDone
                matchCat && matchDone
            }
            .sortedWith(compareBy<ChecklistTask> { it.isDone }.thenByDescending { it.createdAt })

    val filteredNotes: List<DailyNote>
        get() = notes
            .filter { note ->
                val matchCat = noteCategoryFilter == null || note.category == noteCategoryFilter
                val q = noteSearchQuery.trim()
                val matchQuery = q.isEmpty() ||
                    note.title.contains(q, ignoreCase = true) ||
                    note.body.contains(q, ignoreCase = true) ||
                    note.dateKey.contains(q, ignoreCase = true) ||
                    note.checklist.any { it.text.contains(q, ignoreCase = true) }
                matchCat && matchQuery
            }
            .sortedWith(compareByDescending<DailyNote> { it.isPinned }.thenByDescending { it.updatedAt })
}

class KijiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KijiRepository(application)
    private val _uiState = MutableStateFlow(
        KijiUiState(accent = repository.loadAccent())
    )
    val uiState: StateFlow<KijiUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = repository.loadSnapshot()
            _uiState.update {
                it.copy(
                    tasks = snapshot.tasks,
                    notes = snapshot.notes,
                    ideas = snapshot.ideas
                )
            }
        }
    }

    private fun persistAsync() {
        val snapshot = KijiSnapshot(
            tasks = _uiState.value.tasks,
            notes = _uiState.value.notes,
            ideas = _uiState.value.ideas
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSnapshot(snapshot)
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(activeTab = index, statusMessage = null) }
    }

    fun selectAccent(accent: SeriesAccent) {
        repository.saveAccent(accent)
        _uiState.update { it.copy(accent = accent, statusMessage = "已切換系列主題色") }
    }

    // --- Checklist Actions ---

    fun updateQuickTaskText(value: String) {
        _uiState.update { it.copy(quickTaskText = value) }
    }

    fun setTaskCategoryFilter(category: KijiCategory?) {
        _uiState.update { it.copy(taskCategoryFilter = category) }
    }

    fun toggleHideCompletedTasks() {
        _uiState.update { it.copy(hideCompletedTasks = !it.hideCompletedTasks) }
    }

    fun addQuickTask() {
        val text = _uiState.value.quickTaskText.trim()
        if (text.isEmpty()) return
        val category = _uiState.value.taskCategoryFilter ?: KijiCategory.TODAY
        val newTask = ChecklistTask(
            text = text,
            category = category
        )
        _uiState.update {
            it.copy(
                tasks = listOf(newTask) + it.tasks,
                quickTaskText = "",
                statusMessage = null
            )
        }
        persistAsync()
    }

    fun toggleTaskDone(taskId: String) {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { if (it.id == taskId) it.copy(isDone = !it.isDone) else it }
            )
        }
        persistAsync()
    }

    fun deleteTask(taskId: String) {
        _uiState.update { state ->
            state.copy(tasks = state.tasks.filterNot { it.id == taskId })
        }
        persistAsync()
    }

    fun clearCompletedTasks() {
        val count = _uiState.value.completedTaskCount
        if (count == 0) return
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.filterNot { it.isDone },
                statusMessage = "已清除 $count 項已完成待辦"
            )
        }
        persistAsync()
    }

    // --- Calendar Actions ---

    fun selectCalendarDate(dateKey: String) {
        _uiState.update {
            it.copy(
                selectedDateKey = dateKey,
                calendarMonth = CalendarMonth.fromDateKey(dateKey),
                statusMessage = null
            )
        }
    }

    fun prevCalendarMonth() {
        _uiState.update { it.copy(calendarMonth = it.calendarMonth.prevMonth()) }
    }

    fun nextCalendarMonth() {
        _uiState.update { it.copy(calendarMonth = it.calendarMonth.nextMonth()) }
    }

    fun jumpToToday() {
        val today = KijiDateUtils.todayDateKey()
        _uiState.update {
            it.copy(
                calendarMonth = CalendarMonth.current(),
                selectedDateKey = today,
                statusMessage = null
            )
        }
    }

    fun startNewNoteForDate(dateKey: String = _uiState.value.selectedDateKey) {
        _uiState.update {
            it.copy(
                isEditorOpen = true,
                editingNoteId = null,
                draftTitle = "",
                draftBody = "",
                draftCategory = KijiCategory.LIFE,
                draftDateKey = dateKey,
                draftPinned = false,
                draftSubItems = emptyList(),
                draftNewSubText = "",
                statusMessage = null
            )
        }
    }

    // --- Notes Actions ---

    fun setNoteSearchQuery(query: String) {
        _uiState.update { it.copy(noteSearchQuery = query) }
    }

    fun setNoteCategoryFilter(category: KijiCategory?) {
        _uiState.update { it.copy(noteCategoryFilter = category) }
    }

    fun toggleNotePinned(noteId: String) {
        _uiState.update { state ->
            state.copy(
                notes = state.notes.map {
                    if (it.id == noteId) it.copy(isPinned = !it.isPinned) else it
                }
            )
        }
        persistAsync()
    }

    fun toggleNoteSubItem(noteId: String, subItemId: String) {
        _uiState.update { state ->
            state.copy(
                notes = state.notes.map { note ->
                    if (note.id != noteId) note
                    else note.copy(
                        checklist = note.checklist.map { sub ->
                            if (sub.id == subItemId) sub.copy(isDone = !sub.isDone) else sub
                        },
                        updatedAt = System.currentTimeMillis()
                    )
                }
            )
        }
        persistAsync()
    }

    fun deleteNote(noteId: String) {
        _uiState.update { state ->
            state.copy(
                notes = state.notes.filterNot { it.id == noteId },
                statusMessage = "已刪除記事"
            )
        }
        persistAsync()
    }

    fun startEditingNote(note: DailyNote) {
        _uiState.update {
            it.copy(
                isEditorOpen = true,
                editingNoteId = note.id,
                draftTitle = note.title,
                draftBody = note.body,
                draftCategory = note.category,
                draftDateKey = note.dateKey,
                draftPinned = note.isPinned,
                draftSubItems = note.checklist,
                draftNewSubText = "",
                statusMessage = null
            )
        }
    }

    fun closeEditor() {
        _uiState.update {
            it.copy(
                isEditorOpen = false,
                editingNoteId = null,
                draftTitle = "",
                draftBody = "",
                draftCategory = KijiCategory.LIFE,
                draftDateKey = it.selectedDateKey,
                draftPinned = false,
                draftSubItems = emptyList(),
                draftNewSubText = "",
                statusMessage = null
            )
        }
    }

    fun updateDraftDateKey(dateKey: String) {
        _uiState.update { it.copy(draftDateKey = dateKey) }
    }

    fun updateDraftTitle(value: String) {
        _uiState.update { it.copy(draftTitle = value) }
    }

    fun updateDraftBody(value: String) {
        _uiState.update { it.copy(draftBody = value) }
    }

    fun updateDraftCategory(category: KijiCategory) {
        _uiState.update { it.copy(draftCategory = category) }
    }

    fun toggleDraftPinned() {
        _uiState.update { it.copy(draftPinned = !it.draftPinned) }
    }

    fun updateDraftNewSubText(value: String) {
        _uiState.update { it.copy(draftNewSubText = value) }
    }

    fun addDraftSubItem() {
        val text = _uiState.value.draftNewSubText.trim()
        if (text.isEmpty()) return
        _uiState.update {
            it.copy(
                draftSubItems = it.draftSubItems + NoteCheckItem(text = text),
                draftNewSubText = ""
            )
        }
    }

    fun removeDraftSubItem(subId: String) {
        _uiState.update {
            it.copy(draftSubItems = it.draftSubItems.filterNot { item -> item.id == subId })
        }
    }

    fun saveDraftNote() {
        val state = _uiState.value
        val title = state.draftTitle.trim()
        val body = state.draftBody.trim()
        val pendingSub = state.draftNewSubText.trim()
        val finalSubItems = if (pendingSub.isNotEmpty()) {
            state.draftSubItems + NoteCheckItem(text = pendingSub)
        } else {
            state.draftSubItems
        }

        if (title.isEmpty() && body.isEmpty() && finalSubItems.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "請輸入標題或內容再儲存") }
            return
        }

        val resolvedTitle = title.ifBlank {
            body.lineSequence().firstOrNull { it.isNotBlank() }?.take(24) ?: "未命名記事"
        }
        val now = System.currentTimeMillis()
        val editId = state.editingNoteId

        val updatedNotes = if (editId != null) {
            state.notes.map { existing ->
                if (existing.id == editId) {
                    existing.copy(
                        title = resolvedTitle,
                        body = body,
                        category = state.draftCategory,
                        dateKey = state.draftDateKey,
                        checklist = finalSubItems,
                        isPinned = state.draftPinned,
                        updatedAt = now
                    )
                } else {
                    existing
                }
            }
        } else {
            listOf(
                DailyNote(
                    title = resolvedTitle,
                    body = body,
                    category = state.draftCategory,
                    dateKey = state.draftDateKey,
                    checklist = finalSubItems,
                    isPinned = state.draftPinned,
                    createdAt = now,
                    updatedAt = now
                )
            ) + state.notes
        }

        _uiState.update {
            it.copy(
                notes = updatedNotes,
                isEditorOpen = false,
                selectedDateKey = state.draftDateKey,
                calendarMonth = CalendarMonth.fromDateKey(state.draftDateKey),
                editingNoteId = null,
                draftTitle = "",
                draftBody = "",
                draftCategory = KijiCategory.LIFE,
                draftDateKey = state.draftDateKey,
                draftPinned = false,
                draftSubItems = emptyList(),
                draftNewSubText = "",
                statusMessage = if (editId != null) "已更新記事：$resolvedTitle" else "已存入記事：$resolvedTitle"
            )
        }
        persistAsync()
    }

    // --- Inspiration Collection (靈感集) Actions ---

    fun setIdeaCategoryFilter(category: IdeaCategory?) {
        _uiState.update { it.copy(ideaCategoryFilter = category) }
    }

    fun openNewIdeaDialog() {
        _uiState.update {
            it.copy(
                isIdeaDialogOpen = true,
                editingIdeaId = null,
                draftIdeaContent = "",
                draftIdeaCategory = it.ideaCategoryFilter ?: IdeaCategory.SPARK,
                statusMessage = null
            )
        }
    }

    fun openEditIdeaDialog(idea: InspirationItem) {
        _uiState.update {
            it.copy(
                isIdeaDialogOpen = true,
                editingIdeaId = idea.id,
                draftIdeaContent = idea.content,
                draftIdeaCategory = idea.category,
                statusMessage = null
            )
        }
    }

    fun closeIdeaDialog() {
        _uiState.update {
            it.copy(
                isIdeaDialogOpen = false,
                editingIdeaId = null,
                draftIdeaContent = ""
            )
        }
    }

    fun updateDraftIdeaContent(value: String) {
        _uiState.update { it.copy(draftIdeaContent = value) }
    }

    fun updateDraftIdeaCategory(category: IdeaCategory) {
        _uiState.update { it.copy(draftIdeaCategory = category) }
    }

    fun saveDraftIdea() {
        val state = _uiState.value
        val content = state.draftIdeaContent.trim()
        if (content.isEmpty()) return

        val editId = state.editingIdeaId
        val updatedIdeas = if (editId != null) {
            state.ideas.map { existing ->
                if (existing.id == editId) {
                    existing.copy(
                        content = content,
                        category = state.draftIdeaCategory
                    )
                } else {
                    existing
                }
            }
        } else {
            listOf(
                InspirationItem(
                    content = content,
                    category = state.draftIdeaCategory,
                    createdAt = System.currentTimeMillis()
                )
            ) + state.ideas
        }

        _uiState.update {
            it.copy(
                ideas = updatedIdeas,
                isIdeaDialogOpen = false,
                editingIdeaId = null,
                draftIdeaContent = "",
                statusMessage = if (editId != null) "已更新靈感" else "已記錄靈感"
            )
        }
        persistAsync()
    }

    fun deleteIdea(ideaId: String) {
        _uiState.update { state ->
            state.copy(
                ideas = state.ideas.filterNot { it.id == ideaId },
                statusMessage = "已刪除靈感"
            )
        }
        persistAsync()
    }
}
