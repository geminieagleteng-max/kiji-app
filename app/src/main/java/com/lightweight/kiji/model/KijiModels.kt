package com.lightweight.kiji.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class KijiCategory(val label: String) {
    TODAY("今日"),
    LIFE("生活"),
    WORK("工作"),
    SHOPPING("採買"),
    IDEA("隨筆");

    companion object {
        fun fromNameOrDefault(name: String): KijiCategory =
            entries.firstOrNull { it.name == name } ?: TODAY
    }
}

/**
 * 獨立的日常待辦事項（Checklist）
 */
data class ChecklistTask(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: KijiCategory = KijiCategory.TODAY,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 記事內的子待辦項目
 */
data class NoteCheckItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isDone: Boolean = false
)

/**
 * 日常記事（可搭配子清單與置頂）
 */
data class DailyNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String = "",
    val category: KijiCategory = KijiCategory.LIFE,
    val checklist: List<NoteCheckItem> = emptyList(),
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val doneChecklistCount: Int get() = checklist.count { it.isDone }
    val hasChecklist: Boolean get() = checklist.isNotEmpty()

    fun formattedTime(): String {
        val fmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        return fmt.format(Date(updatedAt))
    }
}
