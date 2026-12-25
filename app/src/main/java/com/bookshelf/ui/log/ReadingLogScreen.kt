package com.bookshelf.ui.log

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookshelf.data.BookRepository
import com.bookshelf.domain.model.ReadingSession
import com.bookshelf.ui.components.AccessibleBackButton
import com.bookshelf.ui.components.WallBackground
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabUnderline
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fullscreen chronological log of all logged reading sessions across all books.
 */
@Composable
fun ReadingLogScreen(
    repository: BookRepository,
    onBookClick: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sessions by repository.observeReadingSessions().collectAsState(initial = emptyList())
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()) }

    val totalSeconds = sessions.sumOf { it.durationSeconds }
    val totalPages = sessions.sumOf { it.pagesRead }

    WallBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccessibleBackButton(onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Reading Log",
                        color = ShelfTitle,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                    )
                    Text(
                        text = "${sessions.size} ${if (sessions.size == 1) "session" else "sessions"} recorded",
                        color = ShelfSubtitle,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                    )
                }
            }

            // Summary stats strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    value = sessions.size.toString(),
                    label = "Sessions",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = formatDurationShort(totalSeconds),
                    label = "Total time",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = totalPages.toString(),
                    label = "Pages read",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (sessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No reading sessions logged yet.\nOpen a book and start a reading session!",
                        color = ShelfSubtitle,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        SessionRow(
                            session = session,
                            dateLabel = dateFmt.format(Date(session.endedAt)),
                            onOpenBook = { onBookClick(session.bookId) },
                            onDelete = {
                                scope.launch { repository.deleteReadingSession(session) }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PillBackground.copy(alpha = 0.12f))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = ShelfTitle,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
        )
        Text(
            text = label,
            color = ShelfSubtitle,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun SessionRow(
    session: ReadingSession,
    dateLabel: String,
    onOpenBook: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .clickable { onOpenBook() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.bookTitle,
                color = ShelfTitle,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            Text(
                text = dateLabel,
                color = ShelfSubtitle,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDurationDetailed(session.durationSeconds),
                    color = TabUnderline,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                if (session.endPage > 0 || session.startPage > 0) {
                    val pageText = if (session.pagesRead > 0) {
                        "p. ${session.startPage} → ${session.endPage} (+${session.pagesRead})"
                    } else {
                        "p. ${session.endPage}"
                    }
                    Text(
                        text = pageText,
                        color = ShelfSubtitle,
                        fontSize = 12.sp,
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = "Delete session",
            tint = ShelfSubtitle.copy(alpha = 0.7f),
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable { onDelete() }
                .padding(2.dp),
        )
    }
}

fun formatDurationShort(totalSeconds: Long): String {
    val totalMinutes = totalSeconds / 60
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        mins > 0 -> "${mins}m"
        else -> "${totalSeconds}s"
    }
}

fun formatDurationDetailed(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        mins > 0 -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}
