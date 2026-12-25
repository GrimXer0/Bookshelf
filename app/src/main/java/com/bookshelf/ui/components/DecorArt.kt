package com.bookshelf.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookshelf.domain.model.DecorationKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Realistic multi-layered shelf decorations with 3D cylindrical lighting,
 * specular highlights, ambient occlusion shadows, leaf veins, and glass reflections.
 * Drawn in a shared 100×130 design space, bottom-anchored to sit flush on the shelf.
 */
private const val DESIGN_W = 100f
private const val DESIGN_H = 130f

@Composable
fun DecorArt(
    kind: DecorationKind,
    width: Dp = 54.dp,
    height: Dp = 70.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .width(width)
            .height(height),
    ) {
        val s = min(size.width / DESIGN_W, size.height / DESIGN_H)
        translate(
            left = (size.width - DESIGN_W * s) / 2f,
            top = size.height - DESIGN_H * s,
        ) {
            scale(scale = s, pivot = Offset.Zero) {
                when (kind) {
                    DecorationKind.PLANT -> drawPottedPlant()
                    DecorationKind.SUCCULENT -> drawSucculent()
                    DecorationKind.MONSTERA -> drawMonstera()
                    DecorationKind.CANDLE -> drawCandle()
                    DecorationKind.VASE -> drawFlowerVase()
                    DecorationKind.BOOKS -> drawBookStack()
                    DecorationKind.FRAME -> drawPictureFrame()
                    DecorationKind.STRING_LIGHTS -> drawStringLights()
                }
            }
        }
    }
}

// ── Shared helpers ──────────────────────────────────────────────────────────
private fun DrawScope.drawOvalIn(rect: Rect, color: Color) = drawOval(
    color = color,
    topLeft = Offset(rect.left, rect.top),
    size = Size(rect.width, rect.height),
)

private fun DrawScope.drawOvalIn(rect: Rect, brush: Brush) = drawOval(
    brush = brush,
    topLeft = Offset(rect.left, rect.top),
    size = Size(rect.width, rect.height),
)

private fun DrawScope.drawRoundRectIn(
    rect: Rect,
    corner: CornerRadius,
    color: Color,
) = drawRoundRect(
    color = color,
    topLeft = Offset(rect.left, rect.top),
    size = Size(rect.width, rect.height),
    cornerRadius = corner,
)

private fun DrawScope.drawRoundRectIn(
    rect: Rect,
    corner: CornerRadius,
    brush: Brush,
) = drawRoundRect(
    brush = brush,
    topLeft = Offset(rect.left, rect.top),
    size = Size(rect.width, rect.height),
    cornerRadius = corner,
)

/** Layered contact + ambient shadow anchoring an object flush onto the wooden shelf. */
private fun DrawScope.groundShadow(centerX: Float, radiusX: Float) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66000000), Color(0x22000000), Color.Transparent),
            center = Offset(centerX, 129.5f),
            radius = radiusX * 1.15f,
        ),
        topLeft = Offset(centerX - radiusX * 1.15f, 129.5f - radiusX * 0.16f),
        size = Size(radiusX * 2.3f, radiusX * 0.32f),
    )
    drawOval(
        color = Color(0x70000000),
        topLeft = Offset(centerX - radiusX * 0.6f, 127.8f),
        size = Size(radiusX * 1.2f, 2.2f),
    )
}

/** Realistic shaded leaf with gradient + central midrib vein. */
private fun DrawScope.drawShadedLeaf(
    baseX: Float,
    baseY: Float,
    angleDeg: Float,
    length: Float,
    width: Float,
    darkColor: Color,
    lightColor: Color,
    veinColor: Color = Color(0x55DCEEC0),
) {
    val rad = angleDeg * PI / 180.0
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val tipX = baseX + dx * length
    val tipY = baseY + dy * length
    val midX = baseX + dx * length * 0.48f
    val midY = baseY + dy * length * 0.48f
    val px = -dy * width
    val py = dx * width

    val path = Path().apply {
        moveTo(baseX, baseY)
        quadraticTo(midX + px, midY + py, tipX, tipY)
        quadraticTo(midX - px, midY - py, baseX, baseY)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(darkColor, lightColor),
            start = Offset(baseX, baseY),
            end = Offset(tipX, tipY),
        ),
    )
    // Center vein
    drawLine(
        color = veinColor,
        start = Offset(baseX + dx * 3f, baseY + dy * 3f),
        end = Offset(baseX + dx * length * 0.82f, baseY + dy * length * 0.82f),
        strokeWidth = 0.9f,
        cap = StrokeCap.Round,
    )
}

