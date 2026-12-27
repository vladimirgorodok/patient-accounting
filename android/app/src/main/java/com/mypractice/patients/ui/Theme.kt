package com.mypractice.patients.ui

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import com.mypractice.patients.R

enum class ThemeMode(val label: String) {
    SYSTEM("Система"),
    LIGHT("Светлая"),
    DARK("Тёмная"),
}

enum class AccentOption(val label: String, val c1: Long, val c2: Long) {
    TEAL("Бирюза", 0xFF0F766E, 0xFF14B8A6),
    INDIGO("Индиго", 0xFF4338CA, 0xFF6366F1),
    VIOLET("Фиалка", 0xFF7E22CE, 0xFFA855F7),
    ROSE("Роза", 0xFFBE123C, 0xFFF43F5E),
    AMBER("Янтарь", 0xFFB45309, 0xFFF59E0B),
    EMERALD("Изумруд", 0xFF047857, 0xFF10B981),
    SKY("Небо", 0xFF0369A1, 0xFF0EA5E9);

    val color1: Color get() = Color(c1)
    val color2: Color get() = Color(c2)
}

enum class SubTheme(val label: String, val desc: String) {
    CLINIC("Клиника", "Чистый и воздушный"),
    WARM("Тёплая", "Мягкая бумага и уют"),
    AURORA("Аврора", "Цветные переливы"),
    GRAPHITE("Графит", "Строгий контраст"),
}

class ThemePrefsState(private val prefs: SharedPreferences) {
    var mode by mutableStateOf(readMode(prefs))
        private set
    var accent by mutableStateOf(readAccent(prefs))
        private set
    var subtheme by mutableStateOf(readSubTheme(prefs))
        private set

    fun chooseMode(value: ThemeMode) {
        mode = value
        prefs.edit().putString("mode", value.name).apply()
    }

    fun chooseAccent(value: AccentOption) {
        accent = value
        prefs.edit().putString("accent", value.name).apply()
    }

    fun chooseSubtheme(value: SubTheme) {
        subtheme = value
        prefs.edit().putString("subtheme", value.name).apply()
    }

    private companion object {
        fun readMode(p: SharedPreferences): ThemeMode =
            runCatching { ThemeMode.valueOf(p.getString("mode", "SYSTEM") ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM)

        fun readAccent(p: SharedPreferences): AccentOption =
            runCatching { AccentOption.valueOf(p.getString("accent", "TEAL") ?: "TEAL") }
                .getOrDefault(AccentOption.TEAL)

        fun readSubTheme(p: SharedPreferences): SubTheme =
            runCatching { SubTheme.valueOf(p.getString("subtheme", "CLINIC") ?: "CLINIC") }
                .getOrDefault(SubTheme.CLINIC)
    }
}

val LocalThemeState = staticCompositionLocalOf<ThemePrefsState> {
    error("LocalThemeState not provided")
}

/** Extra semantic colors (badges, soft fills) that Material's scheme does not carry. */
class ExtraColors(
    val ok: Color,
    val okSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val plannedBg: Color,
    val plannedFg: Color,
    val danger: Color,
    val dangerSoft: Color,
    val glass: Color,
    val glow1: Color,
    val glow2: Color,
)

private fun extraColors(dark: Boolean, accent: AccentOption, sub: SubTheme): ExtraColors {
    val p = palette(dark, sub)
    if (dark) return ExtraColors(
        ok = Color(0xFF34D399),
        okSoft = Color(0x3A059669),
        warn = Color(0xFFFBBF24),
        warnSoft = Color(0x40B45309),
        plannedBg = Color(0x3D6366F1),
        plannedFg = Color(0xFFC7D2FE),
        danger = Color(0xFFF87171),
        dangerSoft = Color(0x40DC2626),
        glass = p.surface.copy(alpha = 0.86f),
        glow1 = if (sub == SubTheme.GRAPHITE) Color.Transparent
        else lerp(p.bg, accent.color2, 0.22f).copy(alpha = 0.85f),
        glow2 = if (sub == SubTheme.GRAPHITE) Color.Transparent
        else lerp(p.bg, Color(0xFF6366F1), 0.18f).copy(alpha = 0.75f),
    )
    return ExtraColors(
        ok = Color(0xFF059669),
        okSoft = Color(0xFFD1FAE5),
        warn = Color(0xFFB45309),
        warnSoft = Color(0xFFFEF3C7),
        plannedBg = Color(0xFFE0E9FF),
        plannedFg = Color(0xFF3730A3),
        danger = Color(0xFFDC2626),
        dangerSoft = Color(0xFFFEE2E2),
        glass = Color.White.copy(alpha = 0.86f),
        glow1 = if (sub == SubTheme.GRAPHITE) Color.Transparent
        else lerp(p.bg, accent.color2, 0.34f),
        glow2 = if (sub == SubTheme.GRAPHITE) Color.Transparent
        else when (sub) {
            SubTheme.WARM -> Color(0xFFF7DCD6)
            SubTheme.AURORA -> Color(0xFFF3D9FF)
            else -> Color(0xFFDFE6FF)
        },
    )
}

val LocalExtra = staticCompositionLocalOf<ExtraColors> {
    error("LocalExtra not provided")
}

val AppFont = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

private fun TextStyle.m(): TextStyle = copy(fontFamily = AppFont)

private val AppTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.m(),
        displayMedium = t.displayMedium.m(),
        displaySmall = t.displaySmall.m(),
        headlineLarge = t.headlineLarge.m().copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.m().copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = t.headlineSmall.m().copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = t.titleLarge.m().copy(fontWeight = FontWeight.ExtraBold),
        titleMedium = t.titleMedium.m().copy(fontWeight = FontWeight.Bold),
        titleSmall = t.titleSmall.m().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = t.bodyLarge.m(),
        bodyMedium = t.bodyMedium.m(),
        bodySmall = t.bodySmall.m().copy(fontWeight = FontWeight.Medium),
        labelLarge = t.labelLarge.m().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = t.labelMedium.m().copy(fontWeight = FontWeight.SemiBold),
        labelSmall = t.labelSmall.m().copy(fontWeight = FontWeight.SemiBold),
    )
}

