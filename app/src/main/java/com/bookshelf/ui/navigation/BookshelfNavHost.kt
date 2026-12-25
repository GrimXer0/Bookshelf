package com.bookshelf.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bookshelf.BookshelfApp
import com.bookshelf.data.BookRepository
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.Decoration
import com.bookshelf.domain.model.DecorationKind
import com.bookshelf.domain.model.LookupOutcome
import com.bookshelf.domain.model.OpenLibraryBook
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.domain.model.ShelfItemId
import com.bookshelf.share.ShareTextParser
import com.bookshelf.ui.add.AddScreen
import com.bookshelf.ui.detail.DetailScreen
import com.bookshelf.ui.home.HomeScreen
import com.bookshelf.ui.log.ReadingLogScreen
import com.bookshelf.widget.updateAllWidgets
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val ADD = "add"
    const val LOG = "log"
    const val DETAIL = "detail/{bookId}"
    fun detail(bookId: Long) = "detail/$bookId"
}

/** ViewModel for the home screen. */
class HomeViewModel(
    private val repository: BookRepository,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeBooks(),
        repository.observeDecorations(),
    ) { books, decorations ->
        HomeUiState(books = books, decorations = decorations)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
    )

    /** Places a dragged shelf item onto [targetShelfIndex] at the exact horizontal [offsetXdp]. */
    fun placeItem(
        dragged: ShelfItemId,
        targetShelfIndex: Int,
        offsetXdp: Float,
    ) {
        viewModelScope.launch {
            repository.placeItem(dragged, targetShelfIndex, offsetXdp)
        }
    }

    fun addDecoration(kind: DecorationKind, shelfTab: String) {
        viewModelScope.launch { repository.addDecoration(kind, shelfTab) }
    }

    fun deleteDecoration(id: Long) {
        viewModelScope.launch { repository.deleteDecoration(id) }
    }

    fun toggleFaceForward(book: Book) {
        viewModelScope.launch {
            repository.update(
                book.copy(
                    faceForward = !book.faceForward,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun toggleFavorite(book: Book) {
        viewModelScope.launch {
            repository.update(
                book.copy(
                    isFavorite = !book.isFavorite,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun updateBook(book: Book) {
        viewModelScope.launch { repository.update(book) }
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch { repository.delete(book) }
    }
}

data class HomeUiState(
    val books: List<Book> = emptyList(),
    val decorations: List<Decoration> = emptyList(),
) {
    /** Books and decorations interleaved in shelf order. */
    fun merged(): List<ShelfItem> =
        (books.map { ShelfItem.BookItem(it) } + decorations.map { ShelfItem.DecoItem(it) })
            .sortedBy { it.position }
}

/** One thing standing on a shelf: a book or a decoration. */
sealed interface ShelfItem {
    val shelfId: ShelfItemId
    val position: Int
    val shelfIndex: Int
    val offsetXdp: Float

    data class BookItem(val book: Book) : ShelfItem {
        override val shelfId: ShelfItemId = ShelfItemId.Book(book.id)
        override val position: Int = book.position
        override val shelfIndex: Int = book.shelfIndex
        override val offsetXdp: Float = book.offsetXdp
    }

    data class DecoItem(val decoration: Decoration) : ShelfItem {
        override val shelfId: ShelfItemId = ShelfItemId.Decoration(decoration.id)
        override val position: Int = decoration.position
        override val shelfIndex: Int = decoration.shelfIndex
        override val offsetXdp: Float = decoration.offsetXdp
    }
}

/**
 * Central navigation host for the app.
 */
@Composable
fun BookshelfNavHost(
    app: BookshelfApp,
) {
    val navController = rememberNavController()

    // ── Share-in: text shared from other apps lands on the shelf ───────
    LaunchedEffect(app) {
        app.sharedText.collect { text ->
            if (text == null) return@collect
            app.sharedText.value = null
            val repository = app.container.repository
            when (val parsed = ShareTextParser.parse(text)) {
                is ShareTextParser.Result.Isbn -> {
                    if (repository.findByIsbn(parsed.isbn) == null) {
                        when (val outcome = repository.lookupIsbn(parsed.isbn)) {
                            is LookupOutcome.Found ->
                                repository.add(outcome.book.toShelfBook())
                            LookupOutcome.NotFound ->
                                // Keep the share; the user can enrich it later.
                                repository.add(
                                    Book(
                                        title = "Book ${parsed.isbn}",
                                        isbn = parsed.isbn,
                                        isPlaceholder = true,
                                        addedAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis(),
                                    ),
                                )
                            is LookupOutcome.Failed -> Unit
                        }
                    }
                }
                is ShareTextParser.Result.Title ->
                    repository.add(
                        Book(
                            title = parsed.title,
                            authors = parsed.authors,
                            addedAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                null -> Unit
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { it / 10 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { -it / 14 }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { -it / 10 }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { it / 10 }
        },
    ) {
        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        HomeViewModel(app.container.repository)
                    }
                }
            )
            val state by homeViewModel.uiState.collectAsState()

            // Keep home-screen widgets in sync with the shelf.
            LaunchedEffect(state.books.size, state.decorations.size) {
                updateAllWidgets(app)
            }

            val roomSettingsStore = androidx.compose.runtime.remember {
                com.bookshelf.ui.theme.RoomSettingsStore(app)
            }
            val roomSettings by roomSettingsStore.settings.collectAsState()

            HomeScreen(
                books = state.books,
                decorations = state.decorations,
                roomSettings = roomSettings,
                onRoomSettingsChange = roomSettingsStore::update,
                onBookClick = { bookId ->
                    navController.navigate(Routes.detail(bookId))
                },
                onAddClick = {
                    navController.navigate(Routes.ADD)
                },
                onOpenLog = {
                    navController.navigate(Routes.LOG)
                },
                onPlaceItem = homeViewModel::placeItem,
                onAddDecoration = homeViewModel::addDecoration,
                onDeleteDecoration = homeViewModel::deleteDecoration,
                onToggleFaceForward = homeViewModel::toggleFaceForward,
                onToggleFavorite = homeViewModel::toggleFavorite,
                onUpdateBook = homeViewModel::updateBook,
                onDeleteBook = homeViewModel::deleteBook,
            )
        }

        composable(Routes.ADD) {
            AddScreen(
                repository = app.container.repository,
                onBookAdded = {
                    // Return to the shelf; the new book appears on it.
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }

        composable(Routes.LOG) {
            ReadingLogScreen(
                repository = app.container.repository,
                onBookClick = { bookId ->
                    navController.navigate(Routes.detail(bookId))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: 0L
            DetailScreen(
                bookId = bookId,
                repository = app.container.repository,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/** Maps an Open Library result onto a shelf book. */
private fun OpenLibraryBook.toShelfBook(): Book = Book(
    title = title,
    authors = authors.joinToString(", ").ifBlank { null },
    isbn = isbn?.ifBlank { null },
    coverId = coverId,
    publisher = publisher,
    year = year,
    pages = pages,
    heightCm = heightCm,
    thicknessCm = thicknessCm,
    status = ReadingStatus.TO_READ,
    addedAt = System.currentTimeMillis(),
    updatedAt = System.currentTimeMillis(),
)