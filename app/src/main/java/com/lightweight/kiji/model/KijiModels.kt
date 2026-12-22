package com.lightweight.kiji.model

import java.text.SimpleDateFormat
import java.util.Calendar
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

data class CalendarMonth(
    val year: Int,
    val month: Int // 1..12
) {
    fun prevMonth(): CalendarMonth =
        if (month == 1) CalendarMonth(year - 1, 12) else CalendarMonth(year, month - 1)

    fun nextMonth(): CalendarMonth =
        if (month == 12) CalendarMonth(year + 1, 1) else CalendarMonth(year, month + 1)

    fun label(): String = "$year 年 $month 月"

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * 該月 1 號是星期幾的偏移量（0 = 星期日 .. 6 = 星期六）
     */
    fun firstDayOfWeekOffset(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    companion object {
        fun current(): CalendarMonth {
            val cal = Calendar.getInstance()
            return CalendarMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }

        fun fromDateKey(dateKey: String): CalendarMonth {
            val (y, m, _) = KijiDateUtils.parseDateKey(dateKey)
            return CalendarMonth(y, m)
        }
    }
}

object KijiDateUtils {
    private val weekdayLabels = listOf("日", "一", "二", "三", "四", "五", "六")

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return dateKeyOf(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateKeyOf(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun formatDateKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return dateKeyOf(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun parseDateKey(dateKey: String): Triple<Int, Int, Int> {
        val parts = dateKey.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                return Triple(y, m, d)
            }
        }
        val cal = Calendar.getInstance()
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDisplayDate(dateKey: String): String {
        val (y, m, d) = parseDateKey(dateKey)
        val cal = Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d)
        }
        val dow = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        return "$m 月 $d 日（${weekdayLabels[dow]}）"
    }

    fun formatShortDate(dateKey: String): String {
        val (_, m, d) = parseDateKey(dateKey)
        return String.format(Locale.US, "%02d/%02d", m, d)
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
 * 日常記事（可搭配日期、子清單與置頂）
 */
data class DailyNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String = "",
    val category: KijiCategory = KijiCategory.LIFE,
    val dateKey: String = KijiDateUtils.todayDateKey(),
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

enum class IdeaCategory(val label: String) {
    SPARK("靈光"),
    LIFE("生活"),
    OBSERVATION("觀察"),
    READING("閱讀"),
    CREATION("創作");

    companion object {
        fun fromNameOrDefault(name: String): IdeaCategory =
            entries.firstOrNull { it.name == name } ?: SPARK
    }
}

/**
 * 靈感集項目（附帶分類與記錄時間）
 */
data class InspirationItem(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val category: IdeaCategory = IdeaCategory.SPARK,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun formattedDateTime(): String {
        val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        return fmt.format(Date(createdAt))
    }
}
