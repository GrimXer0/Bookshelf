package com.bookshelf.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bookshelf.MainActivity
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingStatus

/**
 * "Nu aan het lezen" widget: the books currently being read, each with a
 * progress bar when the page count is known.
 */
class NowReadingWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val reading = shelfBooks(context)
            .filter { it.status == ReadingStatus.READING }
            .sortedByDescending { it.updatedAt }
            .take(3)
        provideContent { NowReadingWidgetContent(reading) }
    }
}

class NowReadingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowReadingWidget()
}

@Composable
private fun NowReadingWidgetContent(reading: List<Book>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetWall)
            .cornerRadius(16.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(MainActivity::class.java)),
    ) {
        Text(
            text = "Now Reading",
            style = TextStyle(
                color = ColorProvider(WidgetTitle),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
            ),
        )
        Spacer(GlanceModifier.height(8.dp))

        if (reading.isEmpty()) {
            Text(
                text = "Nothing being read right now.\nStart a book to see it here.",
                style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 11.sp),
            )
        } else {
            reading.forEach { book ->
                NowReadingRow(book)
                Spacer(GlanceModifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun NowReadingRow(book: Book) {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Text(
            text = book.title,
            style = TextStyle(
                color = ColorProvider(WidgetCream),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        if (!book.authors.isNullOrBlank()) {
            Text(
                text = book.authors,
                style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 10.sp),
            )
        }
        val pages = book.pages
        if (pages != null && pages > 0) {
            Spacer(GlanceModifier.height(4.dp))
            LinearProgressIndicator(
                progress = (book.currentPage.toFloat() / pages).coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth(),
                color = ColorProvider(WidgetCoral),
                backgroundColor = ColorProvider(WidgetTrack),
            )
            Text(
                text = "Page ${book.currentPage} of $pages",
                style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 10.sp),
            )
        } else {
            Text(
                text = "Page ${book.currentPage}",
                style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 10.sp),
            )
        }
    }
}