private class Palette(
    val bgTop: Color,
    val bgMid: Color,
    val bg: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val container: Color,
    val outline: Color,
    val outlineVariant: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
)

private fun palette(dark: Boolean, sub: SubTheme): Palette = when (sub) {
    SubTheme.CLINIC -> if (dark) Palette(
        bgTop = Color(0xFF0D3431), bgMid = Color(0xFF0A141D), bg = Color(0xFF0A141D),
        surface = Color(0xFF111D29), surfaceVariant = Color(0xFF182735),
        container = Color(0xFF16242F), outline = Color(0xFF2D4254),
        outlineVariant = Color(0xFF1F303F), onSurface = Color(0xFFE8F1F8),
        onSurfaceVariant = Color(0xFF8FA4B7),
    ) else Palette(
        bgTop = Color(0xFFD5F0EB), bgMid = Color(0xFFE6EEF7), bg = Color(0xFFEEF4F8),
        surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFEDF3F8),
        container = Color(0xFFF5FAFC), outline = Color(0xFFCBD8E4),
        outlineVariant = Color(0xFFE2EAF1), onSurface = Color(0xFF0F1F2E),
        onSurfaceVariant = Color(0xFF64778A),
    )

    SubTheme.WARM -> if (dark) Palette(
        bgTop = Color(0xFF3D2A14), bgMid = Color(0xFF241A10), bg = Color(0xFF17120C),
        surface = Color(0xFF211A12), surfaceVariant = Color(0xFF2E251A),
        container = Color(0xFF282017), outline = Color(0xFF544431),
        outlineVariant = Color(0xFF3B2F21), onSurface = Color(0xFFF5ECDF),
        onSurfaceVariant = Color(0xFFB3A08A),
    ) else Palette(
        bgTop = Color(0xFFFBE3C4), bgMid = Color(0xFFF9EEE0), bg = Color(0xFFF7F2E9),
        surface = Color(0xFFFFFDF9), surfaceVariant = Color(0xFFF3EBDD),
        container = Color(0xFFFBF6ED), outline = Color(0xFFD9C9B3),
        outlineVariant = Color(0xFFEADFD0), onSurface = Color(0xFF2C2117),
        onSurfaceVariant = Color(0xFF8B7864),
    )

    SubTheme.AURORA -> if (dark) Palette(
        bgTop = Color(0xFF064E5C), bgMid = Color(0xFF2E1B6E), bg = Color(0xFF080D1A),
        surface = Color(0xFF101728), surfaceVariant = Color(0xFF18223A),
        container = Color(0xFF151E33), outline = Color(0xFF2C3F63),
        outlineVariant = Color(0xFF1E2C47), onSurface = Color(0xFFE7ECFF),
        onSurfaceVariant = Color(0xFF93A0C4),
    ) else Palette(
        bgTop = Color(0xFFC9F2F7), bgMid = Color(0xFFE9E3FF), bg = Color(0xFFEDF0FA),
        surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFEEF0FA),
        container = Color(0xFFF7F8FD), outline = Color(0xFFC9D3EC),
        outlineVariant = Color(0xFFE0E5F5), onSurface = Color(0xFF141A30),
        onSurfaceVariant = Color(0xFF5F6B8A),
    )

    SubTheme.GRAPHITE -> if (dark) Palette(
        bgTop = Color(0xFF0B0D10), bgMid = Color(0xFF0B0D10), bg = Color(0xFF0B0D10),
        surface = Color(0xFF14181D), surfaceVariant = Color(0xFF1E242B),
        container = Color(0xFF1A1F25), outline = Color(0xFF3A444F),
        outlineVariant = Color(0xFF262D35), onSurface = Color(0xFFF0F3F6),
        onSurfaceVariant = Color(0xFF98A3AF),
    ) else Palette(
        bgTop = Color(0xFFE9ECF0), bgMid = Color(0xFFE9ECF0), bg = Color(0xFFE9ECF0),
        surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFE6E9ED),
        container = Color(0xFFF4F6F8), outline = Color(0xFFB9C2CC),
        outlineVariant = Color(0xFFDBE0E6), onSurface = Color(0xFF101418),
        onSurfaceVariant = Color(0xFF5A6672),
    )
}

