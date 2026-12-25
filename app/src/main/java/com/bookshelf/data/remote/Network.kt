package com.bookshelf.data.remote

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** OkHttp client for Open Library: polite User-Agent + sane timeouts. */
object Network {

    const val BASE_URL = "https://openlibrary.org/"
    const val USER_AGENT = "Bookshelf/1.0.0 (Android)"

    fun okHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .build()
                chain.proceed(request)
            }
            .build()
}