package com.bookshelf.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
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
import com.bookshelf.data.remote.Network
import com.bookshelf.domain.model.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Cover" widget: shows the cover of the most recently added book that has
 * one, with its title underneath. Tapping opens the app.
 */
class CoverWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val book = shelfBooks(context)
            .sortedByDescending { it.addedAt }
            .firstOrNull { it.coverId != null }
        val cover = book?.coverId?.let { loadCover(it) }
        provideContent { CoverWidgetContent(book, cover) }
    }
}

class CoverWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CoverWidget()
}

@Composable
private fun CoverWidgetContent(book: Book?, cover: Bitmap?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetWall)
            .cornerRadius(16.dp)
            .padding(10.dp)
            .clickable(actionStartActivity(MainActivity::class.java)),
    ) {
        if (book == null || cover == null) {
            Text(
                text = if (book == null) {
                    "Add a book to\nsee its cover"
                } else {
                    book.title
                },
                style = TextStyle(
                    color = ColorProvider(WidgetSubtitle),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        } else {
            Image(
                ImageProvider(cover),
                book.title,
                GlanceModifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .cornerRadius(8.dp),
                ContentScale.Crop,
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = book.title,
                style = TextStyle(
                    color = ColorProvider(WidgetTitle),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                ),
            )
            if (!book.authors.isNullOrBlank()) {
                Text(
                    text = book.authors,
                    style = TextStyle(color = ColorProvider(WidgetSubtitle), fontSize = 10.sp),
                )
            }
        }
    }
}

/** Downloads and decodes an Open Library cover; null on any failure. */
private suspend fun loadCover(coverId: Long): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val request = okhttp3.Request.Builder()
            .url("https://covers.openlibrary.org/b/id/$coverId-M.jpg")
            .build()
        Network.okHttpClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val bytes = response.body?.bytes() ?: return@use null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }.getOrNull()
}