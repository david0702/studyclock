package com.dsh.studyclock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.dsh.studyclock.data.CodexTier

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB9F0E0),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF4A635C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8DF),
    onSecondaryContainer = Color(0xFF05201A),
    tertiary = Color(0xFF9A6700),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE6B0),
    onTertiaryContainer = Color(0xFF2E1B00),
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF171B1A),
    surface = Color(0xFFF6F8F7),
    onSurface = Color(0xFF171B1A),
    surfaceVariant = Color(0xFFDFE6E3),
    onSurfaceVariant = Color(0xFF434E4A),
    outline = Color(0xFF6F7975),
    outlineVariant = Color(0xFFC7D0CC),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5BD9BE),
    onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF005142),
    onPrimaryContainer = Color(0xFFB9F0E0),
    secondary = Color(0xFFB1CCC3),
    onSecondary = Color(0xFF1D352F),
    secondaryContainer = Color(0xFF324B44),
    onSecondaryContainer = Color(0xFFCCE8DF),
    tertiary = Color(0xFFE7C26B),
    onTertiary = Color(0xFF3A2900),
    tertiaryContainer = Color(0xFF4E380B),
    onTertiaryContainer = Color(0xFFFFE7B0),
    background = Color(0xFF0C1010),
    onBackground = Color(0xFFE2E6E5),
    surface = Color(0xFF0C1010),
    onSurface = Color(0xFFE2E6E5),
    surfaceVariant = Color(0xFF232A29),
    onSurfaceVariant = Color(0xFFB3BEB9),
    outline = Color(0xFF7B8581),
    outlineVariant = Color(0xFF2F3836),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** 图鉴四档视觉层级色板（亮暗双模式高对比校准）。 */
object CodexColors {
    @Composable
    fun accent(tier: CodexTier): Color {
        val dark = isSystemInDarkTheme()
        return when (tier) {
            CodexTier.R -> if (dark) Color(0xFF8FB4AF) else Color(0xFF3E6B64)
            CodexTier.SR -> if (dark) Color(0xFF8DB5FF) else Color(0xFF2E5DB0)
            CodexTier.SSR -> if (dark) Color(0xFFEAC773) else Color(0xFF9D6E10)
            CodexTier.EX -> if (dark) Color(0xFFD6B4FF) else Color(0xFF6B3FB5)
        }
    }

    @Composable
    fun secondaryAccent(tier: CodexTier): Color {
        val dark = isSystemInDarkTheme()
        return when (tier) {
            CodexTier.R -> if (dark) Color(0xFF5D7A76) else Color(0xFF74968F)
            CodexTier.SR -> if (dark) Color(0xFF5778C7) else Color(0xFF6B8FD1)
            CodexTier.SSR -> if (dark) Color(0xFFB88A2E) else Color(0xFFC99B38)
            CodexTier.EX -> if (dark) Color(0xFF7CE8E0) else Color(0xFF2A9D99)
        }
    }

    @Composable
    fun cardBg(tier: CodexTier): Color {
        val dark = isSystemInDarkTheme()
        return when (tier) {
            CodexTier.R -> if (dark) Color(0xFF151C1B) else Color(0xFFECF1EF)
            CodexTier.SR -> if (dark) Color(0xFF141B2B) else Color(0xFFEBF0FA)
            CodexTier.SSR -> if (dark) Color(0xFF211B10) else Color(0xFFFBF3E1)
            CodexTier.EX -> if (dark) Color(0xFF1A1527) else Color(0xFFF2ECFA)
        }
    }

    @Composable
    fun trimGold(): Color = if (isSystemInDarkTheme()) Color(0xFFF0D284) else Color(0xFFB8841B)

    @Composable
    fun trimBg(): Color = if (isSystemInDarkTheme()) Color(0xFF2A2212) else Color(0xFFFDF4DE)

    @Composable
    fun emptySlotBg(): Color = if (isSystemInDarkTheme()) Color(0xFF131818) else Color(0xFFEDF1EF)

    @Composable
    fun seenSilhouette(): Color = if (isSystemInDarkTheme()) Color(0xFF5A6563) else Color(0xFF8C9794)

    @Composable
    fun noticeDot(): Color = if (isSystemInDarkTheme()) Color(0xFFEEC96D) else Color(0xFFC68A12)

    @Composable
    fun cardSurface(): Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
}

@Composable
fun StudyClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
