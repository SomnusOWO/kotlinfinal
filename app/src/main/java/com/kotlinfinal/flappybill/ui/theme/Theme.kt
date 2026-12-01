package com.kotlinfinal.flappybill.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NavyDark = Color(0xFF0B1C38)
val NavyCard = Color(0xE810254A)
val NavyBorder = Color(0xFF3A5F9C)
val RoyalBlue = Color(0xFF1D4F91)
val CrimsonRed = Color(0xFFB22234)
val PresidentialGold = Color(0xFFFFD54F)
val DeepGold = Color(0xFFD8A930)
val ParchmentCream = Color(0xFFF7F2E4)
val SkyCyan = Color(0xFF64D8FF)
val FilibusterViolet = Color(0xFFD09CFF)
val EmeraldLawn = Color(0xFF3E9C5C)

private val FlappyBillColorScheme = darkColorScheme(
    primary = PresidentialGold,
    onPrimary = NavyDark,
    secondary = CrimsonRed,
    onSecondary = ParchmentCream,
    tertiary = SkyCyan,
    onTertiary = NavyDark,
    background = NavyDark,
    onBackground = ParchmentCream,
    surface = NavyCard,
    onSurface = ParchmentCream,
    surfaceVariant = RoyalBlue,
    onSurfaceVariant = ParchmentCream,
    outline = NavyBorder
)

private val FlappyBillTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        letterSpacing = 1.5.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        letterSpacing = 0.8.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun FlappyBillTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FlappyBillColorScheme,
        typography = FlappyBillTypography,
        content = content
    )
}
