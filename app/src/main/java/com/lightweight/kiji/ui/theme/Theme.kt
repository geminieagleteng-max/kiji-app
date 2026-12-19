package com.lightweight.kiji.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 系列主題點綴色預設：所有 App 共用同一組暖白紙張與墨色階層，
 * 僅透過點綴色區分不同產品，維持高度一致的家族感。
 */
enum class SeriesAccent(
    val primary: Color,
    val soft: Color
) {
    /** 再題 ZAITI 同款：無印臙脂紅 */
    MUJI_CRIMSON(primary = Color(0xFF7F0019), soft = Color(0xFFF5EAEB)),
    /** 藍染青 */
    INDIGO(primary = Color(0xFF1F3A52), soft = Color(0xFFEAF0F5)),
    /** 抹茶綠 */
    MATCHA(primary = Color(0xFF3B5249), soft = Color(0xFFEDF2EF)),
    /** 陶土棕 */
    TERRACOTTA(primary = Color(0xFF8B4A2F), soft = Color(0xFFF5EDE9)),
    /** 墨灰 */
    SUMI(primary = Color(0xFF3A3A3A), soft = Color(0xFFEFEFEF))
}

@Immutable
data class SeriesColorTokens(
    val paperBg: Color = Color(0xFFF8F7F4),
    val cardBg: Color = Color(0xFFFFFFFF),
    val softSurface: Color = Color(0xFFF1EFE9),
    val accent: Color = SeriesAccent.MUJI_CRIMSON.primary,
    val accentSoft: Color = SeriesAccent.MUJI_CRIMSON.soft,
    val inkPrimary: Color = Color(0xFF2B2B2B),
    val inkSecondary: Color = Color(0xFF6B6B6B),
    val inkMuted: Color = Color(0xFF9A9A9A),
    val hairline: Color = Color(0xFFE3DFD7)
)

object SeriesShapes {
    val TabContainer = RoundedCornerShape(2.dp)
    val MicroTag = RoundedCornerShape(2.dp)
    val Badge = RoundedCornerShape(3.dp)
    val CompactButton = RoundedCornerShape(3.dp)
    val Card = RoundedCornerShape(4.dp)
    val Button = RoundedCornerShape(4.dp)
    val HeaderStamp = RoundedCornerShape(6.dp)
}

object SeriesDimens {
    val ScreenHorizontalPadding = 20.dp
    val CardPadding = 16.dp
    val CompactCardPadding = 12.dp
    val ButtonHeight = 48.dp
    val TabHeight = 40.dp
    val HairlineWidth = 1.dp
}

val LocalSeriesColors = staticCompositionLocalOf { SeriesColorTokens() }

object SeriesTheme {
    val colors: SeriesColorTokens
        @Composable get() = LocalSeriesColors.current
}

@Composable
fun LightweightSeriesTheme(
    accent: SeriesAccent = BrandConfig.ACCENT,
    content: @Composable () -> Unit
) {
    val tokens = SeriesColorTokens(
        accent = accent.primary,
        accentSoft = accent.soft
    )
    val materialScheme = lightColorScheme(
        primary = tokens.accent,
        onPrimary = Color.White,
        background = tokens.paperBg,
        onBackground = tokens.inkPrimary,
        surface = tokens.cardBg,
        onSurface = tokens.inkPrimary,
        surfaceVariant = tokens.softSurface,
        onSurfaceVariant = tokens.inkSecondary,
        outline = tokens.hairline
    )

    CompositionLocalProvider(LocalSeriesColors provides tokens) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
