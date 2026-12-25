package com.bookshelf

import android.app.Application
import android.content.Intent
import com.bookshelf.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow

class BookshelfApp : Application() {

    lateinit var container: AppContainer
        private set

    /**
     * Text shared into the app from other apps (ACTION_SEND text/plain).
     * The nav host collects and consumes it; MainActivity fills it in.
     */
    val sharedText = MutableStateFlow<String?>(null)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Picks up a share intent, if this is one; otherwise ignores it. */
    fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        if (intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        if (!text.isNullOrBlank()) sharedText.value = text
    }
}