private fun lightScheme(accent: AccentOption, sub: SubTheme): androidx.compose.material3.ColorScheme {
    val p = palette(false, sub)
    val c1 = accent.color1
    val c2 = accent.color2
    return lightColorScheme(
        primary = c1,
        onPrimary = Color.White,
        primaryContainer = lerp(Color.White, c1, 0.14f),
        onPrimaryContainer = c1,
        secondary = c2,
        onSecondary = Color.White,
        secondaryContainer = lerp(Color.White, c2, 0.18f),
        onSecondaryContainer = lerp(c1, Color.Black, 0.2f),
        tertiary = c2,
        onTertiary = Color.White,
        background = Color.Transparent,
        onBackground = p.onSurface,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceVariant = p.surfaceVariant,
        onSurfaceVariant = p.onSurfaceVariant,
        surfaceContainerLowest = p.surface,
        surfaceContainerLow = p.container,
        surfaceContainer = p.container,
        surfaceContainerHigh = p.surfaceVariant,
        surfaceContainerHighest = p.surfaceVariant,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
    )
}

private fun darkScheme(accent: AccentOption, sub: SubTheme): androidx.compose.material3.ColorScheme {
    val p = palette(true, sub)
    val c1 = accent.color1
    val c2 = accent.color2
    val bright = lerp(c2, Color.White, 0.22f)
    return darkColorScheme(
        primary = bright,
        onPrimary = Color(0xFF06130F),
        primaryContainer = lerp(p.surface, c2, 0.26f),
        onPrimaryContainer = lerp(c2, Color.White, 0.62f),
        secondary = c2,
        onSecondary = Color(0xFF06130F),
        secondaryContainer = lerp(p.surface, c1, 0.34f),
        onSecondaryContainer = lerp(c2, Color.White, 0.6f),
        tertiary = c2,
        onTertiary = Color(0xFF06130F),
        background = Color.Transparent,
        onBackground = p.onSurface,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceVariant = p.surfaceVariant,
        onSurfaceVariant = p.onSurfaceVariant,
        surfaceContainerLowest = p.surface,
        surfaceContainerLow = p.container,
        surfaceContainer = p.container,
        surfaceContainerHigh = p.surfaceVariant,
        surfaceContainerHighest = p.surfaceVariant,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
    )
}

