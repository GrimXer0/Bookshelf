package com.bookshelf.data

import com.bookshelf.data.local.BookDao
import com.bookshelf.data.local.DecorationDao
import com.bookshelf.data.local.ReadingSessionDao
import com.bookshelf.data.local.toDomain
import com.bookshelf.data.local.toEntity
import com.bookshelf.data.remote.OpenLibraryApi
import com.bookshelf.data.remote.dto.AuthorRef
import com.bookshelf.data.remote.dto.EditionRecord
import com.bookshelf.data.remote.dto.SearchDoc
import com.bookshelf.domain.isbn.Isbn
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.Decoration
import com.bookshelf.domain.model.DecorationKind
import com.bookshelf.domain.model.LookupOutcome
import com.bookshelf.domain.model.OpenLibraryBook
import com.bookshelf.domain.model.ReadingSession
import com.bookshelf.domain.model.ShelfItemId
import com.bookshelf.util.AuthorNameFlip
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.util.Collections
import java.util.regex.Pattern

interface BookRepository {

    fun observeBooks(): Flow<List<Book>>

    fun observeDecorations(): Flow<List<Decoration>>

    fun observeBook(id: Long): Flow<Book?>

    fun observeReadingSessions(): Flow<List<ReadingSession>>

    fun observeReadingSessionsForBook(bookId: Long): Flow<List<ReadingSession>>

    suspend fun logReadingSession(session: ReadingSession): Long

    suspend fun deleteReadingSession(session: ReadingSession)

    suspend fun findByIsbn(isbn13: String): Book?

    suspend fun getById(id: Long): Book?

    /** Inserts the book at the end of the shelf order. */
    suspend fun add(book: Book): Long

    suspend fun update(book: Book)

    suspend fun delete(book: Book)

    /** Adds a decoration at the end of the shelf order on [shelfTab]. */
    suspend fun addDecoration(kind: DecorationKind, shelfTab: String = "TO_READ"): Long

    suspend fun deleteDecoration(id: Long)

    /** Places [dragged] onto [targetShelfIndex] at the exact horizontal [offsetXdp]. */
    suspend fun placeItem(
        dragged: ShelfItemId,
        targetShelfIndex: Int,
        offsetXdp: Float,
    )

    /**
     * Look up an ISBN on Open Library (search.json first, /isbn/{isbn}.json fallback).
     * Results are cached in-memory for the session; [LookupOutcome.Failed] gets one retry.
     */
    suspend fun lookupIsbn(rawIsbn: String): LookupOutcome

    /**
     * Search Open Library by title/author keyword.
     * Returns up to [limit] results, or an empty list on failure.
     */
    suspend fun searchBooks(query: String, limit: Int = 20): List<OpenLibraryBook>
}

