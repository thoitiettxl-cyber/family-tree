package com.familytree.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Heirloom Botanical Glass tokens.
 *
 * The palette is pulled directly from the adaptive app icon: an abyssal pine/teal
 * backdrop, bioluminescent mint and warm amber light orbs, and a warm cream lens.
 */
object HeirloomColors {
    val Abyss = Color(0xFF0A2A33)
    val DeepPine = Color(0xFF0F3D3A)
    val Teal = Color(0xFF17635A)
    val Pine = Color(0xFF17635A)
    val PineDark = Color(0xFF0E3A37)
    val Ink = Color(0xFF172320)
    val InkSoft = Color(0xFF4B5B56)
    val Mint = Color(0xFF7FE0CA)
    val Seafoam = Color(0xFF5ED6BE)
    val Amber = Color(0xFFF6B85B)
    val AmberDeep = Color(0xFFB86E18)
    val Cream = Color(0xFFFFF4DF)
    val Ivory = Color(0xFFFFFBF2)
    val Paper = Color(0xFFF6F0E3)
    val Mist = Color(0xFFE4EDE6)
    val SageLine = Color(0xFFC9D7D0)
    val Night = Color(0xFF081D21)
    val NightSurface = Color(0xFF0D272A)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF17635A),
    onPrimary = Color(0xFFFFF4DF),
    primaryContainer = Color(0xFFCFE7DC),
    onPrimaryContainer = Color(0xFF0B2E2B),
    inversePrimary = Color(0xFF7FE0CA),
    secondary = Color(0xFF96570F),
    onSecondary = Color(0xFFFFF8EC),
    secondaryContainer = Color(0xFFFBE3B8),
    onSecondaryContainer = Color(0xFF4A2C00),
    tertiary = Color(0xFF2E8A79),
    onTertiary = Color(0xFFFFF4DF),
    tertiaryContainer = Color(0xFFC9EFE5),
    onTertiaryContainer = Color(0xFF06332C),
    background = Color(0xFFF6F0E3),
    onBackground = Color(0xFF172320),
    surface = Color(0xFFFDF9F0),
    onSurface = Color(0xFF172320),
    surfaceVariant = Color(0xFFE4EBE4),
    onSurfaceVariant = Color(0xFF4B5B56),
    surfaceTint = Color(0xFF17635A),
    inverseSurface = Color(0xFF12302F),
    inverseOnSurface = Color(0xFFFFF1E3),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF7D938C),
    outlineVariant = Color(0xFFC9D7D0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFDF8),
    surfaceContainer = Color(0xFFF5F0E4),
    surfaceContainerHigh = Color(0xFFEFEADF),
    surfaceContainerHighest = Color(0xFFE8E3D8),
    surfaceContainerLow = Color(0xFFFBF6EA),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceDim = Color(0xFFDDDACC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FE0CA),
    onPrimary = Color(0xFF052E29),
    primaryContainer = Color(0xFF174B45),
    onPrimaryContainer = Color(0xFFCDEFE6),
    inversePrimary = Color(0xFF17635A),
    secondary = Color(0xFFF6B85B),
    onSecondary = Color(0xFF422B00),
    secondaryContainer = Color(0xFF5B3F12),
    onSecondaryContainer = Color(0xFFFDE3B8),
    tertiary = Color(0xFF5ED6BE),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF124A42),
    onTertiaryContainer = Color(0xFFB8F2E4),
    background = Color(0xFF081D21),
    onBackground = Color(0xFFE9F1EA),
    surface = Color(0xFF0D272A),
    onSurface = Color(0xFFEAF2EC),
    surfaceVariant = Color(0xFF17393A),
    onSurfaceVariant = Color(0xFFB7CCC6),
    surfaceTint = Color(0xFF7FE0CA),
    inverseSurface = Color(0xFFEAF2EC),
    inverseOnSurface = Color(0xFF0D272A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF7D9891),
    outlineVariant = Color(0xFF294B4B),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1E4547),
    surfaceContainer = Color(0xFF102C2E),
    surfaceContainerHigh = Color(0xFF143336),
    surfaceContainerHighest = Color(0xFF193D3F),
    surfaceContainerLow = Color(0xFF0C2528),
    surfaceContainerLowest = Color(0xFF0A2225),
    surfaceDim = Color(0xFF081D21),
)

