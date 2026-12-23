package com.rupeelens.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource

// Brand & source colors
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldSoft = Color(0xFF34D399)
val SlateBgDark = Color(0xFF0B1120)
val SlateCardDark = Color(0xFF131C2F)
val SlateCardElevated = Color(0xFF1B2640)
val SlateOutlineDark = Color(0xFF24324E)

val LightBg = Color(0xFFF4F6FA)
val LightCard = Color(0xFFFFFFFF)
val LightCardElevated = Color(0xFFEEF2F8)
val LightOutline = Color(0xFFE2E8F0)

// Source accents
val IciciOrange = Color(0xFFF97316)
val AxisRose = Color(0xFFE11D48)
val PhonePePurple = Color(0xFF7C3AED)
val OtherUpiBlue = Color(0xFF3B82F6)
val ManualTeal = Color(0xFF0D9488)
val WarningAmber = Color(0xFFF59E0B)
val DangerRed = Color(0xFFEF4444)

private val DarkColors = darkColorScheme(
    primary = EmeraldSoft,
    onPrimary = Color(0xFF042F1E),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = PhonePePurple,
    onSecondary = Color.White,
    background = SlateBgDark,
    onBackground = Color(0xFFF1F5F9),
    surface = SlateCardDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateCardElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = SlateOutlineDark,
    error = DangerRed
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = PhonePePurple,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = Color(0xFF0F172A),
    surface = LightCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = Color(0xFF64748B),
    outline = LightOutline,
    error = DangerRed
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium)
)

fun sourceColor(source: ExpenseSource): Color = when (source) {
    ExpenseSource.ICICI_CARD -> IciciOrange
    ExpenseSource.AXIS_CARD -> AxisRose
    ExpenseSource.PHONEPE_UPI -> PhonePePurple
    ExpenseSource.OTHER_UPI -> OtherUpiBlue
    ExpenseSource.MANUAL -> ManualTeal
}

fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.FOOD -> Color(0xFFF97316)
    ExpenseCategory.GROCERIES -> Color(0xFF10B981)
    ExpenseCategory.SHOPPING -> Color(0xFFEC4899)
    ExpenseCategory.TRAVEL -> Color(0xFF3B82F6)
    ExpenseCategory.BILLS -> Color(0xFFF59E0B)
    ExpenseCategory.ENTERTAINMENT -> Color(0xFF8B5CF6)
    ExpenseCategory.HEALTH -> Color(0xFF14B8A6)
    ExpenseCategory.TRANSFERS -> Color(0xFF6366F1)
    ExpenseCategory.OTHER -> Color(0xFF64748B)
}

@Composable
fun RupeeLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
