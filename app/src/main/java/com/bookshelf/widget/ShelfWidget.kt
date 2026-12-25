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
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bookshelf.MainActivity
import com.bookshelf.domain.model.Book

/**
 * "My Shelf" widget: a preview row of book spines plus the book count.
 * Tapping opens the app.
 */
class ShelfWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val books = shelfBooks(context)
        provideContent { ShelfWidgetContent(books) }
    }
}

class ShelfWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShelfWidget()
}

@Composable
private fun ShelfWidgetContent(books: List<Book>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetWall)
            .cornerRadius(16.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(MainActivity::class.java)),
    ) {
        Text(
            text = "My Shelf",
            style = TextStyle(
                color = ColorProvider(WidgetTitle),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
            ),
        )
        Spacer(GlanceModifier.height(3.dp))
        Text(
            text = if (books.isEmpty()) {
                "Tap to add your first book"
            } else {
                "${books.size} ${if (books.size == 1) "book" else "books"} on the shelf"
            },
            style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 11.sp),
        )
        Spacer(GlanceModifier.height(10.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            if (books.isEmpty()) {
                Text(
                    text = "— — —",
                    style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 13.sp),
                )
            } else {
                books.take(12).forEachIndexed { index, book ->
                    Box(
                        modifier = GlanceModifier
                            .width(9.dp)
                            .height(if (index % 3 == 1) 32.dp else if (index % 3 == 2) 44.dp else 38.dp)
                            .background(
                                WidgetSpines[(book.title.hashCode() + index).mod(WidgetSpines.size)],
                            )
                            .cornerRadius(2.dp),
                    ) {}
                    Spacer(GlanceModifier.width(3.dp))
                }
            }
        }
    }
}