private fun backgroundBrush(dark: Boolean, accent: AccentOption, sub: SubTheme): Brush {
    val p = palette(dark, sub)
    return when (sub) {
        SubTheme.CLINIC -> {
            val top = if (dark) lerp(p.bg, accent.color2, 0.14f) else lerp(p.bg, accent.color2, 0.20f)
            Brush.verticalGradient(listOf(top, p.bgMid, p.bg))
        }
        SubTheme.WARM -> Brush.verticalGradient(listOf(p.bgTop, p.bgMid, p.bg))
        SubTheme.AURORA -> Brush.verticalGradient(listOf(p.bgTop, p.bgMid, p.bg))
        SubTheme.GRAPHITE -> Brush.verticalGradient(listOf(p.bg, p.bg))
    }
}

private fun subPreview(sub: SubTheme): Brush = when (sub) {
    SubTheme.CLINIC -> Brush.linearGradient(listOf(Color(0xFF9BE7DF), Color(0xFFC7D2FE), Color(0xFFF2F7FB)))
    SubTheme.WARM -> Brush.linearGradient(listOf(Color(0xFFFBD7A8), Color(0xFFF5CFC4), Color(0xFFFBF4E8)))
    SubTheme.AURORA -> Brush.linearGradient(listOf(Color(0xFF7EF0F5), Color(0xFFE5A8FF), Color(0xFF8F9BFF), Color(0xFFEEF0FB)))
    SubTheme.GRAPHITE -> Brush.linearGradient(listOf(Color(0xFFE9ECF0), Color(0xFFB6C0CA), Color(0xFF3A444F)))
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val state = remember {
        ThemePrefsState(
            context.applicationContext.getSharedPreferences("praktika_theme", Context.MODE_PRIVATE),
        )
    }
    val dark = when (state.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (dark) darkScheme(state.accent, state.subtheme)
    else lightScheme(state.accent, state.subtheme)
    val brush = backgroundBrush(dark, state.accent, state.subtheme)
    val palette = palette(dark, state.subtheme)
    val extra = remember(dark, state.accent, state.subtheme) {
        extraColors(dark, state.accent, state.subtheme)
    }
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    SideEffect {
        if (window != null) {
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = palette.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    val graphite = state.subtheme == SubTheme.GRAPHITE
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(7.dp),
        small = RoundedCornerShape(if (graphite) 8.dp else 12.dp),
        medium = RoundedCornerShape(if (graphite) 10.dp else 16.dp),
        large = RoundedCornerShape(if (graphite) 12.dp else 20.dp),
        extraLarge = RoundedCornerShape(if (graphite) 14.dp else 26.dp),
    )
    CompositionLocalProvider(LocalThemeState provides state, LocalExtra provides extra) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, typography = AppTypography) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(brush)
                    .drawBehind {
                        if (extra.glow1 != Color.Transparent) {
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(extra.glow1, Color.Transparent),
                                    center = Offset(size.width * 0.1f, 0f),
                                    radius = size.width * 1.05f,
                                ),
                            )
                        }
                        if (extra.glow2 != Color.Transparent) {
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(extra.glow2, Color.Transparent),
                                    center = Offset(size.width * 0.98f, size.height * 0.04f),
                                    radius = size.width * 0.85f,
                                ),
                            )
                        }
                    },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ThemeDialog(onDismiss: () -> Unit) {
    val state = LocalThemeState.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Оформление", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SheetLabel("Режим")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ThemeMode.values().forEach { m ->
                        val selected = state.mode == m
                        Surface(
                            onClick = { state.chooseMode(m) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                m.label,
                                Modifier.padding(vertical = 9.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                SheetLabel("Акцент")
                AccentOption.values().toList().chunked(4).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        row.forEach { a ->
                            val selected = state.accent == a
                            Surface(
                                onClick = { state.chooseAccent(a) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected)
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                else null,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    Modifier.padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(a.color1, a.color2))),
                                    )
                                    Text(
                                        a.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                SheetLabel("Подтема")
                SubTheme.values().forEach { s ->
                    val selected = state.subtheme == s
                    Surface(
                        onClick = { state.chooseSubtheme(s) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected)
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(subPreview(s)),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.label,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected)
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    s.desc,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Text(
                                    "✓",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        },
    )
}
