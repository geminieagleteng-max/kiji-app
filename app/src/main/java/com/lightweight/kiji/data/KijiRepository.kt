package com.lightweight.kiji.data

import android.content.Context
import com.lightweight.kiji.model.ChecklistTask
import com.lightweight.kiji.model.DailyNote
import com.lightweight.kiji.model.IdeaCategory
import com.lightweight.kiji.model.InspirationItem
import com.lightweight.kiji.model.KijiCategory
import com.lightweight.kiji.model.KijiDateUtils
import com.lightweight.kiji.model.NoteCheckItem
import com.lightweight.kiji.ui.theme.BrandConfig
import com.lightweight.kiji.ui.theme.SeriesAccent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class KijiSnapshot(
    val tasks: List<ChecklistTask>,
    val notes: List<DailyNote>,
    val ideas: List<InspirationItem> = emptyList()
)

/**
 * 完全離線本機儲存（JSON 檔案 + SharedPreferences 主題偏好）。
 */
class KijiRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataFile = File(appContext.filesDir, "kiji_data.json")
    private val prefs = appContext.getSharedPreferences("kiji_prefs", Context.MODE_PRIVATE)

    fun loadAccent(): SeriesAccent {
        val saved = prefs.getString("series_accent", BrandConfig.ACCENT.name)
        return SeriesAccent.entries.firstOrNull { it.name == saved } ?: BrandConfig.ACCENT
    }

    fun saveAccent(accent: SeriesAccent) {
        prefs.edit().putString("series_accent", accent.name).apply()
    }

    fun loadSnapshot(): KijiSnapshot {
        if (!dataFile.exists()) {
            return defaultWelcomeSnapshot()
        }
        return runCatching {
            val root = JSONObject(dataFile.readText(Charsets.UTF_8))
            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
            val notesArr = root.optJSONArray("notes") ?: JSONArray()
            val ideasArr = root.optJSONArray("ideas") ?: JSONArray()

            val tasks = buildList {
                for (i in 0 until tasksArr.length()) {
                    val obj = tasksArr.getJSONObject(i)
                    add(
                        ChecklistTask(
                            id = obj.optString("id"),
                            text = obj.optString("text"),
                            category = KijiCategory.fromNameOrDefault(obj.optString("category")),
                            isDone = obj.optBoolean("isDone", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val notes = buildList {
                for (i in 0 until notesArr.length()) {
                    val obj = notesArr.getJSONObject(i)
                    val subArr = obj.optJSONArray("checklist") ?: JSONArray()
                    val subItems = buildList {
                        for (j in 0 until subArr.length()) {
                            val sub = subArr.getJSONObject(j)
                            add(
                                NoteCheckItem(
                                    id = sub.optString("id"),
                                    text = sub.optString("text"),
                                    isDone = sub.optBoolean("isDone", false)
                                )
                            )
                        }
                    }
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    val rawDateKey = obj.optString("dateKey", "")
                    val resolvedDateKey = if (rawDateKey.isNotBlank()) {
                        rawDateKey
                    } else {
                        KijiDateUtils.formatDateKeyFromMillis(createdAt)
                    }
                    add(
                        DailyNote(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            body = obj.optString("body"),
                            category = KijiCategory.fromNameOrDefault(obj.optString("category")),
                            dateKey = resolvedDateKey,
                            checklist = subItems,
                            isPinned = obj.optBoolean("isPinned", false),
                            createdAt = createdAt,
                            updatedAt = obj.optLong("updatedAt", createdAt)
                        )
                    )
                }
            }
            val ideas = buildList {
                for (i in 0 until ideasArr.length()) {
                    val obj = ideasArr.getJSONObject(i)
                    add(
                        InspirationItem(
                            id = obj.optString("id"),
                            content = obj.optString("content"),
                            category = IdeaCategory.fromNameOrDefault(obj.optString("category")),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            KijiSnapshot(tasks = tasks, notes = notes, ideas = ideas)
        }.getOrElse { defaultWelcomeSnapshot() }
    }

    fun saveSnapshot(snapshot: KijiSnapshot) {
        val tasksArr = JSONArray()
        snapshot.tasks.forEach { task ->
            tasksArr.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("text", task.text)
                    put("category", task.category.name)
                    put("isDone", task.isDone)
                    put("createdAt", task.createdAt)
                }
            )
        }

        val notesArr = JSONArray()
        snapshot.notes.forEach { note ->
            val subArr = JSONArray()
            note.checklist.forEach { sub ->
                subArr.put(
                    JSONObject().apply {
                        put("id", sub.id)
                        put("text", sub.text)
                        put("isDone", sub.isDone)
                    }
                )
            }
            notesArr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("body", note.body)
                    put("category", note.category.name)
                    put("dateKey", note.dateKey)
                    put("checklist", subArr)
                    put("isPinned", note.isPinned)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                }
            )
        }

        val ideasArr = JSONArray()
        snapshot.ideas.forEach { idea ->
            ideasArr.put(
                JSONObject().apply {
                    put("id", idea.id)
                    put("content", idea.content)
                    put("category", idea.category.name)
                    put("createdAt", idea.createdAt)
                }
            )
        }

        val root = JSONObject().apply {
            put("version", 2)
            put("tasks", tasksArr)
            put("notes", notesArr)
            put("ideas", ideasArr)
        }
        dataFile.writeText(root.toString(2), Charsets.UTF_8)
    }

    private fun defaultWelcomeSnapshot(): KijiSnapshot {
        val now = System.currentTimeMillis()
        return KijiSnapshot(
            tasks = listOf(
                ChecklistTask(
                    text = "點一下方框即可勾選完成",
                    category = KijiCategory.TODAY,
                    isDone = false,
                    createdAt = now
                ),
                ChecklistTask(
                    text = "買牛奶與燕麥片",
                    category = KijiCategory.SHOPPING,
                    isDone = false,
                    createdAt = now - 60_000
                )
            ),
            notes = listOf(
                DailyNote(
                    title = "歡迎使用 記日 KIJI",
                    body = "這是一款無印極簡風的離線記事與待辦清單本。\n\n你可以在「清單」分頁快速記錄日常待辦，也可以在「記事」裡寫下長篇筆記並附帶子檢查清單。",
                    category = KijiCategory.LIFE,
                    checklist = listOf(
                        NoteCheckItem(text = "試試在記事裡勾選子清單", isDone = false),
                        NoteCheckItem(text = "點擊右上角切換系列主題色", isDone = true)
                    ),
                    isPinned = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        )
    }
}
