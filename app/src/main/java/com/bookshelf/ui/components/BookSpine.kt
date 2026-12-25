package com.bookshelf.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.bookshelf.domain.model.Book
import com.bookshelf.ui.theme.BookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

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

/** In-memory cache of sampled cover-edge colors keyed by cover URL. */
private val sampledSpineColorCache = ConcurrentHashMap<String, Color>()

/** Samples the left-edge spine color from a book's cover image via Coil. */
private suspend fun sampleCoverSpineColor(context: Context, coverUrl: String): Color? {
    sampledSpineColorCache[coverUrl]?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(coverUrl)
                .allowHardware(false)
                .size(64, 96)
                .build()
            val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
            val bmp = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
            val color = extractSpineColorFromBitmap(bmp)
            if (color != null) sampledSpineColorCache[coverUrl] = color
            color
        }.getOrNull()
    }
}

/** Averages pixels along the left strip (spine side) of the cover bitmap. */
private fun extractSpineColorFromBitmap(bmp: Bitmap): Color? {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return null
    val sampleW = (w * 0.18f).toInt().coerceAtLeast(2)
    val startY = (h * 0.12f).toInt()
    val endY = (h * 0.88f).toInt().coerceAtLeast(startY + 1)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    for (y in startY until endY step 2) {
        for (x in 0 until sampleW) {
            val px = bmp.getPixel(x, y)
            rSum += (px shr 16) and 0xFF
            gSum += (px shr 8) and 0xFF
            bSum += px and 0xFF
            count++
        }
    }
    if (count == 0L) return null
    return Color(
        red = (rSum / count).toInt(),
        green = (gSum / count).toInt(),
        blue = (bSum / count).toInt(),
    )
}

@Composable
private fun SpineOnlyBook(
    book: Book,
    spineColor: Color,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Books vary in thickness and height with their real physical measurements or page counts.
    val (height, thickness) = spineSize(book, scale)
    val context = LocalContext.current
    val customSpineUrl = book.spineUrl?.takeIf { it.isNotBlank() }
    val coverUrl = book.effectiveCoverUrl

    // Auto-match spine color to the cover image when no custom spine photo is set.
    var matchedColor by remember(book.id, coverUrl) {
        mutableStateOf(coverUrl?.let { sampledSpineColorCache[it] } ?: spineColor)
    }
    LaunchedEffect(book.id, coverUrl, customSpineUrl) {
        if (customSpineUrl == null && coverUrl != null) {
            sampleCoverSpineColor(context, coverUrl)?.let { sampled ->
                matchedColor = sampled
            }
        }
    }
    val inkColor = if (matchedColor.luminance() > 0.52f) {
        Color(0xFF1A1612)
    } else {
        Color.White.copy(alpha = 0.95f)
    }

    Box(
        modifier = modifier
            .width(thickness)
            .height(height)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomEnd = 1.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        matchedColor.copy(alpha = 0.78f), // left shade
                        matchedColor,
                        matchedColor.copy(alpha = 0.85f), // right shade (cylinder)
                    ),
                ),
            )
            .shadow(2.dp, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp), clip = false)
            .clickable(onClick = onClick),
    ) {
        if (customSpineUrl != null) {
            // User-uploaded real spine photo with subtle cylindrical edge shading
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(customSpineUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0x38000000),
                                Color.Transparent,
                                Color(0x28000000),
                            ),
                        ),
                    ),
            )
        } else {
            // Rotated spine title with auto-contrasted ink color
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                SpineText(
                    text = book.title.uppercase(),
                    color = inkColor,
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
                    .background(inkColor.copy(alpha = 0.25f), RoundedCornerShape(1.dp)),
            )
        }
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
    // Visible top page-block depth scales with actual thicknessCm or page count.
    val pages = (book.pages ?: 320).coerceIn(64, 1200)
    val pageEdgeHeight = (book.thicknessCm?.coerceIn(0.6f, 12f)?.let { it * 2.2f }
        ?: (4f + ((pages - 64) / 1136f) * 5.5f)).coerceIn(3.5f, 12f).dp * scale
    val coverWidth = (height.value * coverAspect).dp

    Column(
        modifier = modifier
            .width(coverWidth)
            .shadow(6.dp, RoundedCornerShape(3.dp))
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
            .clickable(onClick = onClick),
    ) {
        // Visible cream page-block along the TOP of the book (perspective top edge)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(pageEdgeHeight)
                .padding(horizontal = 2.dp),
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFCBBBA0),
                        Color(0xFFF6EEDC),
                        Color(0xFFE7DAC0),
                        Color(0xFFD6C7A8),
                    ),
                ),
            )
            // Subtle horizontal page-leaf lines across the top edge
            val lineCount = 3
            for (i in 1..lineCount) {
                val y = size.height * (i.toFloat() / (lineCount + 1))
                drawLine(
                    color = Color(0x458A785B),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.7f,
                )
            }
        }

        // Front cover matching the image's actual aspect ratio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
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
    }
}
