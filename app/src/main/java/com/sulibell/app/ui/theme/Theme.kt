package com.sulibell.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sulibell.app.data.AppPreferencesState
import com.sulibell.app.data.SuliBellThemeId
import java.time.LocalDate

@Immutable
data class SuliBellPalette(
    val bg: Color,
    val panel: Color,
    val panelElevated: Color,
    val keyBg: Color,
    val edge: Color,
    val line: Color,
    val grid: Color,
    val tileBg: Color,
    val tileFg: Color,
    val fg: Color,
    val muted: Color,
    val lessonAccent: Color,
    val breakAccent: Color,
    val beforeAccent: Color,
    val brandAccent: Color,
    val ledGradient: List<Color>,
    val isDark: Boolean
)

val SuliBellLedGradient = listOf(
    Color(0xFFFF3FB8),
    Color(0xFFFFB02E),
    Color(0xFFC6FF3A),
    Color(0xFF39FF7A),
    Color(0xFF2DE2FF),
    Color(0xFF8A5CFF),
    Color(0xFFFF3FB8)
)

val ChristmasLedGradient = listOf(
    Color(0xFFE63946),
    Color(0xFFF8FAFC),
    Color(0xFF2ECC71),
    Color(0xFFFFD166),
    Color(0xFFE63946)
)

val AuroraLedGradient = listOf(
    Color(0xFF2EE6A6),
    Color(0xFF38E8FF),
    Color(0xFF818CF8),
    Color(0xFFA855F7),
    Color(0xFF2EE6A6)
)

val GingerbreadLedGradient = listOf(
    Color(0xFFB45309),
    Color(0xFFF59E0B),
    Color(0xFFFFF7ED),
    Color(0xFFE11D48),
    Color(0xFFF59E0B)
)

fun isChristmasSeason(date: LocalDate): Boolean =
    (date.monthValue == 11 && date.dayOfMonth >= 29) || (date.monthValue == 12 && date.dayOfMonth <= 26)

fun isAdventCalendarSeason(date: LocalDate): Boolean =
    (date.monthValue == 11 && date.dayOfMonth >= 29) || (date.monthValue == 12 && date.dayOfMonth <= 24)

fun resolveEffectiveTheme(prefs: AppPreferencesState, todayDate: LocalDate): SuliBellThemeId {
    if (prefs.holidayAutoTheme && isChristmasSeason(todayDate)) {
        return when (prefs.themeId) {
            SuliBellThemeId.NEON_DARK -> SuliBellThemeId.CHRISTMAS
            SuliBellThemeId.LIGHT -> SuliBellThemeId.CHRISTMAS_LIGHT
            else -> prefs.themeId
        }
    }
    return prefs.themeId
}

val LocalSuliBellPalette = staticCompositionLocalOf {
    paletteForTheme(SuliBellThemeId.NEON_DARK)
}

