package com.linxi.mandu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 主题配色方案：
 * - DEFAULT  ：原默认靛蓝
 * - COBALT   ：钴蓝
 * - MOON     ：毛月色（月白偏蓝灰）
 * - KONJO    ：绀青（深藏青）
 * - HIBISCUS ：木槿紫
 * - LOTUS    ：藕荷色（粉紫）
 */
object ThemePalettes {
    const val DEFAULT = "DEFAULT"
    const val COBALT = "COBALT"
    const val MOON = "MOON"
    const val KONJO = "KONJO"
    const val HIBISCUS = "HIBISCUS"
    const val LOTUS = "LOTUS"

    val all: List<Pair<String, String>> = listOf(
        DEFAULT to "默认靛蓝",
        COBALT to "钴蓝",
        MOON to "毛月色",
        KONJO to "绀青",
        HIBISCUS to "木槿紫",
        LOTUS to "藕荷色",
    )

    fun label(key: String): String = all.firstOrNull { it.first == key }?.second ?: "默认靛蓝"
}

private fun scheme(
    primary: Long,
    onPrimary: Long,
    primaryContainer: Long,
    onPrimaryContainer: Long,
    secondary: Long,
    tertiary: Long,
    background: Long,
    surface: Long,
    surfaceVariant: Long,
) = lightColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    tertiary = Color(tertiary),
    background = Color(background),
    surface = Color(surface),
    surfaceVariant = Color(surfaceVariant),
)

private fun schemeDark(
    primary: Long,
    onPrimary: Long,
    primaryContainer: Long,
    onPrimaryContainer: Long,
    secondary: Long,
    tertiary: Long,
) = darkColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    tertiary = Color(tertiary),
    background = Color(0xFF101215),
    surface = Color(0xFF16191D),
    surfaceVariant = Color(0xFF23272D),
)

private val DefaultLight = scheme(
    primary = 0xFF2F5D8A,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFD6E3F2,
    onPrimaryContainer = 0xFF102A44,
    secondary = 0xFF8A6B2F,
    tertiary = 0xFF5D8A2F,
    background = 0xFFF8F9FB,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFE6EBF1,
)

private val CobaltLight = scheme(
    primary = 0xFF0047AB,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFD6E3FF,
    onPrimaryContainer = 0xFF001B4D,
    secondary = 0xFF2E5C8A,
    tertiary = 0xFF5C7FA3,
    background = 0xFFF8FAFF,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFE3EAF6,
)

private val MoonLight = scheme(
    primary = 0xFF5F738C,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFDCE6F2,
    onPrimaryContainer = 0xFF1B2A3C,
    secondary = 0xFF8C9AAE,
    tertiary = 0xFFC4A35A,
    background = 0xFFF7F9FC,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFE8EEF4,
)

private val KonjoLight = scheme(
    primary = 0xFF1F3A5F,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFD3E1F2,
    onPrimaryContainer = 0xFF06182E,
    secondary = 0xFF3C5A80,
    tertiary = 0xFF7A8FA6,
    background = 0xFFF5F8FC,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFE2E9F2,
)

private val HibiscusLight = scheme(
    primary = 0xFF8E4B7E,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFF4D8EC,
    onPrimaryContainer = 0xFF3C1232,
    secondary = 0xFFB565A7,
    tertiary = 0xFFD9A7C7,
    background = 0xFFFCF7FB,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFF0E2ED,
)

private val LotusLight = scheme(
    primary = 0xFF96648F,
    onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFF3DDF0,
    onPrimaryContainer = 0xFF3B1437,
    secondary = 0xFFC9A7C7,
    tertiary = 0xFFD8BFD8,
    background = 0xFFFDF9FD,
    surface = 0xFFFFFFFF,
    surfaceVariant = 0xFFF3E7F2,
)

private val DefaultDark = schemeDark(
    primary = 0xFF9DB8D8,
    onPrimary = 0xFF102A44,
    primaryContainer = 0xFF2F5D8A,
    onPrimaryContainer = 0xFFD6E3F2,
    secondary = 0xFFD8C39D,
    tertiary = 0xFFB8D89D,
)

private val CobaltDark = schemeDark(
    primary = 0xFF9DB8E8,
    onPrimary = 0xFF001B4D,
    primaryContainer = 0xFF0047AB,
    onPrimaryContainer = 0xFFD6E3FF,
    secondary = 0xFFA9C0E8,
    tertiary = 0xFF8FA8C8,
)

private val MoonDark = schemeDark(
    primary = 0xFFC3D2E6,
    onPrimary = 0xFF1B2A3C,
    primaryContainer = 0xFF3E5268,
    onPrimaryContainer = 0xFFDCE6F2,
    secondary = 0xFFB6C2D2,
    tertiary = 0xFFE0C07A,
)

private val KonjoDark = schemeDark(
    primary = 0xFFA8C3E4,
    onPrimary = 0xFF06182E,
    primaryContainer = 0xFF1F3A5F,
    onPrimaryContainer = 0xFFD3E1F2,
    secondary = 0xFFB9CBE0,
    tertiary = 0xFF9FB3C8,
)

private val HibiscusDark = schemeDark(
    primary = 0xFFE2A8D4,
    onPrimary = 0xFF3C1232,
    primaryContainer = 0xFF6E2F60,
    onPrimaryContainer = 0xFFF4D8EC,
    secondary = 0xFFD9A7C7,
    tertiary = 0xFFF0C7E2,
)

private val LotusDark = schemeDark(
    primary = 0xFFE5BFE0,
    onPrimary = 0xFF3B1437,
    primaryContainer = 0xFF6E3E69,
    onPrimaryContainer = 0xFFF3DDF0,
    secondary = 0xFFD8BFD8,
    tertiary = 0xFFF0DCF0,
)

@Composable
fun ManDuTheme(
    palette: String = ThemePalettes.DEFAULT,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = when (palette) {
        ThemePalettes.COBALT -> if (darkTheme) CobaltDark else CobaltLight
        ThemePalettes.MOON -> if (darkTheme) MoonDark else MoonLight
        ThemePalettes.KONJO -> if (darkTheme) KonjoDark else KonjoLight
        ThemePalettes.HIBISCUS -> if (darkTheme) HibiscusDark else HibiscusLight
        ThemePalettes.LOTUS -> if (darkTheme) LotusDark else LotusLight
        else -> if (darkTheme) DefaultDark else DefaultLight
    }
    MaterialTheme(colorScheme = colors, content = content)
}
