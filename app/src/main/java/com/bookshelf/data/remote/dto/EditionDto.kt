package com.bookshelf.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Response from `GET /isbn/{isbn}.json` — a single edition record.
 * All fields are optional/tolerant: Open Library records vary widely.
 */
data class EditionRecord(
    @SerializedName("title") val title: String? = null,
    @SerializedName("publishers") val publishers: List<String>? = null,
    @SerializedName("publish_date") val publishDate: String? = null,
    @SerializedName("covers") val covers: List<Long>? = null,
    @SerializedName("contributions") val contributions: List<String>? = null,
    @SerializedName("authors") val authors: List<AuthorRef>? = null,
    @SerializedName("number_of_pages") val numberOfPages: Int? = null,
    @SerializedName("physical_dimensions") val physicalDimensions: String? = null,
    @SerializedName("subjects") val subjects: List<String>? = null,
    @SerializedName("edition_name") val editionName: String? = null,
    // description may be a String or {value: ...}; we don't store it in v1 but stay tolerant.
    @SerializedName("description") val description: Any? = null,
)

/** Author reference (key only) — names require a second `/authors/{key}.json` call. */
data class AuthorRef(
    @SerializedName("key") val key: String? = null,
)

/** Response from `GET /authors/{key}.json`. */
data class AuthorEntity(
    @SerializedName("name") val name: String? = null,
)