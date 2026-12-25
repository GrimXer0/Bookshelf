package com.bookshelf.ui.components

import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.domain.isbn.Isbn
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.ui.theme.BookColors
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.PillText
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabUnderline
import java.io.File

/**
 * Copies a gallery-picked image URI into internal app storage so the cover
 * persists across app restarts even after temporary URI permissions expire.
 */
fun copyCoverImageToStorage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "covers").apply { mkdirs() }
    val outFile = File(dir, "cover_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        outFile.outputStream().use { output -> input.copyTo(output) }
    }
    outFile.absolutePath
}.getOrNull()

/**
 * Dedicated Edit Book dialog — separate from View Details — allowing the user
 * to edit all metadata fields and pick or paste a custom cover image.
 */
@Composable
fun EditBookDialog(
    book: Book,
    onSave: (Book) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember(book.id) { mutableStateOf(book.title) }
    var authors by remember(book.id) { mutableStateOf(book.authors.orEmpty()) }
    var isbn by remember(book.id) { mutableStateOf(book.isbn.orEmpty()) }
    var coverUrl by remember(book.id) { mutableStateOf(book.coverUrl.orEmpty()) }
    var spineUrl by remember(book.id) { mutableStateOf(book.spineUrl.orEmpty()) }
    var pagesText by remember(book.id) { mutableStateOf(book.pages?.toString().orEmpty()) }
    var yearText by remember(book.id) { mutableStateOf(book.year?.toString().orEmpty()) }
    var heightCmText by remember(book.id) { mutableStateOf(book.heightCm?.toString().orEmpty()) }
    var thicknessCmText by remember(book.id) { mutableStateOf(book.thicknessCm?.toString().orEmpty()) }
    var publisher by remember(book.id) { mutableStateOf(book.publisher.orEmpty()) }
    var notes by remember(book.id) { mutableStateOf(book.notes.orEmpty()) }
    var status by remember(book.id) { mutableStateOf(book.status) }
    var faceForward by remember(book.id) { mutableStateOf(book.faceForward) }
    var confirmDelete by remember(book.id) { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        copyCoverImageToStorage(context, uri)?.let { savedPath ->
            coverUrl = savedPath
        }
    }
    val spinePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        copyCoverImageToStorage(context, uri)?.let { savedPath ->
            spineUrl = savedPath
        }
    }

    val previewCover = coverUrl.takeIf { it.isNotBlank() }
        ?: book.coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg" }
    val canSave = title.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        WallBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Fullscreen top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccessibleBackButton(onClick = onDismiss)
                    Text(
                        text = "Edit Book",
                        color = ShelfTitle,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                    )
                }

            // Cover preview + gallery picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (previewCover != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(previewCover)
                            .crossfade(true)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(64.dp)
                            .height(96.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(96.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(PillBackground)
                                .clickable { coverPicker.launch("image/*") }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Choose cover",
                                color = PillText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (coverUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .clickable { coverUrl = "" }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(text = "Reset", color = ShelfSubtitle, fontSize = 13.sp)
                            }
                        }
                    }
                    EditField(
                        value = coverUrl,
                        onValueChange = { coverUrl = it },
                        label = "Cover URL",
                    )
                }
            }

            // Custom spine photo picker + narrow spine preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (spineUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(spineUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Custom spine",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(28.dp)
                            .height(78.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(78.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(PillBackground)
                            .clickable { spinePicker.launch("image/*") }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = if (spineUrl.isBlank()) "Upload spine photo" else "Change spine photo",
                            color = PillText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (spineUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { spineUrl = "" }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Text(text = "Reset", color = ShelfTitle, fontSize = 14.sp)
                        }
                    }
                }
            }

            EditField(value = title, onValueChange = { title = it }, label = "Title *")
            EditField(value = authors, onValueChange = { authors = it }, label = "Author")
            EditField(value = isbn, onValueChange = { isbn = it }, label = "ISBN")

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditField(
                    value = pagesText,
                    onValueChange = { pagesText = it.filter(Char::isDigit) },
                    label = "Pages",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                EditField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit) },
                    label = "Year",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditField(
                    value = heightCmText,
                    onValueChange = { heightCmText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Height (cm)",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                EditField(
                    value = thicknessCmText,
                    onValueChange = { thicknessCmText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Thickness (cm)",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
            }

            EditField(value = publisher, onValueChange = { publisher = it }, label = "Publisher")
            EditField(value = notes, onValueChange = { notes = it }, label = "Notes", singleLine = false)

            Text(text = "Shelf", color = ShelfSubtitle, fontSize = 12.sp)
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) TabUnderline else Color.White.copy(alpha = 0.1f))
                            .clickable { status = s }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = s.label,
                            color = if (selected) Color.White else ShelfSubtitle,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            Text(text = "On the shelf", color = ShelfSubtitle, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Spine", true to "Show cover").forEach { (face, label) ->
                    val selected = faceForward == face
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) TabUnderline else Color.White.copy(alpha = 0.1f))
                            .clickable { faceForward = face }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else ShelfSubtitle,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccessibleButton(
                    label = "Cancel",
                    onClick = onDismiss,
                    primary = false,
                    minHeight = 60.dp,
                    modifier = Modifier.weight(1f),
                )
                AccessibleButton(
                    label = "Save",
                    onClick = {
                        val normalizedIsbn = isbn.trim().takeIf { it.isNotEmpty() }
                            ?.let { Isbn.toCanonicalIsbn13(it) ?: it }
                        onSave(
                            book.copy(
                                title = title.trim(),
                                authors = authors.trim().ifBlank { null },
                                isbn = normalizedIsbn,
                                coverUrl = coverUrl.trim().ifBlank { null },
                                spineUrl = spineUrl.trim().ifBlank { null },
                                pages = pagesText.toIntOrNull()?.takeIf { it > 0 },
                                year = yearText.toIntOrNull(),
                                heightCm = heightCmText.toFloatOrNull()?.takeIf { it > 0f },
                                thicknessCm = thicknessCmText.toFloatOrNull()?.takeIf { it > 0f },
                                publisher = publisher.trim().ifBlank { null },
                                notes = notes.trim().ifBlank { null },
                                status = status,
                                faceForward = faceForward,
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    },
                    primary = true,
                    enabled = canSave,
                    minHeight = 60.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            if (onDelete != null) {
                Spacer(modifier = Modifier.height(10.dp))
                if (confirmDelete) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccessibleButton(
                            label = "Keep Book",
                            onClick = { confirmDelete = false },
                            primary = false,
                            minHeight = 56.dp,
                            modifier = Modifier.weight(1f),
                        )
                        AccessibleButton(
                            label = "Confirm Delete",
                            icon = Icons.Outlined.Delete,
                            onClick = onDelete,
                            danger = true,
                            minHeight = 56.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    AccessibleButton(
                        label = "Remove from shelf",
                        icon = Icons.Outlined.Delete,
                        onClick = { confirmDelete = true },
                        danger = true,
                        minHeight = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun EditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = ShelfSubtitle, fontSize = 12.sp) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ShelfTitle,
            unfocusedTextColor = ShelfTitle,
            focusedBorderColor = TabUnderline,
            unfocusedBorderColor = ShelfSubtitle.copy(alpha = 0.35f),
            cursorColor = TabUnderline,
        ),
    )
}
