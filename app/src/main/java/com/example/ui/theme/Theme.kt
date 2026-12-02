package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MuscleTonikDarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = InkBlack,
    primaryContainer = ElectricLimeContainer,
    onPrimaryContainer = ElectricLime,
    secondary = PureWhite,
    onSecondary = InkBlack,
    secondaryContainer = ElevatedGraphite,
    onSecondaryContainer = PureWhite,
    tertiary = VerifiedBlue,
    onTertiary = PureWhite,
    background = DeepCharcoal,
    onBackground = PureWhite,
    surface = DarkGraphite,
    onSurface = PureWhite,
    surfaceVariant = ElevatedGraphite,
    onSurfaceVariant = CoolGrey,
    outline = GraphiteBorder,
    outlineVariant = MutedGrey,
    error = DiscountRed,
    onError = PureWhite
)

val MuscleTonikShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MuscleTonikTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MuscleTonikDarkColorScheme,
        typography = MuscleTonikTypography,
        shapes = MuscleTonikShapes,
        content = content
    )
}
