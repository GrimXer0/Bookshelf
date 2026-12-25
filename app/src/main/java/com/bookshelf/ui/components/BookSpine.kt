package com.bookshelf.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.domain.model.Book
import com.bookshelf.ui.theme.BookColors

/** Open Library cover URL for a cover id, or null when unavailable. */
private fun coverUrl(coverId: Long?): String? =
    coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg" }

/** Stable pseudo-random value in [0, 1) derived from the book id. */
private fun jitter(id: Long, salt: Int): Float {
    var h = id * 31 + salt * 1013904223L
    h = h xor (h ushr 16)
    h *= 0x85EBCA6BL
    h = h xor (h ushr 13)
    h *= 0xC2B2AE35UL.toLong()
    h = h xor (h ushr 16)
    return (h ushr 33).toFloat() / 0x1FFFFFFF.toFloat()
}

/**
 * Real book proportions: uses the book's actual physical measurements
 * ([Book.heightCm] and [Book.thicknessCm]) when provided, otherwise derives
 * height and thickness from the page count with subtle per-book jitter.
 */
private fun spineSize(book: Book, scale: Float = 1f): Pair<Dp, Dp> {
    val pages = (book.pages ?: 320).coerceIn(64, 1200)
    val t = (pages - 64) / 1136f // 0f = pocketbook … 1f = doorstopper
    val heightVal = book.heightCm?.coerceIn(8f, 38f)?.let { it * 8.2f }
        ?: (132f + t * 74f + jitter(book.id, 2) * 10f)
    val thicknessVal = book.thicknessCm?.coerceIn(0.6f, 12f)?.let { it * 10.5f }
        ?: (19f + t * 25f + jitter(book.id, 1) * 5f)
    return (heightVal * scale).dp to (thicknessVal * scale).dp
}

/** Front-facing covers share the height scaling; covers are wider than spines. */
private fun coverSize(book: Book, scale: Float = 1f): Pair<Dp, Dp> {
    val pages = (book.pages ?: 320).coerceIn(64, 1200)
    val t = (pages - 64) / 1136f
    val heightVal = book.heightCm?.coerceIn(8f, 38f)?.let { it * 8.4f }
        ?: (142f + t * 66f + jitter(book.id, 4) * 8f)
    val widthVal = (74f + t * 40f + jitter(book.id, 3) * 8f)
    return (widthVal * scale).dp to (heightVal * scale).dp
}

/**
 * A book standing upright on a shelf.
 *
 * Books render as cloth-bound spines with rotated title text, or face
 * forward showing their cover when the user sets [Book.faceForward].
 */
@Composable
fun BookSpine(
    book: Book,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val color = BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]

    if (book.faceForward) {
        FrontFacingBook(
            book = book,
            spineColor = color,
            scale = scale,
            onClick = onClick,
            modifier = modifier,
        )
    } else {
        SpineOnlyBook(
            book = book,
            spineColor = color,
            scale = scale,
            onClick = onClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun SpineOnlyBook(
    book: Book,
    spineColor: Color,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Books vary in thickness and height with their real page counts.
    val (height, thickness) = spineSize(book, scale)

    Box(
        modifier = modifier
            .width(thickness)
            .height(height)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomEnd = 1.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        spineColor.copy(alpha = 0.75f), // left shade
                        spineColor,
                        spineColor.copy(alpha = 0.85f), // right shade (cylinder)
                    ),
                ),
            )
            .shadow(2.dp, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp), clip = false)
            .clickable(onClick = onClick),
    ) {
        // Subtle cream page-block peeking at the very top of the spine
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFD9CBAE), Color(0xFFF5ECD8), Color(0xFFD9CBAE)),
                    ),
                    RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp),
                ),
        )
        // Rotated spine title: force the text wide (single line), then rotate
        // it 90° so it runs along the spine. requiredWidth ignores the
        // narrow parent constraint so the text doesn't wrap.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            SpineText(
                text = book.title.uppercase(),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 10,
                modifier = Modifier
                    .requiredWidth(height - 24.dp)
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .rotate(-90f),
            )
        }
        // Small publisher mark near the foot of the spine
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .width(8.dp)
                .height(8.dp)
                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(1.dp)),
        )
    }
}

@Composable
private fun FrontFacingBook(
    book: Book,
    spineColor: Color,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Front covers scale height with page count, while width matches the cover's real aspect ratio.
    val (fallbackWidth, height) = coverSize(book, scale)
    val coverUrl = book.effectiveCoverUrl
    val context = LocalContext.current

    // Default book aspect ratio (width / height ≈ 0.65); updated from loaded cover dimensions.
    var coverAspect by remember(book.id, coverUrl) {
        mutableFloatStateOf((fallbackWidth.value / height.value).coerceIn(0.55f, 0.82f))
    }
    // Visible page-edge thickness scales with actual thicknessCm or page count.
    val pages = (book.pages ?: 320).coerceIn(64, 1200)
    val pageEdgeWidth = (book.thicknessCm?.coerceIn(0.6f, 12f)?.let { it * 2.4f }
        ?: (4f + ((pages - 64) / 1136f) * 6f)).coerceIn(3.5f, 14f).dp * scale

    Row(
        modifier = modifier
            .height(height)
            .shadow(6.dp, RoundedCornerShape(3.dp))
            .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 3.dp, bottomEnd = 3.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Front cover matching the image's actual aspect ratio
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(coverAspect)
                .background(spineColor),
        ) {
            if (coverUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        val s = state.painter.intrinsicSize
                        if (s.width > 0f && s.height > 0f) {
                            coverAspect = (s.width / s.height).coerceIn(0.52f, 0.88f)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Fallback: colored cover with title text
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(spineColor),
                    contentAlignment = Alignment.Center,
                ) {
                    SpineText(
                        text = book.title,
                        color = Color.White,
                        fontSize = 13,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            // Subtle spine crease on the left edge of the cover
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0x45000000), Color.Transparent),
                        ),
                    ),
            )
        }

        // Visible cream page-block on the right edge of the book
        Canvas(
            modifier = Modifier
                .width(pageEdgeWidth)
                .fillMaxHeight()
                .padding(vertical = 2.dp),
        ) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFD6C7A8),
                        Color(0xFFF6EEDC),
                        Color(0xFFE7DAC0),
                        Color(0xFFCBBBA0),
                    ),
                ),
            )
            // Subtle vertical page-leaf lines
            val lineCount = 4
            for (i in 1..lineCount) {
                val x = size.width * (i.toFloat() / (lineCount + 1))
                drawLine(
                    color = Color(0x408A785B),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 0.7f,
                )
            }
        }
    }
}