/** Realistic 3D-shaded terracotta pot with rim shadow and specular highlight. */
private fun DrawScope.drawTerracottaPot(
    topLeftX: Float,
    topRightX: Float,
    topY: Float,
    bottomY: Float,
) {
    val inset = (topRightX - topLeftX) * 0.16f
    val pot = Path().apply {
        moveTo(topLeftX, topY)
        lineTo(topRightX, topY)
        lineTo(topRightX - inset, bottomY)
        lineTo(topLeftX + inset, bottomY)
        close()
    }
    // 3D cylindrical clay shading (left highlight, warm midtone, right core shadow, subtle bounce)
    drawPath(
        pot,
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF9C4A26),
                0.24f to Color(0xFFD67847),
                0.52f to Color(0xFFC16336),
                0.85f to Color(0xFF7D3719),
                1.0f to Color(0xFF8E4221),
            ),
            startX = topLeftX,
            endX = topRightX,
        ),
    )
    // Ambient occlusion shadow directly under the rim
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x55220D04), Color.Transparent),
            startY = topY + 2f,
            endY = topY + 10f,
        ),
        topLeft = Offset(topLeftX + 1f, topY + 2f),
        size = Size(topRightX - topLeftX - 2f, 8f),
    )
    // Soil ellipse
    drawOvalIn(
        Rect(topLeftX + 3f, topY - 6f, topRightX - 3f, topY + 3f),
        Brush.radialGradient(
            colors = listOf(Color(0xFF4A3323), Color(0xFF26180F)),
            center = Offset((topLeftX + topRightX) / 2f, topY - 2f),
            radius = (topRightX - topLeftX) * 0.5f,
        ),
    )
    // Rim with cylindrical shading + top lip highlight
    val rimRect = Rect(topLeftX - 3f, topY - 4f, topRightX + 3f, topY + 4.5f)
    drawRoundRectIn(
        rimRect,
        CornerRadius(2.5f),
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFA8512A),
                0.22f to Color(0xFFE18654),
                0.55f to Color(0xFFC8693B),
                0.88f to Color(0xFF833A1A),
                1.0f to Color(0xFF964622),
            ),
            startX = rimRect.left,
            endX = rimRect.right,
        ),
    )
    drawLine(
        color = Color(0x45FFE2C8),
        start = Offset(rimRect.left + 4f, rimRect.top + 1.2f),
        end = Offset(rimRect.right - 8f, rimRect.top + 1.2f),
        strokeWidth = 1f,
        cap = StrokeCap.Round,
    )
}

// ── 1. Potted plant: lush layered foliage in 3D terracotta pot ───────────────
private fun DrawScope.drawPottedPlant() {
    groundShadow(50f, 30f)

    // Back shadow leaves
    val backLeaves = listOf(
        Triple(-152f, 36f, Color(0xFF28451D)),
        Triple(-122f, 52f, Color(0xFF2E4F21)),
        Triple(-95f, 60f, Color(0xFF26421B)),
        Triple(-62f, 52f, Color(0xFF2E4F21)),
        Triple(-32f, 36f, Color(0xFF28451D)),
    )
    backLeaves.forEach { (angle, len, color) ->
        drawShadedLeaf(50f, 88f, angle, len, 8.5f, color, Color(0xFF3E6A2C))
    }

    // Front sunlit leaves
    val frontLeaves = listOf(
        Triple(-140f, 38f, 7.5f),
        Triple(-108f, 52f, 8.5f),
        Triple(-80f, 54f, 8.5f),
        Triple(-48f, 40f, 7.5f),
    )
    frontLeaves.forEach { (angle, len, w) ->
        drawShadedLeaf(50f, 89f, angle, len, w, Color(0xFF3D692B), Color(0xFF74A852))
    }

    drawTerracottaPot(topLeftX = 28f, topRightX = 72f, topY = 94f, bottomY = 130f)
}

