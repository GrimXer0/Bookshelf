package com.bookshelf.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bookshelf.ui.theme.BookColors
import com.bookshelf.ui.theme.RoomLight
import com.bookshelf.ui.theme.RoomSettings
import com.bookshelf.ui.theme.WallTheme
import com.bookshelf.update.AppUpdater
import com.bookshelf.update.UpdateCheckResult
import com.bookshelf.update.UpdateInfo
import kotlinx.coroutines.launch
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.Decoration
import com.bookshelf.domain.model.DecorationKind
import com.bookshelf.domain.model.ReadingStatus
import com.bookshelf.domain.model.ShelfItemId
import com.bookshelf.ui.components.AccessibleButton
import com.bookshelf.ui.components.AccessibleTopAction
import com.bookshelf.ui.components.BookSpine
import com.bookshelf.ui.components.DecorArt
import com.bookshelf.ui.components.EditBookDialog
import com.bookshelf.ui.components.ShelfUnit
import com.bookshelf.ui.components.WallBackground
import com.bookshelf.ui.navigation.ShelfItem
import com.bookshelf.ui.theme.PillBackground
import com.bookshelf.ui.theme.PillText
import com.bookshelf.ui.theme.ShelfSubtitle
import com.bookshelf.ui.theme.ShelfTitle
import com.bookshelf.ui.theme.TabActiveText
import com.bookshelf.ui.theme.TabInactiveText
import com.bookshelf.ui.theme.TabUnderline

/** Tabs across the top of the shelf. */
private enum class ShelfTab(val label: String) {
    TO_READ("To read"),
    READING("Reading"),
    READ("Read"),
    WISHLIST("Wishlist"),
    FAVOURITES("Favourites"),
}

/**
 * "My Shelf" home screen: serif header, tab row, wooden shelves full of
 * upright books, and a cream pill "Add to Shelf" button.
 *
 * Books and decorations can be dragged around the shelf to rearrange;
 * dropping one on another swaps their places. Tapping a decoration asks
 * before removing it; decorations are added with the "Decor" pill.
 */