fun paletteForTheme(themeId: SuliBellThemeId): SuliBellPalette = when (themeId) {
    SuliBellThemeId.NEON_DARK -> SuliBellPalette(
        bg = Color(0xFF05060D),
        panel = Color(0xE60A0C1A),
        panelElevated = Color(0xFF12162E),
        keyBg = Color(0xFF171B36),
        edge = Color(0xFF263056),
        line = Color(0xFF263056),
        grid = Color(0x38263056),
        tileBg = Color(0xFF0B0D1F),
        tileFg = Color(0xFF39FF7A),
        fg = Color(0xFFF1F3FF),
        muted = Color(0xFF9CA6CC),
        lessonAccent = Color(0xFFFF4FC3),
        breakAccent = Color(0xFF2DE2FF),
        beforeAccent = Color(0xFFFFB02E),
        brandAccent = Color(0xFF39FF7A),
        ledGradient = SuliBellLedGradient,
        isDark = true
    )

    SuliBellThemeId.LIGHT -> SuliBellPalette(
        bg = Color(0xFFF4F3FF),
        panel = Color(0xEFFFFFFF),
        panelElevated = Color(0xFFEBE9FC),
        keyBg = Color(0xFFFFFFFF),
        edge = Color(0x735046A0),
        line = Color(0x385046A0),
        grid = Color(0x125046A0),
        tileBg = Color(0xFF12132E),
        tileFg = Color(0xFF39FF7A),
        fg = Color(0xFF14122E),
        muted = Color(0xFF5B5A85),
        lessonAccent = Color(0xFFC4157F),
        breakAccent = Color(0xFF087F9E),
        beforeAccent = Color(0xFFB86E00),
        brandAccent = Color(0xFF00A844),
        ledGradient = SuliBellLedGradient,
        isDark = false
    )

    SuliBellThemeId.CHRISTMAS -> SuliBellPalette(
        bg = Color(0xFF05160E),
        panel = Color(0xEB081E14),
        panelElevated = Color(0xFF0E2C1E),
        keyBg = Color(0xFF0B291B),
        edge = Color(0x80FFD166),
        line = Color(0x3DFFD166),
        grid = Color(0x14FFD166),
        tileBg = Color(0xFF061B12),
        tileFg = Color(0xFFFFD166),
        fg = Color(0xFFF4FBF6),
        muted = Color(0xFFA8CDB8),
        lessonAccent = Color(0xFFE63946),
        breakAccent = Color(0xFF2ECC71),
        beforeAccent = Color(0xFFFFD166),
        brandAccent = Color(0xFFFFD166),
        ledGradient = ChristmasLedGradient,
        isDark = true
    )

    SuliBellThemeId.CHRISTMAS_LIGHT -> SuliBellPalette(
        bg = Color(0xFFF3FAF5),
        panel = Color(0xEBFFFFFF),
        panelElevated = Color(0xFFE3F3E8),
        keyBg = Color(0xFFFFFFFF),
        edge = Color(0x6BB91C1C),
        line = Color(0x3D166534),
        grid = Color(0x12166534),
        tileBg = Color(0xFF0B2819),
        tileFg = Color(0xFFFFD166),
        fg = Color(0xFF102A1C),
        muted = Color(0xFF466B56),
        lessonAccent = Color(0xFFC81E32),
        breakAccent = Color(0xFF15803D),
        beforeAccent = Color(0xFFB45309),
        brandAccent = Color(0xFFB45309),
        ledGradient = ChristmasLedGradient,
        isDark = false
    )

    SuliBellThemeId.AURORA -> SuliBellPalette(
        bg = Color(0xFF040B18),
        panel = Color(0xD9081426),
        panelElevated = Color(0xFF0E203B),
        keyBg = Color(0xFF0B1C34),
        edge = Color(0x8538E8FF),
        line = Color(0x472EE6A6),
        grid = Color(0x1438E8FF),
        tileBg = Color(0xFF061426),
        tileFg = Color(0xFF2EE6A6),
        fg = Color(0xFFEFFAFF),
        muted = Color(0xFF9CC4D8),
        lessonAccent = Color(0xFF2EE6A6),
        breakAccent = Color(0xFF38E8FF),
        beforeAccent = Color(0xFFA855F7),
        brandAccent = Color(0xFF2EE6A6),
        ledGradient = AuroraLedGradient,
        isDark = true
    )

    SuliBellThemeId.GINGERBREAD -> SuliBellPalette(
        bg = Color(0xFF170C06),
        panel = Color(0xD624140B),
        panelElevated = Color(0xFF311B0F),
        keyBg = Color(0xFF2A170C),
        edge = Color(0x85FBBF24),
        line = Color(0x47F59E0B),
        grid = Color(0x14F59E0B),
        tileBg = Color(0xFF1F1108),
        tileFg = Color(0xFFFDE68A),
        fg = Color(0xFFFFF7ED),
        muted = Color(0xFFD8B594),
        lessonAccent = Color(0xFFE11D48),
        breakAccent = Color(0xFFF59E0B),
        beforeAccent = Color(0xFFFDE68A),
        brandAccent = Color(0xFFFBBF24),
        ledGradient = GingerbreadLedGradient,
        isDark = true
    )

    SuliBellThemeId.CYBERPUNK_PURPLE -> SuliBellPalette(
        bg = Color(0xFF090414),
        panel = Color(0xEB130926),
        panelElevated = Color(0xFF1E0F3B),
        keyBg = Color(0xFF211142),
        edge = Color(0x80B026FF),
        line = Color(0x4D7A32CC),
        grid = Color(0x14B026FF),
        tileBg = Color(0xFF0C051A),
        tileFg = Color(0xFFD56BFF),
        fg = Color(0xFFF6EEFF),
        muted = Color(0xFFB39CD9),
        lessonAccent = Color(0xFFFF3FD2),
        breakAccent = Color(0xFF2DE2FF),
        beforeAccent = Color(0xFFFFB02E),
        brandAccent = Color(0xFFB026FF),
        ledGradient = SuliBellLedGradient,
        isDark = true
    )

    SuliBellThemeId.BLOOD_RED -> SuliBellPalette(
        bg = Color(0xFF110409),
        panel = Color(0xEB1C0810),
        panelElevated = Color(0xFF290C18),
        keyBg = Color(0xFF2A0C18),
        edge = Color(0x80FF2A55),
        line = Color(0x4D992440),
        grid = Color(0x14FF2A55),
        tileBg = Color(0xFF12040A),
        tileFg = Color(0xFFFF3864),
        fg = Color(0xFFFFEFF3),
        muted = Color(0xFFD19AA8),
        lessonAccent = Color(0xFFFF2A55),
        breakAccent = Color(0xFF2DE2FF),
        beforeAccent = Color(0xFFFFB02E),
        brandAccent = Color(0xFFFF2A55),
        ledGradient = SuliBellLedGradient,
        isDark = true
    )

    SuliBellThemeId.OLED_BLACK -> SuliBellPalette(
        bg = Color(0xFF000000),
        panel = Color(0xFA090A10),
        panelElevated = Color(0xFF14151E),
        keyBg = Color(0xFF141520),
        edge = Color(0x55E5E7EB),
        line = Color(0x339CA3AF),
        grid = Color(0x0DFFFFFF),
        tileBg = Color(0xFF050508),
        tileFg = Color(0xFFE5E7EB),
        fg = Color(0xFFF9FAFB),
        muted = Color(0xFF9CA3AF),
        lessonAccent = Color(0xFFFF4FC3),
        breakAccent = Color(0xFF2DE2FF),
        beforeAccent = Color(0xFFFFB02E),
        brandAccent = Color(0xFFE5E7EB),
        ledGradient = SuliBellLedGradient,
        isDark = true
    )

    SuliBellThemeId.GOLD_VIP -> SuliBellPalette(
        bg = Color(0xFF0D0A03),
        panel = Color(0xEB171207),
        panelElevated = Color(0xFF221B0B),
        keyBg = Color(0xFF241D0B),
        edge = Color(0x80FFD700),
        line = Color(0x4D9B7E1C),
        grid = Color(0x14FFD700),
        tileBg = Color(0xFF0E0B04),
        tileFg = Color(0xFFFFD700),
        fg = Color(0xFFFFFAEB),
        muted = Color(0xFFCBBBA0),
        lessonAccent = Color(0xFFFFD700),
        breakAccent = Color(0xFF2DE2FF),
        beforeAccent = Color(0xFFFFB02E),
        brandAccent = Color(0xFFFFD700),
        ledGradient = SuliBellLedGradient,
        isDark = true
    )
}

private val SuliBellTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun SuliBellTheme(
    themeId: SuliBellThemeId = SuliBellThemeId.NEON_DARK,
    content: @Composable () -> Unit
) {
    val palette = paletteForTheme(themeId)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.brandAccent,
            onPrimary = Color.Black,
            secondary = palette.breakAccent,
            onSecondary = Color.Black,
            tertiary = palette.lessonAccent,
            background = palette.bg,
            onBackground = palette.fg,
            surface = palette.panel,
            onSurface = palette.fg,
            surfaceVariant = palette.panelElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.line
        )
    } else {
        lightColorScheme(
            primary = palette.brandAccent,
            onPrimary = Color.White,
            secondary = palette.breakAccent,
            onSecondary = Color.White,
            tertiary = palette.lessonAccent,
            background = palette.bg,
            onBackground = palette.fg,
            surface = palette.panel,
            onSurface = palette.fg,
            surfaceVariant = palette.panelElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.line
        )
    }

    CompositionLocalProvider(LocalSuliBellPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SuliBellTypography,
            content = content
        )
    }
}