// ── 2. Succulent: glazed ceramic planter with rosette & jade leaves ──────────
private fun DrawScope.drawSucculent() {
    groundShadow(50f, 27f)

    // Woody stems
    drawLine(Color(0xFF5D4B36), Offset(50f, 102f), Offset(50f, 62f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFF5D4B36), Offset(50f, 84f), Offset(35f, 70f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(Color(0xFF5D4B36), Offset(50f, 78f), Offset(65f, 65f), strokeWidth = 2.6f, cap = StrokeCap.Round)

    // Plump 3D-shaded jade leaves with rosy tips
    val leaves = listOf(
        Triple(50f, 54f, 9f),
        Triple(38f, 64f, 8.5f),
        Triple(62f, 63f, 8.5f),
        Triple(31f, 74f, 8f),
        Triple(69f, 73f, 8f),
        Triple(44f, 78f, 8.5f),
        Triple(57f, 77f, 8.5f),
        Triple(50f, 88f, 9f),
    )
    leaves.forEach { (cx, cy, r) ->
        drawOvalIn(
            Rect(cx - r, cy - r * 0.68f, cx + r, cy + r * 0.68f),
            Brush.radialGradient(
                colors = listOf(Color(0xFF8BBF68), Color(0xFF51823C), Color(0xFF365927)),
                center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                radius = r * 1.25f,
            ),
        )
        // Specular leaf shine
        drawOvalIn(
            Rect(cx - r * 0.45f, cy - r * 0.35f, cx - r * 0.05f, cy - r * 0.1f),
            Color(0x45FFFFFF),
        )
    }

    // Glazed ceramic bowl sitting flush on the shelf (y = 130)
    val bowl = Path().apply {
        moveTo(25f, 103f)
        cubicTo(25f, 121f, 34f, 130f, 50f, 130f)
        cubicTo(66f, 130f, 75f, 121f, 75f, 103f)
        close()
    }
    drawPath(
        bowl,
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF8E97A1),
                0.25f to Color(0xFFE2E7EC),
                0.55f to Color(0xFFC2CAD3),
                0.88f to Color(0xFF6B747E),
                1.0f to Color(0xFF7D8690),
            ),
            startX = 25f,
            endX = 75f,
        ),
    )
    // Ceramic glaze specular streak
    drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(34f, 105f),
        end = Offset(37f, 119f),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round,
    )
    drawOvalIn(Rect(25f, 96.5f, 75f, 103.5f), Color(0xFFDDE2E8))
    drawOvalIn(Rect(28f, 97.8f, 72f, 102.2f), Color(0xFF3E2D20))
}

