package com.lightweight.kiji.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lightweight.kiji.data.KijiRepository
import com.lightweight.kiji.data.KijiSnapshot
import com.lightweight.kiji.model.ChecklistTask
import com.lightweight.kiji.model.DailyNote
import com.lightweight.kiji.model.KijiCategory
import com.lightweight.kiji.model.NoteCheckItem
import com.lightweight.kiji.ui.theme.SeriesAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KijiUiState(
    val activeTab: Int = 0,
    val accent: SeriesAccent = SeriesAccent.MUJI_CRIMSON,
    val tasks: List<ChecklistTask> = emptyList(),
    val notes: List<DailyNote> = emptyList(),

    // Tab 0: Checklist state
    val quickTaskText: String = "",
    val quickTaskCategory: KijiCategory = KijiCategory.TODAY,
    val taskCategoryFilter: KijiCategory? = null,
    val hideCompletedTasks: Boolean = false,

    // Tab 1: Notes state
    val noteSearchQuery: String = "",
    val noteCategoryFilter: KijiCategory? = null,

    // Tab 2: New/Edit Note draft
    val editingNoteId: String? = null,
    val draftTitle: String = "",
    val draftBody: String = "",
    val draftCategory: KijiCategory = KijiCategory.LIFE,
    val draftPinned: Boolean = false,
    val draftSubItems: List<NoteCheckItem> = emptyList(),
    val draftNewSubText: String = "",

    val statusMessage: String? = null
) {
    val pendingTaskCount: Int get() = tasks.count { !it.isDone }
    val completedTaskCount: Int get() = tasks.count { it.isDone }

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
                it.copy(tasks = snapshot.tasks, notes = snapshot.notes)
            }
        }
    }

    private fun persistAsync() {
        val snapshot = KijiSnapshot(
            tasks = _uiState.value.tasks,
            notes = _uiState.value.notes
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

    fun updateQuickTaskCategory(category: KijiCategory) {
        _uiState.update { it.copy(quickTaskCategory = category) }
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
        val newTask = ChecklistTask(
            text = text,
            category = _uiState.value.quickTaskCategory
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
                activeTab = 2,
                editingNoteId = note.id,
                draftTitle = note.title,
                draftBody = note.body,
                draftCategory = note.category,
                draftPinned = note.isPinned,
                draftSubItems = note.checklist,
                draftNewSubText = "",
                statusMessage = "正在編輯記事"
            )
        }
    }

    fun clearDraft() {
        _uiState.update {
            it.copy(
                editingNoteId = null,
                draftTitle = "",
                draftBody = "",
                draftCategory = KijiCategory.LIFE,
                draftPinned = false,
                draftSubItems = emptyList(),
                draftNewSubText = "",
                statusMessage = null
            )
        }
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
                activeTab = 1,
                editingNoteId = null,
                draftTitle = "",
                draftBody = "",
                draftCategory = KijiCategory.LIFE,
                draftPinned = false,
                draftSubItems = emptyList(),
                draftNewSubText = "",
                statusMessage = if (editId != null) "已更新記事：$resolvedTitle" else "已存入記事本：$resolvedTitle"
            )
        }
        persistAsync()
    }
}