@Composable
fun HomeScreen(
    books: List<Book>,
    decorations: List<Decoration>,
    roomSettings: RoomSettings = RoomSettings(),
    onRoomSettingsChange: (RoomSettings) -> Unit = {},
    onBookClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onOpenLog: () -> Unit = {},
    onPlaceItem: (ShelfItemId, Int, Float) -> Unit,
    onAddDecoration: (DecorationKind, String) -> Unit,
    onDeleteDecoration: (Long) -> Unit,
    onToggleFaceForward: (Book) -> Unit = {},
    onToggleFavorite: (Book) -> Unit = {},
    onUpdateBook: (Book) -> Unit = {},
    onDeleteBook: (Book) -> Unit = {},
) {
    var tab by remember { mutableStateOf(ShelfTab.TO_READ) }
    var showDecoPicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Decoration?>(null) }
    var previewBookId by remember { mutableStateOf<Long?>(null) }
    var editingBookId by remember { mutableStateOf<Long?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewBook = previewBookId?.let { id -> books.firstOrNull { it.id == id } }
    val editingBook = editingBookId?.let { id -> books.firstOrNull { it.id == id } }

    // Silent background update check on startup
    LaunchedEffect(Unit) {
        val result = AppUpdater.checkForUpdate(context)
        if (result is UpdateCheckResult.Available) {
            availableUpdate = result.info
        }
    }

    val titleColor = if (roomSettings.wall.isLight) Color(0xFF201A14) else ShelfTitle
    val subtitleColor = if (roomSettings.wall.isLight) Color(0xFF4F4539) else ShelfSubtitle

    // ── Drag-to-place state (free X & shelf placement) ────────────────
    val density = LocalDensity.current
    val boundsMap = remember { mutableMapOf<ShelfItemId, Rect>() }
    val shelfBoundsMap = remember { mutableMapOf<Int, Rect>() }
    var dragItem by remember { mutableStateOf<ShelfItem?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var grabOffset by remember { mutableStateOf(Offset.Zero) }
    // Drop destination: exact (shelfIndex, offsetXdp)
    var dropTargetShelf by remember { mutableStateOf<Int?>(null) }
    var dropTargetXdp by remember { mutableStateOf<Float?>(null) }

    // Clear stale hit-test bounds when switching tabs.
    LaunchedEffect(tab) {
        boundsMap.clear()
        shelfBoundsMap.clear()
    }

    val visibleItems = (books.map { ShelfItem.BookItem(it) } +
        decorations.map { ShelfItem.DecoItem(it) })
        .sortedBy { it.position }
        .filter { item ->
            when (item) {
                is ShelfItem.BookItem -> when (tab) {
                    ShelfTab.TO_READ -> item.book.status == ReadingStatus.TO_READ
                    ShelfTab.READING -> item.book.status == ReadingStatus.READING
                    ShelfTab.READ -> item.book.status == ReadingStatus.READ
                    ShelfTab.WISHLIST -> item.book.status == ReadingStatus.WISHLIST
                    ShelfTab.FAVOURITES -> item.book.isFavorite
                }
                is ShelfItem.DecoItem -> item.decoration.shelfTab == tab.name
            }
        }

    WallBackground(
        wallTheme = roomSettings.wall,
        roomLight = roomSettings.light,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Header ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 24.dp, top = 16.dp, end = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "My Shelf",
                    color = titleColor,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 34.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccessibleTopAction(
                        label = "Log",
                        icon = Icons.Outlined.History,
                        onClick = onOpenLog,
                    )
                    AccessibleTopAction(
                        label = "Room",
                        icon = Icons.Outlined.Settings,
                        onClick = { showSettings = true },
                    )
                }
            }
            Text(
                text = if (books.size == 1) "1 book" else "${books.size} books",
                color = subtitleColor,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                modifier = Modifier.padding(start = 26.dp, top = 2.dp, end = 24.dp),
            )

            // ── Tabs ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShelfTab.entries.forEach { shelfTab ->
                    TabItem(
                        label = shelfTab.label,
                        icon = when (shelfTab) {
                            ShelfTab.TO_READ -> Icons.Outlined.MenuBook
                            ShelfTab.READING -> Icons.Outlined.AutoStories
                            ShelfTab.READ -> Icons.Outlined.CheckCircle
                            ShelfTab.WISHLIST -> Icons.Outlined.Bookmark
                            ShelfTab.FAVOURITES -> Icons.Outlined.FavoriteBorder
                        },
                        selected = tab == shelfTab,
                        isLightWall = roomSettings.wall.isLight,
                        onClick = { tab = shelfTab },
                    )
                }
            }

            // ── Shelves (slides horizontally when switching tabs) ─────────
            AnimatedContent(
                targetState = tab,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally(animationSpec = tween(280)) { w ->
                        if (forward) w else -w
                    }
                    val exit = slideOutHorizontally(animationSpec = tween(280)) { w ->
                        if (forward) -w else w
                    }
                    enter togetherWith exit
                },
                label = "shelfSlide",
            ) { activeTab ->
                val tabItems = (books.map { ShelfItem.BookItem(it) } +
                    decorations.map { ShelfItem.DecoItem(it) })
                    .sortedBy { it.position }
                    .filter { item ->
                        when (item) {
                            is ShelfItem.BookItem -> when (activeTab) {
                                ShelfTab.TO_READ -> item.book.status == ReadingStatus.TO_READ
                                ShelfTab.READING -> item.book.status == ReadingStatus.READING
                                ShelfTab.READ -> item.book.status == ReadingStatus.READ
                                ShelfTab.WISHLIST -> item.book.status == ReadingStatus.WISHLIST
                                ShelfTab.FAVOURITES -> item.book.isFavorite
                            }
                            is ShelfItem.DecoItem -> item.decoration.shelfTab == activeTab.name
                        }
                    }

                val shelfScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(shelfScrollState, enabled = dragItem == null)
                        .padding(bottom = 96.dp),
                ) {
                    if (tabItems.isEmpty() && roomSettings.largePrintMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Nothing here yet. Add a book!",
                                color = subtitleColor,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else if (roomSettings.largePrintMode) {
                        // Large Print / Easy-Read Mode: big, high-contrast book cards on shelves
                        val largeBooks = tabItems.filterIsInstance<ShelfItem.BookItem>().map { it.book }
                        if (largeBooks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Nothing here yet. Tap “+ Add Book” below!",
                                    color = titleColor,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                largeBooks.forEach { book ->
                                    LargePrintBookCard(
                                        book = book,
                                        onClick = { previewBookId = book.id },
                                    )
                                }
                            }
                        }
                    } else {
                        val maxShelf = maxOf(2, tabItems.maxOfOrNull { it.shelfIndex } ?: 0)
                        val displayShelves = (0..maxShelf).map { idx ->
                            tabItems.filter { it.shelfIndex == idx }.sortedBy { it.position }
                        }
                        val uniformBayHeight = (185f * roomSettings.bookScale.coerceAtLeast(1f)).dp
                        displayShelves.forEachIndexed { shelfIndex, shelfItems ->
                            val isTargetShelf = dragItem != null && dropTargetShelf == shelfIndex
                            val resolvedPositions = resolveShelfPositions(shelfItems, roomSettings.bookScale)
                            ShelfUnit(
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .onGloballyPositioned { coords ->
                                        shelfBoundsMap[shelfIndex] = coords.boundsInWindow()
                                    },
                                bayHeight = uniformBayHeight,
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    // Empty state prompt on top shelf when tab has no items
                                    if (shelfItems.isEmpty() && shelfIndex == 0 && tabItems.isEmpty() && !isTargetShelf) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Nothing here yet. Tap “+ Add Book”!",
                                                color = subtitleColor,
                                                fontSize = 16.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }

                                    // Exact landing preview ghost right on the wooden shelf at (dropTargetShelf, dropTargetXdp)
                                    val draggedNow = dragItem
                                    val previewX = dropTargetXdp
                                    if (isTargetShelf && draggedNow != null && previewX != null) {
                                        val ghostWidth = estimatedItemWidthDp(draggedNow, roomSettings.bookScale).dp
                                        val ghostHeight = estimatedItemHeightDp(draggedNow, roomSettings.bookScale).dp
                                        Box(
                                            modifier = Modifier
                                                .offset(x = previewX.dp)
                                                .width(ghostWidth)
                                                .height(ghostHeight)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(TabUnderline.copy(alpha = 0.25f))
                                                .border(2.dp, TabUnderline, RoundedCornerShape(4.dp)),
                                        )
                                    }

                                    // Render books first (zIndex 1f), then decorations in front (zIndex 5f)
                                    val layeredItems = shelfItems.sortedBy {
                                        if (it is ShelfItem.BookItem) 0 else 1
                                    }
                                    layeredItems.forEach { item ->
                                        val xDp = resolvedPositions[item.shelfId] ?: 16f
                                        val itemZ = if (item is ShelfItem.DecoItem) 5f else 1f
                                        DraggableShelfItem(
                                            item = item,
                                            scale = roomSettings.bookScale,
                                            boundsMap = boundsMap,
                                            isDragging = dragItem?.shelfId == item.shelfId,
                                            isHoverTarget = false,
                                            modifier = Modifier
                                                .zIndex(itemZ)
                                                .offset(x = xDp.dp),
                                            onDragStart = { pointer ->
                                                dragItem = item
                                                dragPointer = pointer
                                                grabOffset = pointer -
                                                    (boundsMap[item.shelfId]?.topLeft ?: pointer)
                                                dropTargetShelf = shelfIndex
                                                dropTargetXdp = xDp
                                            },
                                            onDrag = { pointer ->
                                                dragPointer = pointer
                                                val targetShelf = findTargetShelf(pointer, shelfBoundsMap)
                                                dropTargetShelf = targetShelf
                                                val shelfRect = targetShelf?.let { shelfBoundsMap[it] }
                                                if (targetShelf != null && shelfRect != null) {
                                                    val itemLeftPx = pointer.x - grabOffset.x
                                                    val rawXdp = (itemLeftPx - shelfRect.left) / density.density
                                                    val shelfWidthDp = shelfRect.width / density.density
                                                    val itemWidthDp = estimatedItemWidthDp(item, roomSettings.bookScale)
                                                    val clampedX = rawXdp.coerceIn(
                                                        8f,
                                                        (shelfWidthDp - itemWidthDp - 8f).coerceAtLeast(8f),
                                                    )
                                                    dropTargetXdp = if (item is ShelfItem.BookItem) {
                                                        val targetShelfItems = displayShelves.getOrNull(targetShelf).orEmpty()
                                                        val targetPositions = resolveShelfPositions(targetShelfItems, roomSettings.bookScale)
                                                        snapBookNextToNeighbors(
                                                            rawX = clampedX,
                                                            draggedWidth = itemWidthDp,
                                                            draggedId = item.shelfId,
                                                            shelfItems = targetShelfItems,
                                                            positions = targetPositions,
                                                            scale = roomSettings.bookScale,
                                                            shelfWidthDp = shelfWidthDp,
                                                        )
                                                    } else {
                                                        clampedX
                                                    }
                                                } else {
                                                    dropTargetXdp = null
                                                }
                                            },
                                            onDragEnd = {
                                                val targetShelf = dropTargetShelf
                                                val targetX = dropTargetXdp
                                                if (targetShelf != null && targetX != null) {
                                                    onPlaceItem(item.shelfId, targetShelf, targetX)
                                                }
                                                dragItem = null
                                                dropTargetShelf = null
                                                dropTargetXdp = null
                                            },
                                            onDragCancel = {
                                                dragItem = null
                                                dropTargetShelf = null
                                                dropTargetXdp = null
                                            },
                                            onBookClick = { bookId -> previewBookId = bookId },
                                            onDecoClick = {
                                                (item as? ShelfItem.DecoItem)?.let { deco ->
                                                    pendingDelete = deco.decoration
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Dragged item floating above everything ───────────────────
        dragItem?.let { item ->
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (dragPointer.x - grabOffset.x).toInt(),
                            y = (dragPointer.y - grabOffset.y - 24f).toInt(),
                        )
                    }
                    .zIndex(100f)
                    .scale(1.08f)
                    .alpha(0.95f)
                    .shadow(18.dp, RoundedCornerShape(6.dp)),
            ) {
                ShelfItemContent(
                    item = item,
                    scale = roomSettings.bookScale,
                    onBookClick = {},
                    onDecoClick = {},
                )
            }
        }

        // ── Bottom controls ──────────────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Decoration delete confirmation
            pendingDelete?.let { deco ->
                Row(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PillBackground)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Remove ${deco.kind.label}?",
                        color = PillText,
                        fontSize = 15.sp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Remove",
                        color = androidx.compose.ui.graphics.Color(0xFFC0574A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onDeleteDecoration(deco.id)
                                pendingDelete = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Text(
                        text = "Cancel",
                        color = PillText,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pendingDelete = null }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Decoration picker chips — animated slide/fade in.
            AnimatedVisibility(
                visible = showDecoPicker,
                enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(140)),
            ) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PillBackground.copy(alpha = 0.92f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DecorationKind.entries.forEach { kind ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddDecoration(kind, tab.name)
                                    showDecoPicker = false
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            DecorArt(kind = kind, width = 34.dp, height = 44.dp)
                            Text(
                                text = kind.label,
                                color = PillText,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Decor pill
                AccessibleButton(
                    label = "＋ Decor",
                    onClick = { showDecoPicker = !showDecoPicker },
                    primary = false,
                    minHeight = if (roomSettings.largePrintMode) 68.dp else 60.dp,
                    modifier = Modifier.weight(1f),
                )
                // Add-to-shelf pill
                AccessibleButton(
                    label = "＋ Add Book",
                    onClick = onAddClick,
                    primary = true,
                    minHeight = if (roomSettings.largePrintMode) 68.dp else 60.dp,
                    modifier = Modifier.weight(1.3f),
                )
            }
        }

        // ── Book preview card (tap a book → quick preview like Robine's Books) ──
        previewBook?.let { book ->
            BookPreviewDialog(
                book = book,
                onDismiss = { previewBookId = null },
                onOpenDetails = {
                    previewBookId = null
                    onBookClick(book.id)
                },
                onEditBook = {
                    previewBookId = null
                    editingBookId = book.id
                },
                onToggleCover = { onToggleFaceForward(book) },
                onToggleFavorite = { onToggleFavorite(book) },
            )
        }

        // ── Separate Edit Book menu (metadata + custom cover + delete) ──
        editingBook?.let { book ->
            EditBookDialog(
                book = book,
                onSave = { updated ->
                    onUpdateBook(updated)
                    editingBookId = null
                },
                onDelete = {
                    onDeleteBook(book)
                    editingBookId = null
                },
                onDismiss = { editingBookId = null },
            )
        }

        // ── Room settings dialog (wall, light, book scale, updates) ──
        if (showSettings) {
            RoomSettingsDialog(
                settings = roomSettings,
                currentVersion = AppUpdater.currentVersionName(context),
                updateStatus = updateStatusText,
                onChange = onRoomSettingsChange,
                onCheckUpdate = {
                    updateStatusText = "Checking GitHub Releases…"
                    scope.launch {
                        when (val res = AppUpdater.checkForUpdate(context)) {
                            is UpdateCheckResult.Available -> {
                                updateStatusText = "Update v${res.info.versionName} available!"
                                showSettings = false
                                availableUpdate = res.info
                            }
                            is UpdateCheckResult.UpToDate -> {
                                updateStatusText = "Up to date (v${res.currentVersion})"
                            }
                            is UpdateCheckResult.Error -> {
                                updateStatusText = res.message
                            }
                        }
                    }
                },
                onReplayTutorial = {
                    showSettings = false
                    onRoomSettingsChange(roomSettings.copy(hasSeenTutorial = false))
                },
                onDismiss = {
                    updateStatusText = null
                    showSettings = false
                },
            )
        }

        // ── In-app update dialog (downloads APK from GitHub Releases & launches installer) ──
        availableUpdate?.let { info ->
            UpdateAvailableDialog(
                info = info,
                onDismiss = { availableUpdate = null },
            )
        }

        // ── New-user onboarding tutorial (auto-shown on first launch, replayable from Room) ──
        if (!roomSettings.hasSeenTutorial) {
            NewUserTutorialDialog(
                onFinish = {
                    onRoomSettingsChange(roomSettings.copy(hasSeenTutorial = true))
                },
            )
        }
    }
}

@Composable
private fun PillButton(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .shadow(8.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp))
            .background(PillBackground)
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = PillText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * A shelf item (book or decoration) that can be dragged. Dragging lifts a
 * floating copy; dropping on another item swaps their shelf positions.
 *
 * Pointer tracking is exact: [androidx.compose.ui.input.pointer.PointerInputChange.position]
 * gives the finger's position in this item's local coordinate space on every
 * move event, so the window-space pointer is simply `localBounds.topLeft +
 * position` — no delta accumulation (which drifts by the touch slop and makes
 * drop hit-testing miss its target).
 */
@Composable
private fun DraggableShelfItem(
    item: ShelfItem,
    scale: Float,
    boundsMap: MutableMap<ShelfItemId, Rect>,
    isDragging: Boolean,
    isHoverTarget: Boolean,
    modifier: Modifier = Modifier,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onBookClick: (Long) -> Unit,
    onDecoClick: () -> Unit,
) {
    // Window bounds of this item, refreshed on every layout pass. The gesture
    // coordinates live in the same coordinate space, so they convert exactly.
    var localBounds by remember(item.shelfId) { mutableStateOf(Rect.Zero) }
    val haptic = LocalHapticFeedback.current

    // Entrance animation: books and decors gently drop & settle onto the wooden shelf.
    val enterProgress = remember(item.shelfId) { Animatable(0f) }
    LaunchedEffect(item.shelfId) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
    val hoverLift by animateDpAsState(
        targetValue = if (isHoverTarget) (-6).dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hoverLift",
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                localBounds = coords.boundsInWindow()
                boundsMap[item.shelfId] = localBounds
            }
            .graphicsLayer {
                val p = enterProgress.value
                alpha = if (isDragging) 0.25f else p.coerceIn(0f, 1f)
                translationY = (1f - p) * -32f
                scaleX = 0.88f + 0.12f * p
                scaleY = 0.88f + 0.12f * p
            }
            .offset(y = hoverLift)
            .pointerInput(item.shelfId) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDragStart(localBounds.topLeft + offset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onDrag(localBounds.topLeft + change.position)
                    },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel,
                )
            }
            .then(
                if (isHoverTarget) {
                    // Clear coral outline + lift on the item under the pointer: "drop here".
                    Modifier
                        .border(2.dp, TabUnderline, RoundedCornerShape(6.dp))
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(6.dp),
                            clip = false,
                            spotColor = TabUnderline.copy(alpha = 0.8f),
                        )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ShelfItemContent(
            item = item,
            scale = scale,
            onBookClick = onBookClick,
            onDecoClick = onDecoClick,
        )
    }
}

/** Renders a book spine / front cover or a decoration. */
@Composable
private fun ShelfItemContent(
    item: ShelfItem,
    scale: Float = 1f,
    onBookClick: (Long) -> Unit,
    onDecoClick: () -> Unit,
) {
    when (item) {
        is ShelfItem.BookItem -> BookSpine(
            book = item.book,
            scale = scale,
            onClick = { onBookClick(item.book.id) },
        )
        is ShelfItem.DecoItem -> {
            val (w, h) = decorShelfSize(item.decoration.kind, scale)
            DecorArt(
                kind = item.decoration.kind,
                width = w.dp,
                height = h.dp,
                modifier = Modifier.clickable { onDecoClick() },
            )
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isLightWall: Boolean = false,
    onClick: () -> Unit,
) {
    val activeColor = if (isLightWall) Color(0xFF1A1612) else TabActiveText
    val inactiveColor = if (isLightWall) Color(0xFF4A443C) else TabInactiveText
    val textColor = if (selected) activeColor else inactiveColor
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = textColor,
                fontSize = 19.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .height(4.dp)
                .width(if (selected) 68.dp else 0.dp)
                .background(if (selected) TabUnderline else TabInactiveText.copy(alpha = 0f)),
        )
    }
}

/**
 * Magnetically snaps a dragged book flush against a neighboring book's left or
 * right edge when dragged near or overlapping it (within 18dp), so books sit
 * neatly side-by-side while still allowing free placement anywhere else.
 */
private fun snapBookNextToNeighbors(
    rawX: Float,
    draggedWidth: Float,
    draggedId: ShelfItemId,
    shelfItems: List<ShelfItem>,
    positions: Map<ShelfItemId, Float>,
    scale: Float,
    shelfWidthDp: Float,
    snapThresholdDp: Float = 18f,
): Float {
    val maxX = (shelfWidthDp - draggedWidth - 8f).coerceAtLeast(8f)
    val otherBooks = shelfItems
        .filterIsInstance<ShelfItem.BookItem>()
        .filter { it.shelfId != draggedId }
    if (otherBooks.isEmpty()) return rawX.coerceIn(8f, maxX)

    val gap = 1.5f
    var bestX = rawX
    var bestDist = snapThresholdDp

    for (other in otherBooks) {
        val otherLeft = positions[other.shelfId] ?: continue
        val otherWidth = estimatedItemWidthDp(other, scale)
        val otherRight = otherLeft + otherWidth

        val snapRight = (otherRight + gap).coerceIn(8f, maxX)
        val snapLeft = (otherLeft - draggedWidth - gap).coerceIn(8f, maxX)

        // Check overlap first — if overlapping, push cleanly to the nearest non-overlapping side
        val overlaps = rawX < otherRight && (rawX + draggedWidth) > otherLeft
        if (overlaps) {
            val dLeft = kotlin.math.abs(rawX - snapLeft)
            val dRight = kotlin.math.abs(rawX - snapRight)
            return if (dLeft < dRight && otherLeft - draggedWidth - gap >= 8f) snapLeft else snapRight
        }

        // Magnetic snap when close to either edge
        val distToRight = kotlin.math.abs(rawX - snapRight)
        if (distToRight < bestDist) {
            bestDist = distToRight
            bestX = snapRight
        }
        val distToLeft = kotlin.math.abs(rawX - snapLeft)
        if (distToLeft < bestDist) {
            bestDist = distToLeft
            bestX = snapLeft
        }
    }
    return bestX.coerceIn(8f, maxX)
}

/** Resolves each shelf item's horizontal X (in dp): keeps saved `offsetXdp >= 0f`, auto-packs new items neatly. */
private fun resolveShelfPositions(
    items: List<ShelfItem>,
    scale: Float,
): Map<ShelfItemId, Float> {
    val result = mutableMapOf<ShelfItemId, Float>()
    var cursorX = 16f
    // First register explicitly placed items so auto-placed items start after them if needed.
    items.forEach { item ->
        if (item.offsetXdp >= 0f) {
            result[item.shelfId] = item.offsetXdp
            val rightEdge = item.offsetXdp + estimatedItemWidthDp(item, scale) + 6f
            if (rightEdge > cursorX) cursorX = rightEdge
        }
    }
    // Auto-place any items that haven't been manually dragged yet.
    items.forEach { item ->
        if (item.offsetXdp < 0f) {
            result[item.shelfId] = cursorX
            cursorX += estimatedItemWidthDp(item, scale) + 4f
        }
    }
    return result
}

private fun estimatedItemWidthDp(item: ShelfItem, scale: Float): Float = when (item) {
    is ShelfItem.DecoItem -> decorShelfSize(item.decoration.kind, scale).first
    is ShelfItem.BookItem -> {
        val pages = (item.book.pages ?: 320).coerceIn(64, 1200)
        val t = (pages - 64) / 1136f
        val base = if (item.book.faceForward) {
            88f + t * 40f
        } else {
            item.book.thicknessCm?.coerceIn(0.6f, 12f)?.let { it * 10.5f } ?: (22f + t * 25f)
        }
        base * scale
    }
}

private fun estimatedItemHeightDp(item: ShelfItem, scale: Float): Float = when (item) {
    is ShelfItem.DecoItem -> decorShelfSize(item.decoration.kind, scale).second
    is ShelfItem.BookItem -> {
        val pages = (item.book.pages ?: 320).coerceIn(64, 1200)
        val t = (pages - 64) / 1136f
        val base = item.book.heightCm?.coerceIn(8f, 38f)?.let { it * 8.2f } ?: (142f + t * 66f)
        base * scale
    }
}

/** Finds which shelf row [pointer] is over (or nearest vertically within 140px). */
private fun findTargetShelf(
    pointer: Offset,
    shelfBoundsMap: Map<Int, Rect>,
): Int? {
    shelfBoundsMap.entries.firstOrNull { (_, rect) ->
        pointer.y in rect.top..rect.bottom
    }?.let { return it.key }

    var bestShelf: Int? = null
    var bestDist = 140f
    for ((idx, rect) in shelfBoundsMap) {
        val dist = kotlin.math.abs(rect.center.y - pointer.y)
        if (dist < bestDist) {
            bestDist = dist
            bestShelf = idx
        }
    }
    return bestShelf
}

/** Natural shelf dimensions (width, height in dp) proportional to real books. */
private fun decorShelfSize(kind: DecorationKind, scale: Float = 1f): Pair<Float, Float> {
    val (w, h) = when (kind) {
        DecorationKind.MONSTERA -> 94f to 124f
        DecorationKind.VASE -> 86f to 118f
        DecorationKind.PLANT -> 88f to 114f
        DecorationKind.FRAME -> 84f to 110f
        DecorationKind.CANDLE -> 78f to 108f
        DecorationKind.STRING_LIGHTS -> 78f to 102f
        DecorationKind.BOOKS -> 86f to 96f
        DecorationKind.SUCCULENT -> 76f to 94f
    }
    return (w * scale) to (h * scale)
}

/**
 * Packs shelf items into rows based on estimated dp width so face-forward
 * covers and decorations never overflow horizontally off the wooden plank.
 */
private fun packShelves(
    items: List<ShelfItem>,
    maxShelfWidthDp: Float = 320f,
    scale: Float = 1f,
): List<List<ShelfItem>> {
    if (items.isEmpty()) return emptyList()
    val shelves = mutableListOf<List<ShelfItem>>()
    var current = mutableListOf<ShelfItem>()
    var currentWidth = 0f
    for (item in items) {
        val itemWidth = when (item) {
            is ShelfItem.DecoItem -> decorShelfSize(item.decoration.kind, scale).first + 2f
            is ShelfItem.BookItem -> {
                val pages = (item.book.pages ?: 320).coerceIn(64, 1200)
                val t = (pages - 64) / 1136f
                val w = if (item.book.faceForward) {
                    88f + t * 40f
                } else {
                    item.book.thicknessCm?.coerceIn(0.6f, 12f)?.let { it * 10.5f }
                        ?: (24f + t * 25f)
                }
                w * scale
            }
        }
        if (current.isNotEmpty() && currentWidth + itemWidth > maxShelfWidthDp) {
            shelves.add(current)
            current = mutableListOf()
            currentWidth = 0f
        }
        current.add(item)
        currentWidth += itemWidth + 2f
    }
    if (current.isNotEmpty()) shelves.add(current)
    return shelves
}

@Composable
private fun BookPreviewDialog(
    book: Book,
    onDismiss: () -> Unit,
    onOpenDetails: () -> Unit,
    onEditBook: () -> Unit,
    onToggleCover: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val context = LocalContext.current
    val coverUrl = book.effectiveCoverUrl
    val progress = if (book.pages != null && book.pages > 0) {
        (book.currentPage.toFloat() / book.pages).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animProgress = remember(book.id) { Animatable(0f) }
    LaunchedEffect(book.id) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = animProgress.value
                    transformOrigin = TransformOrigin.Center
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.86f + 0.14f * p
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF2B251E))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Big labeled action buttons (no tiny icon-only targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccessibleTopAction(
                    label = "Edit",
                    icon = Icons.Outlined.Edit,
                    onClick = onEditBook,
                    modifier = Modifier.weight(1f),
                )
                AccessibleTopAction(
                    label = if (book.faceForward) "Spine" else "Cover",
                    icon = Icons.Outlined.AutoStories,
                    active = book.faceForward,
                    onClick = onToggleCover,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccessibleTopAction(
                    label = if (book.isFavorite) "Favourited" else "Favourite",
                    icon = if (book.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    active = book.isFavorite,
                    onClick = onToggleFavorite,
                    modifier = Modifier.weight(1f),
                )
                AccessibleTopAction(
                    label = "Close",
                    icon = Icons.Filled.Close,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (coverUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = book.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(225.dp)
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(225.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = book.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = book.title,
                color = ShelfTitle,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
            )
            book.authors?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    color = ShelfSubtitle,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            if (book.pages != null && book.pages > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = TabUnderline,
                    trackColor = PillBackground.copy(alpha = 0.2f),
                )
                Text(
                    text = "${(progress * 100).toInt()}% • Page ${book.currentPage} of ${book.pages}",
                    color = ShelfSubtitle,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            AccessibleButton(
                label = "Open Details",
                onClick = onOpenDetails,
                primary = true,
                minHeight = 60.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PreviewIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = ShelfTitle,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RoomSettingsDialog(
    settings: RoomSettings,
    currentVersion: String = "1.0.0",
    updateStatus: String? = null,
    onChange: (RoomSettings) -> Unit,
    onCheckUpdate: () -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = progress.value
                    transformOrigin = TransformOrigin.Center
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.86f + 0.14f * p
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF2B251E))
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Room & Shelf",
                    color = ShelfTitle,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                )
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = ShelfTitle,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                        .padding(4.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Large Print / Easy-Read Mode toggle
            AccessibleButton(
                label = if (settings.largePrintMode) "Large Print Mode: ON ✓" else "Large Print Mode: OFF",
                onClick = { onChange(settings.copy(largePrintMode = !settings.largePrintMode)) },
                primary = settings.largePrintMode,
                minHeight = 56.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(text = "Wall", color = ShelfSubtitle, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WallTheme.entries.forEach { wall ->
                    val selected = wall == settings.wall
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onChange(settings.copy(wall = wall)) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(wall.middle)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) TabUnderline else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                ),
                        )
                        Text(
                            text = wall.label.split(" ").first(),
                            color = if (selected) ShelfTitle else ShelfSubtitle,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Lighting", color = ShelfSubtitle, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomLight.entries.forEach { light ->
                    val selected = light == settings.light
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) TabUnderline else Color.White.copy(alpha = 0.1f))
                            .clickable { onChange(settings.copy(light = light)) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = light.label,
                            color = if (selected) Color.White else ShelfSubtitle,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Book size: ${(settings.bookScale * 100).toInt()}%",
                color = ShelfSubtitle,
                fontSize = 13.sp,
            )
            Slider(
                value = settings.bookScale,
                onValueChange = { onChange(settings.copy(bookScale = it)) },
                valueRange = 0.7f..1.3f,
                colors = SliderDefaults.colors(
                    thumbColor = TabUnderline,
                    activeTrackColor = TabUnderline,
                    inactiveTrackColor = PillBackground.copy(alpha = 0.25f),
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))
            AccessibleButton(
                label = "Check for Updates (v$currentVersion)",
                onClick = onCheckUpdate,
                primary = false,
                minHeight = 52.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            if (updateStatus != null) {
                Text(
                    text = updateStatus,
                    color = TabUnderline,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            AccessibleButton(
                label = "View Tutorial",
                onClick = onReplayTutorial,
                primary = false,
                minHeight = 52.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            AccessibleButton(
                label = "Done",
                onClick = onDismiss,
                primary = true,
                minHeight = 56.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!downloading) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF2B251E))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Update Available",
                color = Color.White,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
            )
            Text(
                text = "Version ${info.versionName}",
                color = TabUnderline,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (info.releaseNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = info.releaseNotes,
                    color = Color(0xFFE6E2D5),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }

            if (downloading) {
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = TabUnderline,
                    trackColor = Color.White.copy(alpha = 0.2f),
                )
                Text(
                    text = "Downloading… ${(progress * 100).toInt()}%",
                    color = ShelfSubtitle,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            errorMsg?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = msg, color = Color(0xFFFF8A80), fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AccessibleButton(
                    label = "Later",
                    onClick = onDismiss,
                    primary = false,
                    enabled = !downloading,
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1f),
                )
                AccessibleButton(
                    label = if (downloading) "Installing…" else "Update",
                    onClick = {
                        downloading = true
                        errorMsg = null
                        scope.launch {
                            val res = AppUpdater.downloadAndInstall(context, info.downloadUrl) { p ->
                                progress = p
                            }
                            downloading = false
                            res.onSuccess { onDismiss() }
                                .onFailure { errorMsg = it.message ?: "Download failed" }
                        }
                    },
                    primary = true,
                    enabled = !downloading,
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1.3f),
                )
            }
        }
    }
}

private data class TutorialStep(
    val title: String,
    val body: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

/**
 * Interactive multi-step onboarding tutorial for new users.
 */
@Composable
private fun NewUserTutorialDialog(
    onFinish: () -> Unit,
) {
    val steps = remember {
        listOf(
            TutorialStep(
                title = "Welcome to My Shelf",
                body = "Organize your books across To read, Reading, Read, Wishlist, and Favourites — each tab slides smoothly across your wooden bookcase.",
                icon = Icons.Outlined.MenuBook,
            ),
            TutorialStep(
                title = "Add Books Your Way",
                body = "Tap “+ Add Book” to search Open Library with covers, scan a barcode, import a Goodreads CSV, or enter your own cover photo and book measurements.",
                icon = Icons.Outlined.AutoStories,
            ),
            TutorialStep(
                title = "Drag to Place Anywhere",
                body = "Long-press any book or decoration until it buzzes, then drag it into any gap between books or drop it onto an empty shelf.",
                icon = Icons.Outlined.Edit,
            ),
            TutorialStep(
                title = "Track Every Session",
                body = "Tap a book to preview, edit details, type your current page, or start a fullscreen reading timer. Tap “Log” in the top bar to see all your reading sessions.",
                icon = Icons.Outlined.History,
            ),
            TutorialStep(
                title = "Make the Room Yours",
                body = "Tap “Room” to switch wall colors, add warm or cool lighting, resize books, or enable Large Print Mode for bigger text and book cards.",
                icon = Icons.Outlined.Settings,
            ),
        )
    }

    var stepIndex by remember { mutableStateOf(0) }
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        )
    }

    val step = steps[stepIndex]
    val isLast = stepIndex == steps.lastIndex

    Dialog(onDismissRequest = onFinish) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = animProgress.value
                    transformOrigin = TransformOrigin.Center
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.88f + 0.12f * p
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF2B251E))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Step ${stepIndex + 1} of ${steps.size}",
                    color = ShelfSubtitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Skip",
                    color = TabUnderline,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onFinish() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(TabUnderline.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = step.icon,
                    contentDescription = null,
                    tint = TabUnderline,
                    modifier = Modifier.size(34.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = step.title,
                color = Color.White,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = step.body,
                color = Color(0xFFE6E2D5),
                fontSize = 16.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Progress dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                steps.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (i == stepIndex) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (i == stepIndex) TabUnderline else Color.White.copy(alpha = 0.25f)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (stepIndex > 0) {
                    AccessibleButton(
                        label = "Back",
                        onClick = { stepIndex-- },
                        primary = false,
                        minHeight = 56.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                AccessibleButton(
                    label = if (isLast) "Get Started" else "Next",
                    onClick = {
                        if (isLast) onFinish() else stepIndex++
                    },
                    primary = true,
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1.3f),
                )
            }
        }
    }
}

/**
 * Large Print / Easy-Read book card: full-width high-contrast card with cover,
 * 20sp bold title, 16sp author, and clear progress bar for low-vision users.
 */
@Composable
private fun LargePrintBookCard(
    book: Book,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val coverUrl = book.effectiveCoverUrl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF26221C))
            .border(2.dp, Color(0xFF8C867A), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = book.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(92.dp)
                    .wrapContentWidth()
                    .clip(RoundedCornerShape(4.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BookColors[(book.id.toInt() and 0x7FFF) % BookColors.size]),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.title,
                color = Color.White,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
            )
            book.authors?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    color = Color(0xFFE6E2D5),
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (book.pages != null && book.pages > 0) {
                val progress = (book.currentPage.toFloat() / book.pages).coerceIn(0f, 1f)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = TabUnderline,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
                Text(
                    text = "Page ${book.currentPage} of ${book.pages} (${(progress * 100).toInt()}%)",
                    color = Color(0xFFE6E2D5),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}