// ── 3. Candle: brass candlestick, translucent wax pillar, glowing flame ────
private fun DrawScope.drawCandle() {
    groundShadow(50f, 24f)

    // Wide ambient flame halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66FFB347), Color(0x22FF9224), Color.Transparent),
            center = Offset(50f, 39f),
            radius = 34f,
        ),
        radius = 34f,
        center = Offset(50f, 39f),
    )

    // Brass base, turned stem, and drip saucer with metallic gradient
    val brassBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF7C5A1A),
            0.25f to Color(0xFFF0D27A),
            0.50f to Color(0xFFC69D3F),
            0.82f to Color(0xFF694A12),
            1.0f to Color(0xFF9E792C),
        ),
        startX = 28f,
        endX = 72f,
    )
    drawOvalIn(Rect(28f, 121f, 72f, 130f), brassBrush)
    drawRoundRectIn(Rect(45.5f, 105f, 54.5f, 123f), CornerRadius(3f), brassBrush)
    drawOvalIn(Rect(34f, 99f, 66f, 109f), brassBrush)
    drawOvalIn(Rect(37f, 101f, 63f, 106.5f), Color(0xFF8A651E))

    // Wax pillar with cylindrical shading + warm top subsurface glow
    drawRoundRectIn(
        Rect(41f, 54f, 59f, 104f),
        CornerRadius(3f),
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFD9C7A8),
                0.28f to Color(0xFFFFF8E8),
                0.65f to Color(0xFFF3E6CE),
                1.0f to Color(0xFFC8B391),
            ),
            startX = 41f,
            endX = 59f,
        ),
    )
    // Subsurface warm glow near the top of the wax
    drawRoundRectIn(
        Rect(41f, 54f, 59f, 72f),
        CornerRadius(3f),
        Brush.verticalGradient(
            colors = listOf(Color(0x66FFBF5E), Color.Transparent),
            startY = 54f,
            endY = 72f,
        ),
    )
    // Melted wax pool at top
    drawOvalIn(Rect(41.5f, 52.5f, 58.5f, 57.5f), Color(0xFFFFF2D4))

    // Wax drip
    val drip = Path().apply {
        moveTo(43f, 56f)
        quadraticTo(40.5f, 69f, 43.8f, 76f)
        quadraticTo(45.5f, 77f, 46.5f, 74f)
        quadraticTo(44.5f, 66f, 46f, 56f)
        close()
    }
    drawPath(drip, Color(0xFFFFF6E3))

    // Charred wick
    drawLine(Color(0xFF33261B), Offset(50f, 55f), Offset(50f, 47f), strokeWidth = 1.8f, cap = StrokeCap.Round)

    // Multi-layered realistic teardrop flame
    val outerFlame = Path().apply {
        moveTo(50f, 27f)
        quadraticTo(58f, 40f, 50f, 49.5f)
        quadraticTo(42f, 40f, 50f, 27f)
        close()
    }
    drawPath(
        outerFlame,
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF4B8), Color(0xFFFFA92E), Color(0xFFE8631A)),
            startY = 27f,
            endY = 49.5f,
        ),
    )
    val innerFlame = Path().apply {
        moveTo(50f, 34f)
        quadraticTo(53.8f, 42f, 50f, 48f)
        quadraticTo(46.2f, 42f, 50f, 34f)
        close()
    }
    drawPath(innerFlame, Color(0xFFFFFCE6))
    // Blue base of flame
    drawOvalIn(Rect(48.3f, 45.5f, 51.7f, 49f), Color(0xAA4D8BFF))
}

// ── 4. Flower vase: glazed teal ceramic vase with layered blooms ───────────
private fun DrawScope.drawFlowerVase() {
    groundShadow(50f, 24f)

    // Curved organic stems
    val stemColor = Color(0xFF477334)
    val stem1 = Path().apply { moveTo(50f, 64f); quadraticTo(42f, 46f, 33f, 29f) }
    val stem2 = Path().apply { moveTo(50f, 64f); quadraticTo(51f, 40f, 50f, 17f) }
    val stem3 = Path().apply { moveTo(50f, 64f); quadraticTo(59f, 48f, 67f, 31f) }
    drawPath(stem1, stemColor, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    drawPath(stem2, stemColor, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    drawPath(stem3, stemColor, style = Stroke(width = 2.4f, cap = StrokeCap.Round))

    drawShadedLeaf(43f, 49f, -142f, 16f, 5.2f, Color(0xFF395E29), Color(0xFF6B9E4B))
    drawShadedLeaf(57f, 46f, -32f, 16f, 5.2f, Color(0xFF395E29), Color(0xFF6B9E4B))

    // Layered blossoms
    drawRealisticFlower(33f, 28f, Color(0xFFE86F63), Color(0xFFC4493E))
    drawRealisticFlower(50f, 16f, Color(0xFFF7EBD0), Color(0xFFDCC9A0))
    drawRealisticFlower(67f, 30f, Color(0xFFE6978B), Color(0xFFC46D61))

    // Bulbous glazed ceramic vase sitting flush on the shelf (y = 130)
    val vase = Path().apply {
        moveTo(41f, 64f)
        cubicTo(27f, 82f, 28f, 114f, 40f, 130f)
        lineTo(60f, 130f)
        cubicTo(72f, 114f, 73f, 82f, 59f, 64f)
        close()
    }
    drawPath(
        vase,
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF28505C),
                0.24f to Color(0xFF6BB0C0),
                0.52f to Color(0xFF427D8C),
                0.85f to Color(0xFF1F3E48),
                1.0f to Color(0xFF2C5562),
            ),
            startX = 28f,
            endX = 72f,
        ),
    )
    // Curved glossy glaze highlight
    val highlight = Path().apply {
        moveTo(40f, 74f)
        quadraticTo(35f, 92f, 40f, 110f)
    }
    drawPath(highlight, Color(0x66FFFFFF), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
    // Rim
    drawRoundRectIn(
        Rect(38.5f, 58f, 61.5f, 65.5f),
        CornerRadius(3f),
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF31606E), Color(0xFF62A4B4), Color(0xFF234752)),
            startX = 38.5f,
            endX = 61.5f,
        ),
    )
}

