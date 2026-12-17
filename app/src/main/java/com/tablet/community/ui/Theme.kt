package com.tablet.community.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// 品牌色：暖白底 + 小米橙强调色 + 深炭色导航栏，适配平板横屏。
// ---------------------------------------------------------------------------
val Orange = Color(0xFFFF6900)
val OrangeDark = Color(0xFFD95300)
val OrangeDeep = Color(0xFF9A3B00)
val OrangeSoft = Color(0xFFFFF1E5)
val OrangeLight = Color(0xFFFFE0C6)

val Ink = Color(0xFF1D1B18)
val InkSoft = Color(0xFF635D55)
val InkFaint = Color(0xFF958D82)
val InkGhost = Color(0xFFB8B0A5)

val Cream = Color(0xFFF5F2EC)
val CreamDeep = Color(0xFFEDE8DF)
val CardWhite = Color(0xFFFFFFFF)
val Line = Color(0xFFE9E3D9)
val LineSoft = Color(0xFFF2EEE7)

val Green = Color(0xFF157A4A)
val GreenSoft = Color(0xFFE7F6EE)
val Blue = Color(0xFF2563EB)
val BlueSoft = Color(0xFFEAF1FF)
val Amber = Color(0xFFB45309)
val AmberSoft = Color(0xFFFFF4E4)
val Red = Color(0xFFD14343)
val RedSoft = Color(0xFFFDECEC)
val Purple = Color(0xFF6D4FD8)
val PurpleSoft = Color(0xFFF0ECFF)

val RailBg = Color(0xFF1B1917)
val RailBgSoft = Color(0xFF292622)
val RailMuted = Color(0xFFA9A197)
val RailDim = Color(0xFF7C756D)

/** 本地测试配图使用的渐变配色，全部由 Compose 绘制，无外部图片依赖。 */
val CoverPalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFFF7A2F), Color(0xFFFFB25C), Color(0xFFFFE0B2)),
    listOf(Color(0xFF245F5B), Color(0xFF5CA396), Color(0xFFCDE6D6)),
    listOf(Color(0xFF4F52C9), Color(0xFF8E86EA), Color(0xFFE1D9FF)),
    listOf(Color(0xFF24262B), Color(0xFF4B505B), Color(0xFFE7A33E)),
    listOf(Color(0xFFA64B12), Color(0xFFDD9955), Color(0xFFF7E3C3)),
    listOf(Color(0xFF1D4FB8), Color(0xFF5B9AF0), Color(0xFFD7E8FD)),
    listOf(Color(0xFFB13A67), Color(0xFFEE82AA), Color(0xFFFBE0EB)),
    listOf(Color(0xFF1D6B45), Color(0xFF63B07F), Color(0xFFD8F0DF))
)

fun coverPalette(index: Int): List<Color> = CoverPalettes[((index % CoverPalettes.size) + CoverPalettes.size) % CoverPalettes.size]

private val AppColorScheme = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = OrangeSoft,
    onPrimaryContainer = OrangeDeep,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = CreamDeep,
    onSecondaryContainer = Ink,
    tertiary = Green,
    onTertiary = Color.White,
    tertiaryContainer = GreenSoft,
    onTertiaryContainer = Green,
    background = Cream,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0ECE4),
    onSurfaceVariant = InkSoft,
    outline = Line,
    outlineVariant = Color(0xFFD9D2C7),
    error = Red,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = Red,
    scrim = Color(0x99000000)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 25.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TabletCommunityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
