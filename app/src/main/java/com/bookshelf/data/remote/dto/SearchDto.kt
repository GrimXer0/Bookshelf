package com.bookshelf.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Response from `GET /search.json?q=isbn:{isbn}&fields=...`. */
data class SearchResponse(
    @SerializedName("numFound") val numFound: Int = 0,
    @SerializedName("docs") val docs: List<SearchDoc> = emptyList(),
)

/** A single work/edition document from the search index. */
data class SearchDoc(
    @SerializedName("key") val key: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("author_name") val authorName: List<String>? = null,
    @SerializedName("cover_i") val coverId: Long? = null,
    @SerializedName("first_publish_year") val firstPublishYear: Int? = null,
    @SerializedName("publisher") val publisher: List<String>? = null,
    @SerializedName("number_of_pages_median") val numberOfPagesMedian: Int? = null,
    @SerializedName("isbn") val isbn: List<String>? = null,
)