private fun DrawScope.drawRealisticFlower(cx: Float, cy: Float, lightPetal: Color, darkPetal: Color) {
    val center = Offset(cx, cy)
    repeat(6) { i ->
        val a = i * 60.0 * PI / 180.0
        val pc = center + Offset((cos(a) * 5.8f).toFloat(), (sin(a) * 5.8f).toFloat())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lightPetal, darkPetal),
                center = pc - Offset(1f, 1f),
                radius = 5.5f,
            ),
            radius = 5.2f,
            center = pc,
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD86B), Color(0xFFC4861C)),
            center = center - Offset(1f, 1f),
            radius = 4.2f,
        ),
        radius = 4f,
        center = center,
    )
}

// ── 5. Book stack: three horizontal cloth/leather books with page edges ────
private fun DrawScope.drawBookStack() {
    groundShadow(50f, 37f)

    drawHorizontalBook(
        rect = Rect(14f, 112f, 86f, 130f),
        topColor = Color(0xFFA64638),
        bottomColor = Color(0xFF6B281E),
        bandColor = Color(0xFFD8B058),
    )
    // Contact shadow between bottom and middle book
    drawRect(Color(0x40000000), Offset(21f, 110.5f), Size(60f, 2f))

    drawHorizontalBook(
        rect = Rect(20f, 96f, 82f, 112f),
        topColor = Color(0xFF3F618A),
        bottomColor = Color(0xFF233954),
        bandColor = Color(0xFFD8B058),
    )
    drawRect(Color(0x40000000), Offset(27f, 94.5f), Size(48f, 2f))

    drawHorizontalBook(
        rect = Rect(26f, 81f, 76f, 96f),
        topColor = Color(0xFF5A7B4F),
        bottomColor = Color(0xFF354B2E),
        bandColor = Color(0xFFE3CE92),
    )
}

private fun DrawScope.drawHorizontalBook(
    rect: Rect,
    topColor: Color,
    bottomColor: Color,
    bandColor: Color,
) {
    // Cover spine/side
    drawRoundRectIn(
        rect,
        CornerRadius(2.5f),
        Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = rect.top,
            endY = rect.bottom,
        ),
    )
    // Top edge highlight
    drawLine(
        Color(0x33FFFFFF),
        Offset(rect.left + 2f, rect.top + 1.2f),
        Offset(rect.right - 8f, rect.top + 1.2f),
        strokeWidth = 1f,
    )
    // Recessed cream page block on the right
    val pageRect = Rect(rect.right - 9f, rect.top + 2.2f, rect.right - 1.5f, rect.bottom - 2.2f)
    drawRoundRectIn(pageRect, CornerRadius(1.2f), Color(0xFFF2E7CE))
    // Subtle page lines
    val lines = 3
    for (i in 1..lines) {
        val y = pageRect.top + (pageRect.height / (lines + 1)) * i
        drawLine(Color(0x448C7A5B), Offset(pageRect.left + 0.5f, y), Offset(pageRect.right - 0.5f, y), strokeWidth = 0.6f)
    }
    // Gold foil bands on spine
    val midY = (rect.top + rect.bottom) / 2f
    drawLine(bandColor, Offset(rect.left + 7f, midY - 2.5f), Offset(rect.left + 7f, midY + 2.5f), strokeWidth = 1.6f)
    drawLine(bandColor, Offset(rect.right - 15f, midY - 2.5f), Offset(rect.right - 15f, midY + 2.5f), strokeWidth = 1.6f)
    drawLine(bandColor.copy(alpha = 0.75f), Offset(rect.left + 13f, midY), Offset(rect.right - 20f, midY), strokeWidth = 1.1f)
}

