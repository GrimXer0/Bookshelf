package com.bookshelf.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import com.bookshelf.ui.theme.RoomLight
import com.bookshelf.ui.theme.WallTheme
import com.bookshelf.ui.theme.WallVignette

/**
 * The library wall background: a painted/plaster wall gradient with fixed-position
 * texture splashes, configurable wall color theme, and optional ambient lighting
 * (inspired by Robine's Books / Novely).
 */
@Composable
fun WallBackground(
    modifier: Modifier = Modifier,
    wallTheme: WallTheme = WallTheme.DARK_GREEN,
    roomLight: RoomLight = RoomLight.NONE,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Base wall gradient
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(wallTheme.top, wallTheme.middle, wallTheme.bottom),
                ),
            )
        }

        // Random splashes — deterministic per screen so they don't jump around.
        val splashes = remember {
            val rng = Random(20261224)
            List(26) {
                Splash(
                    x = rng.nextFloat(),
                    y = rng.nextFloat(),
                    radius = 40f + rng.nextFloat() * 120f,
                    light = rng.nextFloat() > 0.5f,
                    alpha = 0.03f + rng.nextFloat() * 0.05f,
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            splashes.forEach { splash ->
                val center = Offset(
                    x = splash.x * size.width,
                    y = splash.y * size.height,
                )
                val color = if (splash.light) {
                    Color(0xFFB8C4A8) // pale sage splash
                } else {
                    WallVignette // dark splash
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = splash.alpha),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = splash.radius.dp.toPx(),
                    ),
                    radius = splash.radius.dp.toPx(),
                    center = center,
                )
            }

            // Vignette: darken edges so the center feels lit, like the reference.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        WallVignette.copy(alpha = if (wallTheme.isLight) 0.18f else 0.55f),
                    ),
                    center = Offset(size.width / 2f, size.height * 0.35f),
                    radius = size.width * 1.1f,
                ),
            )

            // Ambient lighting overlay (warm / cool)
            when (roomLight) {
                RoomLight.NONE -> Unit
                RoomLight.WARM -> drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFCF86).copy(alpha = 0.22f),
                            Color(0xFFFFAE42).copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.height * 0.9f,
                    ),
                )
                RoomLight.COOL -> drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFB7DCFF).copy(alpha = 0.22f),
                            Color(0xFF7CB8FF).copy(alpha = 0.07f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.height * 0.9f,
                    ),
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

private data class Splash(
    val x: Float,
    val y: Float,
    val radius: Float,
    val light: Boolean,
    val alpha: Float,
)