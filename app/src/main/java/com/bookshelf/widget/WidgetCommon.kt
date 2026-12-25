package com.bookshelf.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.updateAll
import com.bookshelf.BookshelfApp
import com.bookshelf.domain.model.Book
import kotlinx.coroutines.flow.first

// ── Widget palette (mirrors the app's home-screen theme) ────────────────

internal val WidgetWall = Color(0xFF3A4036)
internal val WidgetWallDark = Color(0xFF20241D)
internal val WidgetTitle = Color(0xFFF5F1E8)
internal val WidgetSubtitle = Color(0xFFA8AFA0)
internal val WidgetCoral = Color(0xFFE85D4A)
internal val WidgetCream = Color(0xFFF2EDE2)
internal val WidgetTrack = Color(0x33F2EDE2)

/** Book-spine preview palette for the shelf widget. */
internal val WidgetSpines = listOf(
    Color(0xFFB5643C),
    Color(0xFF4A6B8A),
    Color(0xFF6E8F4E),
    Color(0xFF8E5A7A),
    Color(0xFFC9A24B),
    Color(0xFF5A7A6E),
    Color(0xFFA0522D),
    Color(0xFF7A6E9C),
)

/** The shelf as it currently stands, for widget rendering. Never throws. */
suspend fun shelfBooks(context: Context): List<Book> {
    val app = context.applicationContext as? BookshelfApp ?: return emptyList()
    return runCatching { app.container.repository.observeBooks().first() }
        .getOrDefault(emptyList())
}

/**
 * Refreshes every placed instance of every bookshelf widget. Called when the
 * shelf changes so the home-screen widgets stay in sync.
 */
suspend fun updateAllWidgets(context: Context) {
    val widgets: List<GlanceAppWidget> = listOf(
        ShelfWidget(),
        NowReadingWidget(),
        CoverWidget(),
    )
    widgets.forEach { widget ->
        runCatching { widget.updateAll(context) }
    }
}