// ── 6. Picture frame: beveled gold frame, mat, landscape & glass sheen ─────
private fun DrawScope.drawPictureFrame() {
    groundShadow(50f, 29f)

    // Outer beveled brass/gold frame sitting flush on the shelf (y = 130)
    drawRoundRectIn(
        Rect(23f, 40f, 77f, 130f),
        CornerRadius(3.5f),
        Brush.linearGradient(
            colors = listOf(Color(0xFFF0D27A), Color(0xFFB58932), Color(0xFF735216)),
            start = Offset(23f, 40f),
            end = Offset(77f, 130f),
        ),
    )
    // Inner bevel shadow
    drawRoundRectIn(Rect(27.5f, 44.5f, 72.5f, 125.5f), CornerRadius(2f), Color(0xFF6B4C16))
    // Cream gallery mat
    drawRoundRectIn(Rect(29f, 46f, 71f, 124f), CornerRadius(1.5f), Color(0xFFF7F1E1))
    // Inner mat shadow around artwork
    drawRect(Color(0x33000000), Offset(33.5f, 50.5f), Size(33f, 69f))

    // Artwork: warm sunset landscape
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF7EA9CA), Color(0xFFD8CEB6), Color(0xFFEEC58E)),
            startY = 51f,
            endY = 119f,
        ),
        topLeft = Offset(34f, 51f),
        size = Size(32f, 68f),
    )
    // Sun with soft glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE58A), Color(0x33FFE58A), Color.Transparent),
            center = Offset(56f, 64f),
            radius = 12f,
        ),
        radius = 12f,
        center = Offset(56f, 64f),
    )
    drawCircle(Color(0xFFFFEC9E), radius = 5f, center = Offset(56f, 64f))

    // Far hill
    val hill1 = Path().apply {
        moveTo(34f, 101f)
        quadraticTo(46f, 87f, 58f, 99f)
        lineTo(66f, 95f)
        lineTo(66f, 119f)
        lineTo(34f, 119f)
        close()
    }
    drawPath(hill1, Color(0xFF819E5B))
    // Near hill
    val hill2 = Path().apply {
        moveTo(34f, 109f)
        quadraticTo(50f, 97f, 66f, 107f)
        lineTo(66f, 119f)
        lineTo(34f, 119f)
        close()
    }
    drawPath(hill2, Color(0xFF53723B))

    // Diagonal glass reflection across the frame
    val glare = Path().apply {
        moveTo(34f, 51f)
        lineTo(52f, 51f)
        lineTo(34f, 86f)
        close()
    }
    drawPath(glare, Color(0x22FFFFFF))
}