private val HeirloomTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 46.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.5.sp,
    ),
)

@Composable
fun FamilyTreeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = HeirloomTypography,
        content = content,
    )
}

/**
 * Opaque, painterly Heirloom backdrop rendered behind all app content (including the
 * floating nav bar) so the layer backdrop never captures transparent pixels.
 *
 * Mirrors the icon composition: deep botanical gradient, warm amber orb, mint orb, and a
 * very faint lens + family-tree watermark.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f

    Box(modifier.fillMaxSize().background(colors.background)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val top = if (isDark) HeirloomColors.Night else HeirloomColors.Cream
            val mid = if (isDark) Color(0xFF0B2D31) else Color(0xFFE9F1E9)
            val bottom = if (isDark) Color(0xFF0D3A39) else Color(0xFFDCEAE1)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(top, mid, bottom),
                    start = Offset.Zero,
                    end = Offset(w, h),
                ),
            )

            val maxDim = maxOf(w, h)
            val amberCenter = Offset(w * 0.86f, h * 0.10f)
            val amberRadius = maxDim * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HeirloomColors.Amber.copy(alpha = if (isDark) 0.20f else 0.24f),
                        Color.Transparent,
                    ),
                    center = amberCenter,
                    radius = amberRadius,
                ),
                radius = amberRadius,
                center = amberCenter,
            )

            val mintCenter = Offset(w * 0.12f, h * 0.84f)
            val mintRadius = maxDim * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HeirloomColors.Seafoam.copy(alpha = if (isDark) 0.22f else 0.22f),
                        Color.Transparent,
                    ),
                    center = mintCenter,
                    radius = mintRadius,
                ),
                radius = mintRadius,
                center = mintCenter,
            )

            val pineCenter = Offset(w * 0.18f, h * 0.12f)
            val pineRadius = maxDim * 0.58f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HeirloomColors.Teal.copy(alpha = if (isDark) 0.25f else 0.12f),
                        Color.Transparent,
                    ),
                    center = pineCenter,
                    radius = pineRadius,
                ),
                radius = pineRadius,
                center = pineCenter,
            )

            // Faint botanical tree + lens watermark, anchored right of center.
            val watermark = if (isDark) {
                HeirloomColors.Mint.copy(alpha = 0.055f)
            } else {
                HeirloomColors.Pine.copy(alpha = 0.055f)
            }
            val cx = w * 0.80f
            val cy = h * 0.44f
            val r = minOf(w, h) * 0.23f
            drawCircle(
                color = watermark,
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4.dp.toPx()),
            )
            val rootY = cy + r * 0.60f
            val midY = cy + r * 0.10f
            val topY = cy - r * 0.48f
            val branch = Path().apply {
                moveTo(cx, rootY)
                lineTo(cx, midY)
                cubicTo(cx, midY - r * 0.06f, cx - r * 0.42f, midY - r * 0.02f, cx - r * 0.42f, topY)
                cubicTo(cx, midY - r * 0.06f, cx + r * 0.42f, midY - r * 0.02f, cx + r * 0.42f, topY)
                moveTo(cx, midY)
                cubicTo(cx, midY - r * 0.06f, cx - r * 0.14f, midY - r * 0.08f, cx - r * 0.14f, topY + r * 0.14f)
                cubicTo(cx, midY - r * 0.06f, cx + r * 0.14f, midY - r * 0.08f, cx + r * 0.14f, topY + r * 0.14f)
            }
            drawPath(
                path = branch,
                color = watermark,
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
            )
            val dotR = r * 0.075f
            for (dot in listOf(
                Offset(cx - r * 0.42f, topY),
                Offset(cx - r * 0.14f, topY + r * 0.14f),
                Offset(cx + r * 0.14f, topY + r * 0.14f),
                Offset(cx + r * 0.42f, topY),
                Offset(cx, rootY),
            )) {
                drawCircle(color = watermark, radius = dotR, center = dot)
            }

            // Soft vignette at the bottom for legibility behind the glass bar.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        (if (isDark) HeirloomColors.Abyss else HeirloomColors.DeepPine)
                            .copy(alpha = if (isDark) 0.28f else 0.06f),
                    ),
                    startY = h * 0.72f,
                    endY = h,
                ),
            )
        }
    }
}
