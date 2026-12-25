package com.bookshelf

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalContext
import com.bookshelf.ui.navigation.BookshelfNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        (application as BookshelfApp).handleShareIntent(intent)
        setContent {
            val app = LocalContext.current.applicationContext as BookshelfApp
            BookshelfNavHost(app)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Widget taps / repeat shares land here while the app is alive.
        (application as BookshelfApp).handleShareIntent(intent)
    }
}