class DefaultBookRepository(
    private val dao: BookDao,
    private val decorationDao: DecorationDao,
    private val readingSessionDao: ReadingSessionDao,
    private val api: OpenLibraryApi,
) : BookRepository {

    /** LRU cache of the last [LOOKUP_CACHE_SIZE] lookups so re-scans don't re-hit the API. */
    private val lookupCache: MutableMap<String, LookupOutcome> =
        Collections.synchronizedMap(object : LinkedHashMap<String, LookupOutcome>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LookupOutcome>): Boolean =
                size > LOOKUP_CACHE_SIZE
        })

    override fun observeBooks(): Flow<List<Book>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeDecorations(): Flow<List<Decoration>> =
        decorationDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeBook(id: Long): Flow<Book?> =
        dao.observeById(id).map { it?.toDomain() }

    override fun observeReadingSessions(): Flow<List<ReadingSession>> =
        readingSessionDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeReadingSessionsForBook(bookId: Long): Flow<List<ReadingSession>> =
        readingSessionDao.observeForBook(bookId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun logReadingSession(session: ReadingSession): Long =
        readingSessionDao.insert(session.toEntity())

    override suspend fun deleteReadingSession(session: ReadingSession) =
        readingSessionDao.delete(session.toEntity())

    override suspend fun findByIsbn(isbn13: String): Book? =
        dao.findByIsbn(isbn13)?.toDomain()

    override suspend fun getById(id: Long): Book? =
        dao.getById(id)?.toDomain()

    override suspend fun add(book: Book): Long {
        val position = nextPosition()
        return dao.insert(book.toEntity().copy(position = position))
    }

    override suspend fun update(book: Book) =
        dao.update(book.toEntity())

    override suspend fun delete(book: Book) =
        dao.delete(book.toEntity())

    override suspend fun addDecoration(kind: DecorationKind, shelfTab: String): Long {
        val position = nextPosition()
        return decorationDao.insert(
            Decoration(
                kind = kind,
                shelfTab = shelfTab,
                position = position,
                createdAt = System.currentTimeMillis(),
            ).toEntity(),
        )
    }

    override suspend fun deleteDecoration(id: Long) {
        decorationDao.getById(id)?.let { decorationDao.delete(it) }
    }

    override suspend fun placeItem(
        dragged: ShelfItemId,
        targetShelfIndex: Int,
        offsetXdp: Float,
    ) {
        val clampedX = offsetXdp.coerceAtLeast(0f)
        when (dragged) {
            is ShelfItemId.Book -> {
                dao.getById(dragged.id)?.let {
                    dao.update(it.copy(shelfIndex = targetShelfIndex, offsetXdp = clampedX))
                }
            }
            is ShelfItemId.Decoration -> {
                decorationDao.getById(dragged.id)?.let {
                    decorationDao.update(it.copy(shelfIndex = targetShelfIndex, offsetXdp = clampedX))
                }
            }
        }
    }

    /** Next free position in the shared book+decoration order space. */
    private suspend fun nextPosition(): Int =
        maxOf(dao.maxPosition(), decorationDao.maxPosition()) + 1

    override suspend fun lookupIsbn(rawIsbn: String): LookupOutcome {
        val isbn13 = Isbn.toCanonicalIsbn13(rawIsbn)
            ?: return LookupOutcome.Failed("This doesn't look like a valid book ISBN.")

        lookupCache[isbn13]?.let { return it }

        val outcome = withRetry { outcomeForIsbn13(isbn13) }
        if (outcome !is LookupOutcome.Failed) lookupCache[isbn13] = outcome
        return outcome
    }

    /**
     * §8.2: search.json first; fall back to the edition record. Any exception becomes
     * [LookupOutcome.Failed] so the UI never sees Retrofit types. 404/403 on the edition
     * endpoint means "not cataloged" → [LookupOutcome.NotFound].
     */
    private suspend fun outcomeForIsbn13(isbn13: String): LookupOutcome {
        val search = try {
            api.search("isbn:$isbn13", OpenLibraryApi.SEARCH_FIELDS)
        } catch (t: Throwable) {
            return failed(t)
        }

        val doc = search.docs.firstOrNull { !it.title.isNullOrBlank() }
        if (doc != null) {
            val base = doc.toOpenLibraryBook(isbn13)
            if (base.title.isNotBlank()) {
                // Best-effort enrichment from /isbn/{isbn}.json for physical dimensions & pages.
                val edition = runCatching { api.edition(isbn13) }.getOrNull()
                val (hCm, tCm) = parsePhysicalDimensions(edition?.physicalDimensions)
                return LookupOutcome.Found(
                    base.copy(
                        pages = base.pages ?: edition?.numberOfPages?.takeIf { it > 0 },
                        heightCm = hCm,
                        thicknessCm = tCm,
                    ),
                )
            }
        }

        val edition: EditionRecord = try {
            api.edition(isbn13)
        } catch (t: Throwable) {
            return if (t is HttpException && (t.code() == 404 || t.code() == 403)) {
                LookupOutcome.NotFound
            } else {
                failed(t)
            }
        }

        val title = edition.title?.trim().orEmpty()
        if (title.isEmpty()) return LookupOutcome.NotFound

        val (heightCm, thicknessCm) = parsePhysicalDimensions(edition.physicalDimensions)
        return LookupOutcome.Found(
            OpenLibraryBook(
                title = title,
                authors = resolveAuthors(edition.authors.orEmpty(), edition.contributions.orEmpty()),
                isbn = isbn13,
                coverId = edition.covers?.firstOrNull { it > 0L },
                publisher = edition.publishers
                    ?.firstOrNull { it.isNotBlank() && !it.startsWith("Brand", ignoreCase = true) }
                    ?.trim(),
                year = YEAR_PATTERN.matcher(edition.publishDate.orEmpty()).let {
                    if (it.find()) it.group().toIntOrNull() else null
                },
                pages = edition.numberOfPages?.takeIf { it > 0 },
                heightCm = heightCm,
                thicknessCm = thicknessCm,
            ),
        )
    }

    /** Edition authors come as keys; contributions (if present) are already names. Cap key fetches at 3. */
    private suspend fun resolveAuthors(refs: List<AuthorRef>, contributions: List<String>): List<String> {
        if (contributions.isNotEmpty()) {
            return contributions.map(AuthorNameFlip::flip).filter { it.isNotBlank() }
        }
        if (refs.isEmpty()) return emptyList()
        return coroutineScope {
            refs.take(MAX_AUTHOR_FETCHES).map { ref ->
                async {
                    runCatching { ref.key?.let { api.author(it)?.name } }
                        .getOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun SearchDoc.toOpenLibraryBook(isbn13: String): OpenLibraryBook = OpenLibraryBook(
        title = title?.trim().orEmpty(),
        authors = authorName.orEmpty().map(AuthorNameFlip::flip).filter { it.isNotBlank() },
        isbn = isbn13,
        coverId = coverId?.takeIf { it > 0L },
        publisher = publisher
            ?.firstOrNull { it.isNotBlank() && !it.startsWith("Brand", ignoreCase = true) }
            ?.trim(),
        year = firstPublishYear?.takeIf { it in 1000..2100 },
        pages = numberOfPagesMedian?.takeIf { it > 0 },
    )

    private fun failed(cause: Throwable): LookupOutcome =
        LookupOutcome.Failed(NETWORK_FAILURE_MESSAGE, cause)

    /** One retry after [RETRY_BACKOFF_MS]; [LookupOutcome.NotFound] and [LookupOutcome.Found] are final. */
    private suspend fun withRetry(block: suspend () -> LookupOutcome): LookupOutcome {
        val first = block()
        if (first !is LookupOutcome.Failed) return first
        delay(RETRY_BACKOFF_MS)
        val second = block()
        return if (second !is LookupOutcome.Failed) second else first
    }

    override suspend fun searchBooks(query: String, limit: Int): List<OpenLibraryBook> {
        if (query.isBlank()) return emptyList()
        return try {
            val response = api.search(
                query = query.trim(),
                fields = OpenLibraryApi.SEARCH_FIELDS + ",isbn",
            )
            response.docs
                .take(limit)
                .map { doc ->
                    // Extract ISBN-13 from the isbn list if available.
                    val isbn13 = doc.isbn?.firstOrNull()?.let { isbn ->
                        if (Isbn.isValidIsbn13(isbn)) isbn
                        else if (Isbn.isValidIsbn10(isbn)) Isbn.isbn10ToIsbn13(isbn)
                        else null
                    } ?: ""
                    doc.toOpenLibraryBook(isbn13)
                }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Parses Open Library `physical_dimensions` strings such as:
     * `"20.3 x 13.5 x 2.8 centimeters"`, `"8.2 x 5.5 x 1.1 inches"`, `"210 x 140 x 28 mm"`.
     * Returns `(heightCm, thicknessCm)` with values rounded to 1 decimal place.
     */
    private fun parsePhysicalDimensions(raw: String?): Pair<Float?, Float?> {
        if (raw.isNullOrBlank()) return null to null
        val lower = raw.lowercase()
        val factor = when {
            lower.contains("inch") || lower.contains("in.") || lower.endsWith(" in") || lower.contains("\"") -> 2.54f
            lower.contains("mm") || lower.contains("millimeter") -> 0.1f
            else -> 1f // centimeters
        }
        val nums = mutableListOf<Float>()
        val matcher = NUMBER_PATTERN.matcher(lower)
        while (matcher.find()) {
            matcher.group().toFloatOrNull()?.takeIf { it > 0f }?.let { nums.add(it * factor) }
        }
        if (nums.isEmpty()) return null to null
        val sorted = nums.sorted()
        val heightCm = sorted.last().takeIf { it in 5f..45f }?.let { Math.round(it * 10f) / 10f }
        val thicknessCm = if (sorted.size >= 3) {
            sorted.first().takeIf { it in 0.3f..15f }?.let { Math.round(it * 10f) / 10f }
        } else {
            null
        }
        return heightCm to thicknessCm
    }

    private companion object {
        const val LOOKUP_CACHE_SIZE = 20
        const val MAX_AUTHOR_FETCHES = 3
        const val RETRY_BACKOFF_MS = 1_000L
        const val NETWORK_FAILURE_MESSAGE = "Couldn't reach Open Library. Check your connection and try again."
        val YEAR_PATTERN: Pattern = Pattern.compile("\\b(1[89]\\d{2}|20\\d{2})\\b")
        val NUMBER_PATTERN: Pattern = Pattern.compile("\\d+(?:\\.\\d+)?")
    }
}