// ── 7. Monstera: deep fenestrated leaves with curved stems & terracotta pot ─
private fun DrawScope.drawMonstera() {
    groundShadow(50f, 32f)

    // Curved stems (kept inside [0, 100] so leaves never overlap neighboring books)
    val stemColor = Color(0xFF3E612B)
    val s1 = Path().apply { moveTo(50f, 100f); quadraticTo(40f, 80f, 32f, 60f) }
    val s2 = Path().apply { moveTo(50f, 100f); quadraticTo(50f, 70f, 51f, 44f) }
    val s3 = Path().apply { moveTo(50f, 100f); quadraticTo(61f, 82f, 68f, 62f) }
    drawPath(s1, stemColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
    drawPath(s2, stemColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    drawPath(s3, stemColor, style = Stroke(width = 3f, cap = StrokeCap.Round))

    drawMonsteraLeafCluster(32f, 60f, baseAngle = -118f, leafScale = 0.78f)
    drawMonsteraLeafCluster(51f, 44f, baseAngle = -92f, leafScale = 0.90f)
    drawMonsteraLeafCluster(68f, 62f, baseAngle = -64f, leafScale = 0.78f)

    drawTerracottaPot(topLeftX = 33f, topRightX = 67f, topY = 100f, bottomY = 130f)
}

private fun DrawScope.drawMonsteraLeafCluster(
    cx: Float,
    cy: Float,
    baseAngle: Float,
    leafScale: Float = 1f,
) {
    val leaflets = listOf(
        -30f to 26f, -15f to 33f, 0f to 36f, 15f to 33f, 30f to 26f,
    )
    leaflets.forEachIndexed { i, (spread, length) ->
        val angle = baseAngle + spread
        val dark = if (i % 2 == 0) Color(0xFF2B4D1E) else Color(0xFF345C24)
        val light = if (i % 2 == 0) Color(0xFF4D8038) else Color(0xFF5D9444)
        drawShadedLeaf(cx, cy, angle, length * leafScale, 7.6f * leafScale, dark, light)
    }
}

// ── 8. String lights: glass mason jar filled with warm glowing fairy lights ─
private fun DrawScope.drawStringLights() {
    groundShadow(50f, 26f)

    // Warm ambient glow radiating from the jar
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FFD27D), Color(0x18FFA834), Color.Transparent),
            center = Offset(50f, 96f),
            radius = 40f,
        ),
        radius = 40f,
        center = Offset(50f, 96f),
    )

    // Glass jar body resting flush on y = 130
    drawRoundRectIn(
        Rect(28f, 70f, 72f, 130f),
        CornerRadius(9f),
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0x44FFFFFF),
                0.2f to Color(0x22FFECC8),
                0.5f to Color(0x18FFE0A3),
                0.85f to Color(0x30FFFFFF),
                1.0f to Color(0x55FFFFFF),
            ),
            startX = 28f,
            endX = 72f,
        ),
    )
    // Jar rim & cork/brass lid
    drawRoundRectIn(
        Rect(34f, 63f, 66f, 71f),
        CornerRadius(2.5f),
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF7D5D24), Color(0xFFD8B058), Color(0xFF6B4E1C)),
            startX = 34f,
            endX = 66f,
        ),
    )

    // Coiled copper fairy-light wire inside the jar
    val wire = Path().apply {
        moveTo(50f, 71f)
        cubicTo(34f, 82f, 66f, 92f, 38f, 106f)
        cubicTo(32f, 114f, 64f, 118f, 52f, 124f)
    }
    drawPath(wire, Color(0x99B87A3E), style = Stroke(width = 1.2f, cap = StrokeCap.Round))

    // Glowing fairy-light LEDs inside the jar
    val bulbs = listOf(
        Offset(42f, 82f),
        Offset(58f, 88f),
        Offset(46f, 96f),
        Offset(60f, 104f),
        Offset(38f, 110f),
        Offset(52f, 115f),
        Offset(44f, 122f),
        Offset(58f, 121f),
    )
    bulbs.forEach { pos ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xCCFFE49E), Color(0x33FFB84D), Color.Transparent),
                center = pos,
                radius = 10f,
            ),
            radius = 10f,
            center = pos,
        )
        drawCircle(color = Color(0xFFFFFCE6), radius = 2.6f, center = pos)
    }

    // Crisp glass specular reflection on the left side + glass outline
    drawLine(
        color = Color(0x70FFFFFF),
        start = Offset(33f, 77f),
        end = Offset(33f, 122f),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round,
    )
    drawRoundRect(
        color = Color(0x55FFFFFF),
        topLeft = Offset(28f, 70f),
        size = Size(44f, 60f),
        cornerRadius = CornerRadius(9f),
        style = Stroke(width = 1.4f),
    )
}
