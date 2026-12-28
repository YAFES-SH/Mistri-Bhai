package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.localization.AppLanguage

private val LightColorScheme = lightColorScheme(
    primary = BengalEmerald,
    onPrimary = Color.White,
    primaryContainer = BengalMintContainer,
    onPrimaryContainer = OnBengalMint,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = OnMarigoldContainer,
    tertiary = PadmaTeal,
    onTertiary = Color.White,
    tertiaryContainer = PadmaMistContainer,
    onTertiaryContainer = OnPadmaMist,
    background = CrispOffWhite,
    onBackground = InkSlate,
    surface = PureCardWhite,
    onSurface = InkSlate,
    surfaceVariant = SoftNeutralMid,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureCardWhite,
    surfaceContainerLow = SoftNeutralLow,
    surfaceContainer = SoftNeutralMid,
    surfaceContainerHigh = SoftNeutralHigh,
    surfaceContainerHighest = Color(0xFFD0D8D1),
    outline = OutlineCrisp,
    outlineVariant = OutlineHairline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer
)

val MistriShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MistriBhaiTheme(
    language: AppLanguage = AppLanguage.BN,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = typographyFor(language),
        shapes = MistriShapes,
        content = content
    )
}
