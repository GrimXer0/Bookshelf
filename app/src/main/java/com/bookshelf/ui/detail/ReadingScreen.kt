package com.bookshelf.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingSession
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.ui.components.AccessibleBackButton
import com.bookshelf.ui.components.AccessibleButton
import com.bookshelf.ui.components.WallBackground
import com.bookshelf.ui.theme.BookColors
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.PillText
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabUnderline
import kotlinx.coroutines.delay

/**
 * Fullscreen focus reading screen: displays the book cover in its true aspect
 * ratio, a large live reading timer, and page progress controls.
 */
@Composable
fun ReadingScreen(
    book: Book,
    onFinishSession: (updatedBook: Book, session: ReadingSession?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val totalPages = book.pages
    val maxPage = totalPages ?: 2000
    val initialPage = remember(book.id) { book.currentPage.coerceIn(0, maxPage) }
    val startedAt = remember(book.id) { System.currentTimeMillis() }
    var currentPage by remember(book.id) { mutableIntStateOf(initialPage) }
    var pageInput by remember(book.id) { mutableStateOf(initialPage.toString()) }
    var isRunning by remember { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1_000)
            elapsedSeconds++
        }
    }

    fun finishAndSave() {
        val now = System.currentTimeMillis()
        val addedMinutes = (elapsedSeconds / 60).toInt()
        val finished = totalPages != null && currentPage >= totalPages
        val newStatus = when {
            finished -> ReadingStatus.READ
            book.status == ReadingStatus.TO_READ || book.status == ReadingStatus.WISHLIST -> ReadingStatus.READING
            else -> book.status
        }
        val session = if (elapsedSeconds >= 3L || currentPage != initialPage) {
            ReadingSession(
                bookId = book.id,
                bookTitle = book.title,
                startedAt = startedAt,
                endedAt = now,
                durationSeconds = elapsedSeconds,
                startPage = initialPage,
                endPage = currentPage,
            )
        } else {
            null
        }
        onFinishSession(
            book.copy(
                currentPage = currentPage,
                readingMinutes = book.readingMinutes + addedMinutes,
                status = newStatus,
                updatedAt = now,
            ),
            session,
        )
    }

    Dialog(
        onDismissRequest = { finishAndSave() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        WallBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccessibleBackButton(onClick = onDismiss, label = "Exit")
                    Text(
                        text = "Reading",
                        color = ShelfTitle,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // True-aspect-ratio cover
                val coverUrl = book.effectiveCoverUrl
                if (coverUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(coverUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = book.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(250.dp)
                            .wrapContentWidth()
                            .shadow(14.dp, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(165.dp)
                            .height(250.dp)
                            .shadow(14.dp, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .background(BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = book.title,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = book.title,
                    color = ShelfTitle,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp,
                    textAlign = TextAlign.Center,
                )
                book.authors?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        color = ShelfSubtitle,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Big timer readout
                val hours = elapsedSeconds / 3600
                val mins = (elapsedSeconds % 3600) / 60
                val secs = elapsedSeconds % 60
                val timeStr = if (hours > 0) {
                    "%d:%02d:%02d".format(hours, mins, secs)
                } else {
                    "%02d:%02d".format(mins, secs)
                }
                Text(
                    text = timeStr,
                    color = ShelfTitle,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 54.sp,
                )
                Text(
                    text = if (isRunning) "Reading in progress" else "Paused",
                    color = ShelfSubtitle,
                    fontSize = 13.sp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Big labeled Play / Pause button
                AccessibleButton(
                    label = if (isRunning) "Pause Timer" else "Resume Timer",
                    icon = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    onClick = { isRunning = !isRunning },
                    primary = false,
                    minHeight = 60.dp,
                    modifier = Modifier.fillMaxWidth(0.75f),
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Page progress controls
                if (totalPages != null && totalPages > 0) {
                    val pct = ((currentPage.toFloat() / totalPages) * 100).toInt().coerceIn(0, 100)
                    Text(
                        text = "Page $currentPage of $totalPages ($pct%)",
                        color = ShelfTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Slider(
                        value = currentPage.toFloat().coerceIn(0f, totalPages.toFloat()),
                        onValueChange = {
                            currentPage = it.toInt()
                            pageInput = currentPage.toString()
                        },
                        valueRange = 0f..totalPages.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = TabUnderline,
                            activeTrackColor = TabUnderline,
                            inactiveTrackColor = PillBackground.copy(alpha = 0.25f),
                        ),
                    )
                } else {
                    Text(
                        text = "Page $currentPage",
                        color = ShelfTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepChip("−10") {
                        currentPage = (currentPage - 10).coerceAtLeast(0)
                        pageInput = currentPage.toString()
                    }
                    StepChip("−1") {
                        currentPage = (currentPage - 1).coerceAtLeast(0)
                        pageInput = currentPage.toString()
                    }
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit)
                            pageInput = digits
                            digits.toIntOrNull()?.let { n ->
                                currentPage = n.coerceIn(0, maxPage)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(84.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ShelfTitle,
                            unfocusedTextColor = ShelfTitle,
                            focusedBorderColor = TabUnderline,
                            unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                            cursorColor = TabUnderline,
                        ),
                    )
                    StepChip("+1") {
                        currentPage = (currentPage + 1).coerceAtMost(maxPage)
                        pageInput = currentPage.toString()
                    }
                    StepChip("+10") {
                        currentPage = (currentPage + 10).coerceAtMost(maxPage)
                        pageInput = currentPage.toString()
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Finish & Save button
                AccessibleButton(
                    label = "Finish & Save Session",
                    onClick = { finishAndSave() },
                    primary = true,
                    minHeight = 64.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }
}

@Composable
private fun StepChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PillBackground.copy(alpha = 0.2f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = ShelfTitle, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
