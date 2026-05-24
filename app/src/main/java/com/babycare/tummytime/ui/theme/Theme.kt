package com.babycare.tummytime.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush

private val BabyColors = lightColorScheme(
    primary = BabyPinkDeep,
    onPrimary = SoftInk,
    primaryContainer = BabyPink,
    onPrimaryContainer = SoftInk,
    secondary = BabyBlueDeep,
    onSecondary = SoftInk,
    secondaryContainer = BabyBlue,
    onSecondaryContainer = SoftInk,
    tertiary = LeafGreen,
    onTertiary = SoftInk,
    tertiaryContainer = BabyMint,
    onTertiaryContainer = SoftInk,
    background = Cream,
    onBackground = SoftInk,
    surface = SoftCloud,
    onSurface = SoftInk,
    surfaceVariant = BabyYellow,
    onSurfaceVariant = SoftInk,
    error = Coral,
    onError = SoftInk
)

@Composable
fun TummyTimeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BabyColors,
        typography = BabyTypography
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
            content()
        }
    }
}

val SkyBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(BabyPink, BabyPeach, BabyYellow)
    )
