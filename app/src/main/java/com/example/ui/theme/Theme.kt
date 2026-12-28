package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerSemanticColors(
    val receivable: Color,
    val receivableContainer: Color,
    val payable: Color,
    val payableContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val subtleDivider: Color,
    val settledText: Color,
)

private val LightLedgerColors = LedgerSemanticColors(
    receivable = EmeraldReceivable,
    receivableContainer = EmeraldSoft,
    payable = CrimsonPrimary,
    payableContainer = CrimsonPrimarySoft,
    amber = AmberGold,
    amberContainer = AmberGoldSoft,
    headerStart = CrimsonPrimary,
    headerEnd = CrimsonPrimaryDark,
    subtleDivider = WarmOutlineSubtle,
    settledText = InkMuted,
)

private val DarkLedgerColors = LedgerSemanticColors(
    receivable = DarkEmerald,
    receivableContainer = DarkEmeraldContainer,
    payable = DarkCrimsonPrimary,
    payableContainer = DarkCrimsonContainer,
    amber = DarkAmber,
    amberContainer = DarkAmberContainer,
    headerStart = Color(0xFF7F1D1D),
    headerEnd = Color(0xFF450A0A),
    subtleDivider = DarkOutline,
    settledText = DarkInkSecondary,
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonPrimarySoft,
    onPrimaryContainer = CrimsonPrimaryDark,
    secondary = EmeraldReceivable,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = AmberGoldSoft,
    onTertiaryContainer = Color(0xFF78350F),
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = CrimsonBright,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = Color(0xFF2B090A),
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = Color(0xFFFECACA),
    secondary = DarkEmerald,
    onSecondary = Color(0xFF052E23),
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = DarkAmber,
    onTertiary = Color(0xFF2D1B03),
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF332D2A),
    error = DarkCrimsonPrimary,
    onError = Color(0xFF2B090A),
)

val TaliKhataShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object TaliKhataThemeTokens {
    val ledger: LedgerSemanticColors
        @Composable get() = LocalLedgerColors.current
}

@Composable
fun TaliKhataTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TaliKhataTypography,
            shapes = TaliKhataShapes,
            content = content,
        )
    }
}
