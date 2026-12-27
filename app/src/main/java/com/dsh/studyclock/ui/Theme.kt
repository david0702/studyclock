package com.dsh.studyclock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.dsh.studyclock.data.Rarity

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
    background = Color(0xFFF6F9F7),
    onBackground = Color(0xFF191C1B),
    surface = Color(0xFFF6F9F7),
    onSurface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFFDAE5DF),
    onSurfaceVariant = Color(0xFF3F4945),
    outline = Color(0xFF6F7975),
    outlineVariant = Color(0xFFC2CCC7),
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
    tertiary = Color(0xFFF5C451),
    onTertiary = Color(0xFF3D2700),
    tertiaryContainer = Color(0xFF5B3D00),
    onTertiaryContainer = Color(0xFFFFE6B0),
    background = Color(0xFF0E1412),
    onBackground = Color(0xFFDFE4E0),
    surface = Color(0xFF0E1412),
    onSurface = Color(0xFFDFE4E0),
    surfaceVariant = Color(0xFF2D3834),
    onSurfaceVariant = Color(0xFFBCC7C2),
    outline = Color(0xFF89938E),
    outlineVariant = Color(0xFF3B4742),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** 亮暗双模式适配的稀有度与激励色板。 */
object RewardColors {
    @Composable
    fun gold(): Color = if (isSystemInDarkTheme()) Color(0xFFF5C451) else Color(0xFFB87900)

    @Composable
    fun goldContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF3E2D0A) else Color(0xFFFFF1CE)

    @Composable
    fun flame(): Color = if (isSystemInDarkTheme()) Color(0xFFFF8F5A) else Color(0xFFD9531E)

    @Composable
    fun flameContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF3F1E10) else Color(0xFFFFE8DC)

    @Composable
    fun rarityAccent(rarity: Rarity): Color = when (rarity) {
        Rarity.N -> if (isSystemInDarkTheme()) Color(0xFFAABBC4) else Color(0xFF546E7A)
        Rarity.R -> if (isSystemInDarkTheme()) Color(0xFF6FB1FF) else Color(0xFF1D68B8)
        Rarity.SR -> if (isSystemInDarkTheme()) Color(0xFFC49BFF) else Color(0xFF6D28D9)
        Rarity.SSR -> if (isSystemInDarkTheme()) Color(0xFFFBBF24) else Color(0xFFB45309)
    }

    @Composable
    fun raritySurface(rarity: Rarity): Color = when (rarity) {
        Rarity.N -> if (isSystemInDarkTheme()) Color(0xFF212B2F) else Color(0xFFEDF1F3)
        Rarity.R -> if (isSystemInDarkTheme()) Color(0xFF13263B) else Color(0xFFE8F2FC)
        Rarity.SR -> if (isSystemInDarkTheme()) Color(0xFF261A3D) else Color(0xFFF3ECFF)
        Rarity.SSR -> if (isSystemInDarkTheme()) Color(0xFF3B2A0A) else Color(0xFFFFF4D6)
    }

    @Composable
    fun cardSurface(): Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
}

@Composable
fun StudyClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
