package com.kasirwarung.pos.ui.theme

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.kasirwarung.pos.AppConfig
import com.kasirwarung.pos.service.AppThemeStyle

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.IOS_LIGHT }

object BrandColors {
    val Primary: Color = Color(AppConfig.PRIMARY_COLOR_HEX)
    val Success = Color(0xFF248A3D)
    val SuccessDark = Color(0xFF30D158)
    val SuccessContainerLight = Color(0xFFE8F7EC)
    val SuccessContainerDark = Color(0xFF132D1B)
    val Warning = Color(0xFFD97706)
    val WarningDark = Color(0xFFFF9F0A)
    val WarningContainerLight = Color(0xFFFEF3C7)
    val WarningContainerDark = Color(0xFF33230A)
    val Danger = Color(0xFFFF3B30)
    val DangerDark = Color(0xFFFF453A)
    val WhatsAppGreen = Color(0xFF25D366)
    val WhatsAppDarkGreen = Color(0xFF128C7E)
}

private val IosLightColors = lightColorScheme(
    primary = BrandColors.Primary,
    onPrimary = Color.White,
    primaryContainer = BrandColors.Primary.copy(alpha = 0.13f),
    onPrimaryContainer = BrandColors.Primary,
    secondary = Color(0xFF5856D6),
    onSecondary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
    error = BrandColors.Danger,
    onError = Color.White
)

private val FrostedBlurColors = lightColorScheme(
    primary = BrandColors.Primary,
    onPrimary = Color.White,
    primaryContainer = BrandColors.Primary.copy(alpha = 0.15f),
    onPrimaryContainer = BrandColors.Primary,
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color.White,
    background = Color(0xFFEEF3FA),
    onBackground = Color(0xFF14171F),
    surface = Color(0xB8FFFFFF),
    onSurface = Color(0xFF14171F),
    surfaceVariant = Color(0x99E8EDF5),
    onSurfaceVariant = Color(0xFF535A6B),
    outline = Color(0xD9FFFFFF),
    outlineVariant = Color(0xCCFFFFFF),
    error = BrandColors.Danger,
    onError = Color.White
)

private val LiquidGlassColors = lightColorScheme(
    primary = BrandColors.Primary,
    onPrimary = Color.White,
    primaryContainer = BrandColors.Primary.copy(alpha = 0.16f),
    onPrimaryContainer = Color(0xFF0055CC),
    secondary = Color(0xFF32ADE6),
    onSecondary = Color.White,
    background = Color(0xFFE7F0FF),
    onBackground = Color(0xFF101828),
    surface = Color(0xC7FFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0x9CEAF2FF),
    onSurfaceVariant = Color(0xFF475467),
    outline = Color(0xF2FFFFFF),
    outlineVariant = Color(0xE0FFFFFF),
    error = BrandColors.Danger,
    onError = Color.White
)

private val IosDarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A84FF).copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFF7D7AFF),
    onSecondary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989D),
    outline = Color(0xFF3A3A3C),
    outlineVariant = Color(0xFF2C2C2E),
    error = BrandColors.DangerDark,
    onError = Color.White
)

private val IosLatestTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun KasirWarungTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.IOS_LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = themeStyle == AppThemeStyle.IOS_DARK
    val colorScheme = when (themeStyle) {
        AppThemeStyle.IOS_LIGHT -> IosLightColors
        AppThemeStyle.FROSTED_BLUR -> FrostedBlurColors
        AppThemeStyle.LIQUID_GLASS -> LiquidGlassColors
        AppThemeStyle.IOS_DARK -> IosDarkColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = if (isDark) {
                    Color(0xFF1C1C1E).toArgb()
                } else {
                    colorScheme.background.toArgb()
                }
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalAppThemeStyle provides themeStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IosLatestTypography,
            content = content
        )
    }
}

/**
 * Latar belakang adaptif berkinerja tinggi (tanpa RenderEffect berat) agar tampilan
 * iOS Light, Frosted Blur, dan Liquid Glass tampil mewah sekaligus tetap 60fps di HP RAM 2GB–3GB.
 */
@Composable
fun AmbientThemeBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalAppThemeStyle.current

    Box(modifier = modifier.fillMaxSize()) {
        when (style) {
            AppThemeStyle.IOS_LIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }

            AppThemeStyle.IOS_DARK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                )
            }

            AppThemeStyle.FROSTED_BLUR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFEAF1FF),
                                    Color(0xFFF4EFFC),
                                    Color(0xFFEBF7F3)
                                )
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x55007AFF),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.12f),
                            radius = size.width * 0.72f
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x44AF52DE),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.45f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.45f),
                        radius = size.width * 0.65f
                    )
                }
            }

            AppThemeStyle.LIQUID_GLASS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFDCEBFF),
                                    Color(0xFFEAF4FF),
                                    Color(0xFFE2F5F0),
                                    Color(0xFFECE9FF)
                                )
                            )
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x6632ADE6),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.10f),
                            radius = size.width * 0.78f
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.10f),
                        radius = size.width * 0.78f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x55007AFF),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.10f, size.height * 0.55f),
                            radius = size.width * 0.75f
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.55f),
                        radius = size.width * 0.75f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x4D34C759),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.75f, size.height * 0.88f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.75f, size.height * 0.88f),
                        radius = size.width * 0.65f
                    )
                }
            }
        }
        content()
    }
}
