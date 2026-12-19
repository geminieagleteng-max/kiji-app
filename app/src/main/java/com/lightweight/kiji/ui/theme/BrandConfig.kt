package com.lightweight.kiji.ui.theme

/**
 * 同系列 App 品牌設定入口。
 * 開發新 App 時只需修改此處的印章字、中英文名、副標與主題色，
 * 啟動動畫、頂部標頭與所有元件都會自動同步。
 */
object BrandConfig {
    const val STAMP_CHAR = "記"
    const val APP_NAME_ZH = "記日"
    const val APP_NAME_EN = "KIJI"
    const val TAGLINE = "KIJI  ·  日常記事與待辦清單"

    /**
     * 可切換系列主題色：
     * - SeriesAccent.MUJI_CRIMSON (預設：再題同款無印臙脂紅 #7F0019)
     * - SeriesAccent.INDIGO       (藍染青 #1F3A52)
     * - SeriesAccent.MATCHA       (抹茶綠 #3B5249)
     * - SeriesAccent.TERRACOTTA   (陶土棕 #8B4A2F)
     * - SeriesAccent.SUMI         (墨灰 #3A3A3A)
     */
    val ACCENT: SeriesAccent = SeriesAccent.MUJI_CRIMSON
}
