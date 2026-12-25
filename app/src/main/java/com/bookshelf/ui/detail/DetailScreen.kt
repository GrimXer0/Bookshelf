package com.bookshelf.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.data.BookRepository
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingSession
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.ui.components.AccessibleBackButton
import com.bookshelf.ui.components.AccessibleButton
import com.bookshelf.ui.components.AccessibleTopAction
import com.bookshelf.ui.components.EditBookDialog
import com.bookshelf.ui.components.WallBackground
import com.bookshelf.ui.log.formatDurationDetailed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.bookshelf.ui.theme.BookColors
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.PillText
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabUnderline
import com.bookshelf.ui.theme.wallBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Detail screen for one book: cover, metadata, status toggle, and delete.
 */
@Composable
fun DetailScreen(
    bookId: Long,
    repository: BookRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val book by repository.observeBook(bookId).collectAsState(initial = null)
    val bookSessions by repository.observeReadingSessionsForBook(bookId).collectAsState(initial = emptyList())
    val sessionDateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }
    val current = book
    var showEditDialog by remember { mutableStateOf(false) }
    var showReadingScreen by remember { mutableStateOf(false) }

    WallBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            // Top bar: big labeled Back, Edit, and Favourite buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccessibleBackButton(onClick = onBack)
                if (current != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AccessibleTopAction(
                            label = "Edit",
                            icon = Icons.Outlined.Edit,
                            onClick = { showEditDialog = true },
                        )
                        AccessibleTopAction(
                            label = if (current.isFavorite) "Saved" else "Fav",
                            icon = if (current.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            active = current.isFavorite,
                            onClick = {
                                scope.launch {
                                    repository.update(
                                        current.copy(
                                            isFavorite = !current.isFavorite,
                                            updatedAt = System.currentTimeMillis(),
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            if (current == null) {
                Text(
                    text = "Book not found",
                    color = ShelfSubtitle,
                    modifier = Modifier.padding(top = 40.dp),
                )
                return@Column
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Cover or colored placeholder
            val coverUrl = current.effectiveCoverUrl
            if (coverUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = current.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(240.dp)
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .align(Alignment.CenterHorizontally),
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(240.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BookColors[(current.id.toInt() and 0x7FFF) % BookColors.size])
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = current.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = current.title,
                color = ShelfTitle,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
            )
            current.authors?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    color = ShelfSubtitle,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // Metadata rows
            Spacer(modifier = Modifier.height(16.dp))
            listOfNotNull(
                current.isbn?.let { "ISBN  $it" },
                current.publisher?.let { "Publisher  $it" },
                current.year?.let { "Year  $it" },
                current.pages?.let { "Pages  $it" },
                "Shelf  ${current.status.label}",
                if (current.heightCm != null || current.thicknessCm != null) {
                    val h = current.heightCm?.let { "${it} cm" } ?: "—"
                    val th = current.thicknessCm?.let { "${it} cm" } ?: "—"
                    "Dimensions  $h × $th"
                } else {
                    null
                },
                current.notes?.takeIf { it.isNotBlank() }?.let { "Notes  $it" },
            ).forEach { line ->
                Text(
                    text = line,
                    color = ShelfSubtitle,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Reading progress ──────────────────────────────────────
            Text(
                text = "Progress",
                color = ShelfSubtitle,
                fontSize = 14.sp,
            )
            val totalPages = current.pages
            val maxPage = totalPages ?: 10000
            var draftPage by remember(current.id) {
                mutableStateOf(current.currentPage.coerceIn(0, maxPage))
            }
            var pageInput by remember(current.id) {
                mutableStateOf(current.currentPage.toString())
            }
            // Keep the slider & input in sync when the stored value changes elsewhere.
            LaunchedEffect(current.currentPage) {
                draftPage = current.currentPage.coerceIn(0, maxPage)
                pageInput = draftPage.toString()
            }

            fun savePage(newPage: Int) {
                val clamped = if (totalPages != null) newPage.coerceIn(0, totalPages) else newPage.coerceAtLeast(0)
                draftPage = clamped
                pageInput = clamped.toString()
                val finished = totalPages != null && clamped >= totalPages
                scope.launch {
                    repository.update(
                        current.copy(
                            currentPage = clamped,
                            status = if (finished) ReadingStatus.READ else current.status,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            if (totalPages != null) {
                Slider(
                    value = draftPage.toFloat().coerceIn(0f, totalPages.toFloat()),
                    onValueChange = {
                        draftPage = it.toInt()
                        pageInput = draftPage.toString()
                    },
                    onValueChangeFinished = { savePage(draftPage) },
                    valueRange = 0f..totalPages.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = TabUnderline,
                        activeTrackColor = TabUnderline,
                        inactiveTrackColor = PillBackground.copy(alpha = 0.3f),
                    ),
                )
                Text(
                    text = if (draftPage >= totalPages) {
                        "Finished — $totalPages pages"
                    } else {
                        "Page $draftPage of $totalPages"
                    },
                    color = ShelfSubtitle,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Direct page number input + quick steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PageButton(label = "−10", onClick = { savePage((draftPage - 10).coerceAtLeast(0)) })
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit)
                        pageInput = digits
                        digits.toIntOrNull()?.let { n ->
                            draftPage = if (totalPages != null) n.coerceIn(0, totalPages) else n.coerceAtLeast(0)
                        }
                    },
                    label = { Text("Page", color = ShelfSubtitle, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { savePage(pageInput.toIntOrNull() ?: draftPage) },
                    ),
                    modifier = Modifier.width(100.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ShelfTitle,
                        unfocusedTextColor = ShelfTitle,
                        focusedBorderColor = TabUnderline,
                        unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                        cursorColor = TabUnderline,
                    ),
                )
                PageButton(label = "+10", onClick = { savePage(draftPage + 10) })
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Save",
                    color = TabUnderline,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { savePage(pageInput.toIntOrNull() ?: draftPage) }
                        .padding(6.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Single Reading Session CTA (opens fullscreen ReadingScreen) ──
            AccessibleButton(
                label = "Start Reading Session",
                icon = Icons.Outlined.PlayArrow,
                onClick = { showReadingScreen = true },
                primary = true,
                minHeight = 60.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = if (current.readingMinutes > 0) {
                    "${current.readingMinutes} min read in total"
                } else {
                    "No reading time logged yet"
                },
                color = ShelfSubtitle,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp),
            )

            // Recent reading sessions for this book
            if (bookSessions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Recent sessions (${bookSessions.size})",
                    color = ShelfSubtitle,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                bookSessions.take(5).forEach { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sessionDateFmt.format(Date(s.endedAt)),
                            color = ShelfSubtitle,
                            fontSize = 12.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (s.pagesRead > 0) {
                                Text(
                                    text = "+${s.pagesRead} p.",
                                    color = ShelfSubtitle,
                                    fontSize = 12.sp,
                                )
                            }
                            Text(
                                text = formatDurationDetailed(s.durationSeconds),
                                color = TabUnderline,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }

        if (showEditDialog && current != null) {
            EditBookDialog(
                book = current,
                onSave = { updated ->
                    scope.launch { repository.update(updated) }
                    showEditDialog = false
                },
                onDelete = {
                    showEditDialog = false
                    scope.launch {
                        repository.delete(current)
                        onBack()
                    }
                },
                onDismiss = { showEditDialog = false },
            )
        }

        if (showReadingScreen && current != null) {
            ReadingScreen(
                book = current,
                onFinishSession = { updated, session ->
                    scope.launch {
                        repository.update(updated)
                        if (session != null) {
                            repository.logReadingSession(session)
                        }
                    }
                    showReadingScreen = false
                },
                onDismiss = { showReadingScreen = false },
            )
        }
    }
}

/** Small pill button for stepping the manual page counter. */
@Composable
private fun PageButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PillBackground.copy(alpha = 0.25f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text = label, color = ShelfTitle, fontSize = 14.sp)
    }
}
