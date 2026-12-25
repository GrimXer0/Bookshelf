package com.bookshelf.di

import android.content.Context
import com.bookshelf.data.BookRepository
import com.bookshelf.data.DefaultBookRepository
import com.bookshelf.data.local.BookshelfDatabase
import com.bookshelf.data.remote.Network
import com.bookshelf.data.remote.OpenLibraryApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Lightweight service locator (no DI framework in v1). Built once in [com.bookshelf.BookshelfApp].
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: BookshelfDatabase by lazy { BookshelfDatabase.create(appContext) }

    private val api: OpenLibraryApi by lazy {
        Retrofit.Builder()
            .baseUrl(Network.BASE_URL)
            .client(Network.okHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenLibraryApi::class.java)
    }

    val repository: BookRepository by lazy {
        DefaultBookRepository(
            dao = database.bookDao(),
            decorationDao = database.decorationDao(),
            readingSessionDao = database.readingSessionDao(),
            api = api,
        )
    }
}
