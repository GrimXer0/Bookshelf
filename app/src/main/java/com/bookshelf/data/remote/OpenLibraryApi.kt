package com.bookshelf.data.remote

import com.bookshelf.data.remote.dto.AuthorEntity
import com.bookshelf.data.remote.dto.EditionRecord
import com.bookshelf.data.remote.dto.SearchResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenLibraryApi {

    /** Primary lookup: one call returns title/authors/cover/year/publisher/pages. */
    @GET("search.json")
    suspend fun search(
        @Query("q") query: String,
        @Query("fields") fields: String,
    ): SearchResponse

    /** Fallback: richer single-edition record. */
    @GET("isbn/{isbn}.json")
    suspend fun edition(@Path("isbn") isbn: String): EditionRecord

    /** Resolve an author key to a display name (used by the fallback path). */
    @GET("authors/{key}.json")
    suspend fun author(@Path("key") key: String): AuthorEntity

    companion object {
        const val SEARCH_FIELDS =
            "key,title,author_name,cover_i,first_publish_year,publisher,number_of_pages_median"
    }
}