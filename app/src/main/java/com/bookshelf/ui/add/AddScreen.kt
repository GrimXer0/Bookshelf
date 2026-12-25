package com.bookshelf.ui.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.data.BookRepository
import com.bookshelf.data.io.GoodreadsCsv
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.LookupOutcome
import com.bookshelf.domain.model.OpenLibraryBook
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.ui.components.AccessibleBackButton
import com.bookshelf.ui.components.AccessibleButton
import com.bookshelf.ui.components.WallBackground
import com.bookshelf.ui.components.copyCoverImageToStorage
import com.bookshelf.ui.scanner.ScannerScreen
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.PillText
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabUnderline
import com.bookshelf.ui.theme.WallMiddle
import com.bookshelf.ui.theme.wallBrush
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Add screen: search Open Library by keyword or enter a title/author manually,
 * then put the book on the shelf.
 */
@Composable
fun AddScreen(
    repository: BookRepository,
    onBookAdded: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var manualTitle by remember { mutableStateOf("") }
    var manualAuthor by remember { mutableStateOf("") }
    var manualIsbn by remember { mutableStateOf("") }
    var manualCoverUrl by remember { mutableStateOf("") }
    var manualPages by remember { mutableStateOf("") }
    var manualYear by remember { mutableStateOf("") }
    var manualHeightCm by remember { mutableStateOf("") }
    var manualThicknessCm by remember { mutableStateOf("") }
    var manualPublisher by remember { mutableStateOf("") }
    var manualNotes by remember { mutableStateOf("") }
    var manualStatus by remember { mutableStateOf(ReadingStatus.TO_READ) }
    var addedMessage by remember { mutableStateOf<String?>(null) }

    val viewModel = remember { AddViewModel(repository) }
    val results by viewModel.results.collectAsState()
    val searching by viewModel.searching.collectAsState()

    // ── Barcode scanner ──────────────────────────────────────────────
    var showScanner by remember { mutableStateOf(false) }

    // ── Goodreads CSV import / export (Storage Access Framework) ─────
    val context = LocalContext.current
    val coverPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        copyCoverImageToStorage(context, uri)?.let { savedPath ->
            manualCoverUrl = savedPath
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                val books = GoodreadsCsv.import(text)
                var added = 0
                books.forEach { book ->
                    // Skip ISBNs already on the shelf; tolerate bad rows.
                    val duplicate = book.isbn?.let { repository.findByIsbn(it) } != null
                    if (!duplicate && runCatching { repository.add(book) }.isSuccess) added++
                }
                addedMessage = "Imported $added book${if (added == 1) "" else "s"} from CSV"
            }.onFailure {
                addedMessage = "Could not read that CSV file"
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val books = repository.observeBooks().first()
                context.contentResolver.openOutputStream(uri)
                    ?.bufferedWriter()?.use { it.write(GoodreadsCsv.exportCsv(books)) }
                addedMessage = "Exported ${books.size} book${if (books.size == 1) "" else "s"}"
            }.onFailure {
                addedMessage = "Could not write the CSV file"
            }
        }
    }

    // Debounced search as the query changes.
    var searchJob by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(query) {
        searchJob?.cancel()
        if (query.length >= 2) {
            searchJob = scope.launch {
                delay(400)
                viewModel.search(query)
            }
        } else {
            viewModel.clear()
        }
    }

    WallBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Header with big labeled Back button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccessibleBackButton(onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Add to Shelf",
                    color = ShelfTitle,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp,
                )
            }

            // Search field
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search by title or author…", color = ShelfSubtitle) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfTitle,
                    unfocusedTextColor = ShelfTitle,
                    focusedBorderColor = TabUnderline,
                    unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                    cursorColor = TabUnderline,
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Barcode scan shortcut.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(PillBackground.copy(alpha = 0.92f))
                        .clickable { showScanner = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = PillText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Scan barcode", color = PillText, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Results / manual entry
            if (query.length >= 2) {
                if (searching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = TabUnderline)
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = "No results. Or enter it manually below.",
                        color = ShelfSubtitle,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(results) { book ->
                            SearchResultRow(
                                book = book,
                                onAdd = {
                                    scope.launch {
                                        val shelfBook = book.toBook()
                                        val duplicate = shelfBook.isbn?.let { repository.findByIsbn(it) } != null
                                        if (duplicate) {
                                            addedMessage = "“${book.title}” is already on your shelf"
                                        } else {
                                            repository.add(shelfBook)
                                            onBookAdded()
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                // Manual entry form
                ManualEntryForm(
                    title = manualTitle,
                    onTitleChange = { manualTitle = it },
                    author = manualAuthor,
                    onAuthorChange = { manualAuthor = it },
                    isbn = manualIsbn,
                    onIsbnChange = { manualIsbn = it },
                    coverUrl = manualCoverUrl,
                    onCoverUrlChange = { manualCoverUrl = it },
                    onPickCover = { coverPickerLauncher.launch("image/*") },
                    pages = manualPages,
                    onPagesChange = { manualPages = it.filter(Char::isDigit) },
                    year = manualYear,
                    onYearChange = { manualYear = it.filter(Char::isDigit) },
                    heightCm = manualHeightCm,
                    onHeightCmChange = { manualHeightCm = it.filter { c -> c.isDigit() || c == '.' } },
                    thicknessCm = manualThicknessCm,
                    onThicknessCmChange = { manualThicknessCm = it.filter { c -> c.isDigit() || c == '.' } },
                    publisher = manualPublisher,
                    onPublisherChange = { manualPublisher = it },
                    notes = manualNotes,
                    onNotesChange = { manualNotes = it },
                    status = manualStatus,
                    onStatusChange = { manualStatus = it },
                    canAdd = manualTitle.isNotBlank(),
                    onAdd = {
                        scope.launch {
                            val isbn13 = com.bookshelf.domain.isbn.Isbn.toCanonicalIsbn13(manualIsbn)
                            val duplicate = isbn13?.let { repository.findByIsbn(it) } != null
                            if (duplicate) {
                                addedMessage = "A book with that ISBN is already on your shelf"
                                return@launch
                            }
                            repository.add(
                                Book(
                                    title = manualTitle.trim(),
                                    authors = manualAuthor.trim().ifBlank { null },
                                    isbn = isbn13,
                                    coverUrl = manualCoverUrl.trim().ifBlank { null },
                                    pages = manualPages.toIntOrNull()?.takeIf { it > 0 },
                                    year = manualYear.toIntOrNull(),
                                    heightCm = manualHeightCm.toFloatOrNull()?.takeIf { it > 0f },
                                    thicknessCm = manualThicknessCm.toFloatOrNull()?.takeIf { it > 0f },
                                    publisher = manualPublisher.trim().ifBlank { null },
                                    notes = manualNotes.trim().ifBlank { null },
                                    status = manualStatus,
                                    addedAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                ),
                            )
                            addedMessage = "Added “$manualTitle” to your shelf"
                            manualTitle = ""
                            manualAuthor = ""
                            manualIsbn = ""
                            manualCoverUrl = ""
                            manualPages = ""
                            manualYear = ""
                            manualHeightCm = ""
                            manualThicknessCm = ""
                            manualPublisher = ""
                            manualNotes = ""
                            onBookAdded()
                        }
                    },
                    onImportCsv = {
                        importLauncher.launch(
                            arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"),
                        )
                    },
                    onExportCsv = { exportLauncher.launch("bookshelf-goodreads.csv") },
                )
            }

            // Confirmation toast-style message
            addedMessage?.let { message ->
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(PillBackground)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = message,
                        color = PillText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                LaunchedEffect(message) {
                    delay(2500)
                    addedMessage = null
                }
            }
        }

        // ── Barcode scanner overlay ────────────────────────────────────
        if (showScanner) {
            ScannerScreen(
                onDetected = { value ->
                    showScanner = false
                    scope.launch {
                        when (val outcome = repository.lookupIsbn(value)) {
                            is LookupOutcome.Found -> {
                                val book = outcome.book
                                repository.add(book.toBook())
                                addedMessage = "Added “${book.title}” to your shelf"
                                onBookAdded()
                            }
                            LookupOutcome.NotFound ->
                                addedMessage = "No Open Library match for $value"
                            is LookupOutcome.Failed ->
                                addedMessage = outcome.message
                        }
                    }
                },
                onClose = { showScanner = false },
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    book: OpenLibraryBook,
    onAdd: () -> Unit,
) {
    val context = LocalContext.current
    val coverUrl = book.coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WallMiddle.copy(alpha = 0.55f))
            .clickable { onAdd() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(46.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF2B2620)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = ShelfSubtitle,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.title,
                color = ShelfTitle,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            if (book.authors.isNotEmpty()) {
                Text(
                    text = book.authors.joinToString(", "),
                    color = ShelfSubtitle,
                    fontSize = 13.sp,
                )
            }
            if (book.year != null) {
                Text(
                    text = book.year.toString(),
                    color = ShelfSubtitle,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Add",
            color = TabUnderline,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun ManualEntryForm(
    title: String,
    onTitleChange: (String) -> Unit,
    author: String,
    onAuthorChange: (String) -> Unit,
    isbn: String,
    onIsbnChange: (String) -> Unit,
    coverUrl: String,
    onCoverUrlChange: (String) -> Unit,
    onPickCover: () -> Unit,
    pages: String,
    onPagesChange: (String) -> Unit,
    year: String,
    onYearChange: (String) -> Unit,
    heightCm: String,
    onHeightCmChange: (String) -> Unit,
    thicknessCm: String,
    onThicknessCmChange: (String) -> Unit,
    publisher: String,
    onPublisherChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    status: ReadingStatus,
    onStatusChange: (ReadingStatus) -> Unit,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Manual entry",
            color = ShelfSubtitle,
            fontSize = 14.sp,
        )
        // Cover picker + preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Book cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(58.dp)
                        .height(86.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(86.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(WallMiddle.copy(alpha = 0.7f))
                        .clickable { onPickCover() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = "Pick cover",
                        tint = ShelfSubtitle,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(PillBackground.copy(alpha = 0.92f))
                        .clickable { onPickCover() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = if (coverUrl.isBlank()) "Choose cover photo" else "Change cover photo",
                        color = PillText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                OutlinedTextField(
                    value = coverUrl,
                    onValueChange = onCoverUrlChange,
                    label = { Text("Cover URL (optional)", color = ShelfSubtitle) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ShelfTitle,
                        unfocusedTextColor = ShelfTitle,
                        focusedBorderColor = TabUnderline,
                        unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                        cursorColor = TabUnderline,
                    ),
                )
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Title *", color = ShelfSubtitle) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShelfTitle,
                unfocusedTextColor = ShelfTitle,
                focusedBorderColor = TabUnderline,
                unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                cursorColor = TabUnderline,
            ),
        )
        OutlinedTextField(
            value = author,
            onValueChange = onAuthorChange,
            label = { Text("Author", color = ShelfSubtitle) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShelfTitle,
                unfocusedTextColor = ShelfTitle,
                focusedBorderColor = TabUnderline,
                unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                cursorColor = TabUnderline,
            ),
        )
        OutlinedTextField(
            value = isbn,
            onValueChange = onIsbnChange,
            label = { Text("ISBN (optional)", color = ShelfSubtitle) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShelfTitle,
                unfocusedTextColor = ShelfTitle,
                focusedBorderColor = TabUnderline,
                unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                cursorColor = TabUnderline,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = pages,
                onValueChange = onPagesChange,
                label = { Text("Pages", color = ShelfSubtitle) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfTitle,
                    unfocusedTextColor = ShelfTitle,
                    focusedBorderColor = TabUnderline,
                    unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                    cursorColor = TabUnderline,
                ),
            )
            OutlinedTextField(
                value = year,
                onValueChange = onYearChange,
                label = { Text("Year", color = ShelfSubtitle) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfTitle,
                    unfocusedTextColor = ShelfTitle,
                    focusedBorderColor = TabUnderline,
                    unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                    cursorColor = TabUnderline,
                ),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = heightCm,
                onValueChange = onHeightCmChange,
                label = { Text("Height (cm)", color = ShelfSubtitle) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfTitle,
                    unfocusedTextColor = ShelfTitle,
                    focusedBorderColor = TabUnderline,
                    unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                    cursorColor = TabUnderline,
                ),
            )
            OutlinedTextField(
                value = thicknessCm,
                onValueChange = onThicknessCmChange,
                label = { Text("Thickness (cm)", color = ShelfSubtitle) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfTitle,
                    unfocusedTextColor = ShelfTitle,
                    focusedBorderColor = TabUnderline,
                    unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                    cursorColor = TabUnderline,
                ),
            )
        }
        OutlinedTextField(
            value = publisher,
            onValueChange = onPublisherChange,
            label = { Text("Publisher (optional)", color = ShelfSubtitle) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShelfTitle,
                unfocusedTextColor = ShelfTitle,
                focusedBorderColor = TabUnderline,
                unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                cursorColor = TabUnderline,
            ),
        )
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text("Notes (optional)", color = ShelfSubtitle) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ShelfTitle,
                unfocusedTextColor = ShelfTitle,
                focusedBorderColor = TabUnderline,
                unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.4f),
                cursorColor = TabUnderline,
            ),
        )
        // Shelf selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReadingStatus.entries.forEach { s ->
                val selected = s == status
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) TabUnderline else WallMiddle.copy(alpha = 0.6f))
                        .clickable { onStatusChange(s) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = s.label,
                        color = if (selected) Color.White else ShelfSubtitle,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        AccessibleButton(
            label = "Put on Shelf",
            onClick = onAdd,
            primary = true,
            enabled = canAdd,
            minHeight = 62.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        // Goodreads CSV import / export.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CsvButton(
                label = "Import Goodreads CSV",
                onClick = onImportCsv,
                modifier = Modifier.weight(1f),
            )
            CsvButton(
                label = "Export CSV",
                onClick = onExportCsv,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CsvButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WallMiddle.copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ShelfSubtitle,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

/** Maps a search result to a shelf book. */
private fun OpenLibraryBook.toBook(): Book = Book(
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

private class AddViewModel(
    private val repository: BookRepository,
) : ViewModel() {
    private val _results = MutableStateFlow<List<OpenLibraryBook>>(emptyList())
    val results: StateFlow<List<OpenLibraryBook>> = _results.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    fun search(query: String) {
        viewModelScope.launch {
            _searching.value = true
            _results.value = repository.searchBooks(query)
            _searching.value = false
        }
    }

    fun clear() {
        _results.value = emptyList()
        _searching.value = false
    }
}
