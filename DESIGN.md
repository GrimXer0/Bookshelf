# Bookshelf — Design Document

| | |
|---|---|
| **Version** | 1.0 — implementation-ready |
| **Date** | 2026-12-24 |
| **Package** | `com.bookshelf` |
| **Status** | Approved for build |

**Stack snapshot** (already fixed in the scaffold — do not change):

| Concern | Decision |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 (BOM 2026.11.01) |
| Toolchain | AGP 9.3.1, Kotlin 2.4.10, KSP 2.3.10, JDK 21 target |
| SDK | minSdk 26, compileSdk/targetSdk 37 |
| Scanning | CameraX 1.7.0 + ML Kit `barcode-scanning` 17.3.0 (bundled model, on-device) |
| Metadata | Open Library REST API (no key), Retrofit 3 + Gson + OkHttp 5 |
| Persistence | Room 2.8.4 (KSP), DB version 1, schema export to `app/schemas/` |
| Images | Coil 2.7.0 |
| Navigation | Navigation Compose 2.9.8 (string routes — no kotlinx-serialization dep in catalog) |
| DI | None. `AppContainer` service locator + `viewModel()` factory helpers |
| Testing | JUnit 4 only |

---

## 1. Product summary

**Bookshelf is a scan-first personal library.** Point your phone at the barcode on the back of a book, and Bookshelf pulls the title, author, and cover from Open Library and files it on your shelf in seconds. It exists for people who own physical books and want to know what they own, track what they're reading, and catalog a shelf without typing — a scanner that turns "Do I already own this?" into a two-second answer.

**Target user:** home readers and casual book collectors (10–2,000 books) who buy paper books and want a lightweight inventory + reading tracker. Not librarians (no MARC/libraries), not ebook readers.

**Core jobs-to-be-done:**

1. **Catalog fast** — "I just bought/found this book; get it on my shelf by scanning the barcode."
2. **Check ownership** — "Do I already own a copy of this ISBN?" answered at the shelf or via search.
3. **Track state** — mark books To Read / Reading / Read and see them filtered on the shelf.
4. **Fix the gaps** — when a book isn't in Open Library or the lookup fails, enter or correct details manually.
5. **Find a book I own** — search/sort the shelf by title, author, or status.

---

## 2. User flows

### F1 — Primary: scan a book → confirm → see it on shelf

1. On **Shelf**, tap the **Scan FAB** (or the scan action in the empty state).
2. **Scanner** opens; CameraX starts; user aims the back-cover barcode inside the frame.
3. ML Kit decodes → Bookshelf latches the result and stops scanning.
4. If the code is a valid book ISBN: a **result sheet** slides up showing cover (if resolvable), title, author, ISBN.
5. User taps **Add to shelf** → repository saves the book → sheet closes → Scanner pops → **Shelf** shows the new book (Room `Flow` updates the grid automatically).
6. If the ISBN already exists on the shelf, step 5 becomes a dialog: *"Already on your shelf"* → **View** (opens Book detail) or **Keep both** is *not* offered (see §9 duplicates).

### F2 — Manual add

1. On **Shelf**, empty state or overflow → **Add manually** (also reachable from the scanner's "Enter details manually").
2. **Add/Edit screen** opens in *add* mode; user types **title** (only required field) and optionally author, ISBN, publisher, year, pages, status, notes.
3. If an ISBN was typed/pasted, user can tap **Fetch metadata** → lookup runs inline → fields pre-fill (user can still edit).
4. Tap **Save** → validation (title non-blank; ISBN, if present, passes format check) → book saved → pop back to Shelf, snackbar *"Book added"*.

### F3 — Edit

1. From **Book detail** (or shelf long-press → Edit), tap **Edit**.
2. Same **Add/Edit screen** in *edit* mode, pre-filled.
3. Save → repository updates `updatedAt` → pop → detail refreshes.

### F4 — Delete

1. From **Book detail**, tap **Delete**.
2. Confirmation dialog (*"Delete ‘Title’? This can't be undone."*).
3. Confirm → repository deletes → pop to Shelf → snackbar with **Undo** (keeps the deleted row in memory for the session; Undo re-inserts).

### F5 — Search / filter / sort the shelf

1. On **Shelf**, tap the search icon → M3 search bar expands in the top app bar.
2. Typing filters the grid live (title / author / ISBN / publisher, case-insensitive `LIKE`).
3. Tap a **status filter chip** (All / To Read / Reading / Read) — chips and search combine.
4. Tap **Sort** → dropdown menu: Recently added (default), Title A–Z, Author A–Z.
5. Clearing search or chip returns to the full list.

### F6 — View book detail

1. Tap any book card on the shelf → **Book detail**.
2. Detail shows cover, title, authors, year, publisher, pages, ISBN, status control, notes.
3. Actions: **Edit**, **Delete**, and — when the record is a placeholder/failed lookup — **Retry lookup**.

### F7 — Retry a failed lookup

1. A scan that finds nothing (offline, unknown ISBN, API error) saves a **placeholder book**: title *"Unknown book"*, ISBN captured, `isPlaceholder = true`.
2. Later, from **Book detail** (or the shelf card's retry affordance), tap **Retry lookup**.
3. Repository re-queries Open Library:
   - Success → fields merged into the record (user-entered fields win over API values), `isPlaceholder = false`, snackbar *"Metadata updated"*.
   - Still failing → error snackbar with **Try again**; offer **Enter details manually** (routes to Edit).

### F8 — Barcode that isn't an ISBN

1. Scanner decodes a value that fails ISBN validation (e.g., a Code 39 library spine label, a QR-ish code, a product barcode).
2. Result sheet opens in **"Not a book barcode"** mode: shows the raw value + format name.
3. Options: **Scan again** (dismiss sheet, resume camera) or **Enter details manually** (add mode, raw value pre-filled into the notes field as *"Scanned code: …"*).

---

## 3. Screen inventory & wireframes

| # | Screen | Route | Purpose |
|---|---|---|---|
| S1 | Shelf | `shelf` (start) | Browse/search/filter the library; entry point to scan & manual add |
| S2 | Scanner | `scanner` | Camera + barcode decoding; result sheet |
| S3 | Book detail | `book/{bookId}` | Full record + status/notes + actions |
| S4 | Add/Edit book | `add`, `edit/{bookId}` | Manual entry and lookup-confirmed form |

### S1 — Shelf

**Purpose:** the home screen; single source of truth for the collection.
**Layout:** M3 `TopAppBar` ("Bookshelf" + search action + sort action) → horizontal `FilterChip` row (status) → `LazyVerticalGrid` of cover cards → `FloatingActionButton` (scan icon, extended on wide screens: "Scan book").
**Key components:** `SearchBar` (expanded state in app bar), `FilterChip` row, `LazyVerticalGrid(GridCells.Adaptive(minSize = 140.dp))`, `BookCoverCard` (cover + 2-line title ellipsized + status dot), empty state (illustration + "Scan your first book" / "Add manually"), loading state (grid skeleton of placeholder cards while the first Room emit is collected), search-no-results state.
**States:**
- *Empty (library empty):* centered icon + copy + two buttons (Scan / Add manually).
- *Empty (filters match nothing):* "No books match" + **Clear filters** action.
- *Loading:* skeleton grid (very brief; Room emits fast).
- *Success:* grid; each card shows a small status dot (see S3 palette).
- *Error:* effectively unreachable (local DB) — defensive full-screen error + retry just in case.

```
┌──────────────────────────────┐
│ Bookshelf              🔍  ⋮ │  ← TopAppBar (sort in ⋮ menu)
├──────────────────────────────┤
│ (All) (To Read) (Reading) …  │  ← FilterChip row, horizontal scroll
├──────────────────────────────┤
│ ┌───────┐   ┌───────┐        │
│ │ cover │   │ cover │        │  ← LazyVerticalGrid, 2 cols portrait
│ │       │   │       │        │     (3–4 in landscape)
│ └───────┘   └───────┘        │
│ Title…      Title…           │
│ ● Reading   ○ To Read        │  ← status dot + label
│ ┌───────┐   ┌───────┐        │
│ │ cover │   │ cover │  …     │
│ └───────┘   └───────┘        │
│                              │
│                        ╭───╮ │
│                        │ 📷│ │  ← FAB: Scan
│                        ╰───╯ │
└──────────────────────────────┘

Empty-library variant:
│                              │
│           📚                 │
│    Your shelf is empty       │
│  Scan a barcode or add one   │
│   manually to get started    │
│   [ Scan a book ]  [ Add ]   │
```

### S2 — Scanner

**Purpose:** capture a barcode and hand the result to the confirm step.
**Layout:** full-bleed `PreviewView` (back camera) with a translucent scrim; a rounded-rectangle scan frame with corner brackets in the upper-middle third; hint text under the frame; top bar overlay with **Close** (left) and **Torch toggle** (right, only when flash is available); result appears as a `ModalBottomSheet`.
**Key components:** `PreviewView` bound via CameraX, `Canvas`-drawn frame + corner brackets, `IconButton` torch, hint `Text`, `ModalBottomSheet` (result), permission rationale dialog.
**States:**
- *Requesting permission:* system permission dialog; on deny → **Permission denied state**: camera-off placeholder + explanation + **Grant permission** (re-request) / **Not now** (pop) / link to app settings if permanently denied.
- *Camera unavailable/error:* same placeholder style + "Camera unavailable" + retry / manual-add button.
- *Scanning (default):* live preview, hint "Align the barcode inside the frame".
- *Processing:* brief "Reading barcode…" chip while decode/validation runs (typically <300 ms).
- *Result — book found:* bottom sheet with cover thumbnail, title, authors, ISBN, **Add to shelf** (primary) and **Enter details manually** (text).
- *Result — not an ISBN:* sheet shows raw value + "This doesn't look like a book barcode", **Scan again**, **Enter details manually**.

```
┌──────────────────────────────┐
│ ✕                    🔦     │  ← overlay icons on scrim
│                              │
│        (camera preview)      │
│      ╭──────────────╮        │
│      ┊   scan frame ┊        │  ← rounded rect + corner brackets
│      ╰──────────────╯        │
│  Point at the barcode on     │
│  the back cover or spine     │
│                              │
│  ── result sheet (MBS) ──    │
│  ┌────────────────────────┐  │
│  │ ┌────┐ Introduction to │  │
│  │ │cov │ Algorithms      │  │
│  │ └────┘ Cormen et al.   │  │
│  │        ISBN 978-0-262… │  │
│  │ [   Add to shelf   ]   │  │
│  │ Enter details manually │  │
│  └────────────────────────┘  │
└──────────────────────────────┘
```

### S3 — Book detail

**Purpose:** the full record of one book; the place to change status, take notes, edit, delete, or retry a failed lookup.
**Layout:** `TopAppBar` (back, title "Book", actions **Edit** ✎ / **Delete** 🗑) → horizontal block: cover (fixed ~120 dp wide) + title/headline metadata → metadata list (year · publisher · pages · ISBN) → **Status** segmented control → **Notes** outlined `TextField` (multi-line) → conditional **Retry lookup** button when `isPlaceholder`.
**Key components:** `AsyncImage` cover with placeholder, `SegmentedButton` (To Read / Reading / Read), outlined text field with save-on-focus-loss + explicit "Save note" is *not* needed (autosave on change, debounced), `AlertDialog` for delete.
**States:** loading (book id not yet loaded — skeleton), not-found (bad id → pop with snackbar), placeholder record (amber banner "We couldn't find this book online" + **Retry lookup**), success (everything above).

```
┌──────────────────────────────┐
│ ←  Book              ✎   🗑  │
├──────────────────────────────┤
│ ┌────────┐  Introduction to  │
│ │        │  Algorithms       │
│ │ cover  │  Cormen, Leiserson│
│ │ (120dp)│  Rivest, Stein    │
│ └────────┘  1990 · MIT Press │
│             1292 pages       │
│             ISBN 978-0-262-… │
├──────────────────────────────┤
│ Status      [To Read|Reading │
│              |Read]          │  ← SegmentedButton
├──────────────────────────────┤
│ Notes                        │
│ ╭──────────────────────────╮ │
│ │ Started ch. 12…          │ │
│ ╰──────────────────────────╯ │
│                              │
│ (when placeholder:)          │
│ ⚠ Not found online  [Retry]  │
└──────────────────────────────┘
```

### S4 — Add / Edit book

**Purpose:** one form serving both manual entry and the post-lookup confirmation/edit step.
**Layout:** `TopAppBar` (back, "Add book" / "Edit book", **Save** action enabled when valid) → scrollable `Column` of outlined `TextField`s: **Title\***, **Author(s)**, **ISBN** with trailing **Fetch metadata** button (visible only when ISBN is non-blank and not yet confirmed), **Publisher**, **Year**, **Pages**, **Status** segmented control, **Notes**. Cover row at top shows current/derived cover or a placeholder tile.
**Key components:** `TextField` with per-field validation messages, `FilledTonalButton` "Fetch metadata" with inline `CircularProgressIndicator`, snackbar for lookup errors.
**States:**
- *Add mode, fresh:* empty form; "Fetch metadata" hidden until ISBN typed.
- *Lookup-confirmed:* fields filled from API; banner "Details from Open Library — tap any field to edit"; user edits preserved on save (form is the only writer).
- *Lookup running:* Fetch button shows spinner; fields locked briefly.
- *Validation error:* e.g., "Enter a title" under Title; "This doesn't look like a valid ISBN" under ISBN (soft warning, still savable).
- *Edit mode:* pre-filled; ISBN field read-only if it came from a scan (tap-to-edit still allowed — keep it editable but show source hint).

```
┌──────────────────────────────┐
│ ←  Add book           Save   │
├──────────────────────────────┤
│ Details from Open Library    │  ← info banner (confirmed mode)
│ ┌────┐  Introduction to      │
│ │cov │  Algorithms           │
│ └────┘  Cormen, Leiserson,   │
│         Rivest, Stein        │
│ ISBN  [9780262033848]  ⟳     │
│ Publisher [The MIT Press]    │
│ Year [1990]    Pages [1292]  │
│ Status   [To Read|Reading|…] │
│ Notes  ╭──────────────────╮  │
│        ╰──────────────────╯  │
└──────────────────────────────┘
```

---

## 4. Visual design direction

**Feel:** a well-worn private library — warm paper, leather, aged wood, a touch of brass and forest green. Warm neutrals everywhere; never pure gray. Light theme = daylight reading room; dark theme = evening library (warm dark browns, not blue-grays).

### 4.1 Color system

Seed: **#7C5E43** (aged leather). Tertiary: olive/forest green (status, positive accents). Error: standard M3 red. Values below are representative M3 tonal outputs — regenerate with Material Theme Builder from the seed if desired, but keep the hue families (brown primary, olive tertiary, warm neutrals).

| Role | Light | Dark | Used for |
|---|---|---|---|
| `primary` | `#7C5E43` | `#EFC9A6` | FAB, primary buttons, active states |
| `onPrimary` | `#FFFFFF` | `#442B11` | |
| `primaryContainer` | `#FFDCBE` | `#5E462C` | Selected chip bg, highlighted banner |
| `onPrimaryContainer` | `#2C1A04` | `#FFDCBE` | |
| `secondary` | `#6E5D4B` | `#DBC5AE` | Secondary actions, icons |
| `secondaryContainer` | `#F8DFC6` | `#544532` | Filter chip selected bg |
| `tertiary` | `#4E6635` | `#B5CF8C` | "Read" status, success accents |
| `tertiaryContainer` | `#D0EBA8` | `#374E1F` | |
| `background` / `surface` | `#FFF8F2` | `#19130D` | Warm paper / evening brown |
| `surfaceVariant` | `#EDDFD1` | `#4D4639` | Card borders, placeholders |
| `onSurface` | `#221B13` | `#EDE1D7` | Body text |
| `onSurfaceVariant` | `#4E4639` | `#D0C5B4` | Secondary text, hints |
| `outline` | `#807567` | `#999080` | Outlines, dividers |
| `error` | `#BA1A1A` | `#FFB4AB` | Delete, validation |

**Status colors** (derived, not M3 roles): To Read = `onSurfaceVariant` (neutral), Reading = `primary`, Read = `tertiary`. Used for the shelf dot and detail segmented control selection tint.

### 4.2 Typography

System font stack (Roboto) for v1 — no bundled fonts. A serif display face for book titles is a deliberate v1.1 candidate.

| Style | Size / Weight / Line height | Used for |
|---|---|---|
| `headlineMedium` | 28 sp / 400 / 36 | Shelf top bar title, detail title |
| `titleLarge` | 22 sp / 400 / 28 | Add/Edit screen title |
| `titleMedium` | 16 sp / 500 / 24 | Book card titles (max 2 lines) |
| `bodyLarge` | 16 sp / 400 / 24 | Notes field, body copy |
| `bodyMedium` | 14 sp / 400 / 20 | Author lines, metadata rows |
| `labelLarge` | 14 sp / 500 / 20 | Buttons, chips |
| `labelSmall` | 11 sp / 500 / 16 | Status labels under cards |

### 4.3 Spacing, shape, elevation

- **Spacing:** 4 dp base grid. Tokens: `xs=4, sm=8, md=12, lg=16, xl=24, xxl=32`. Screen content padding `lg` (16); grid item spacing `sm` (8).
- **Corners:** book cards & cover images **12 dp**; buttons/chips M3 defaults (fully rounded); dialogs **28 dp**; bottom sheet top corners **28 dp**; scan-frame overlay **16 dp** with 3 dp bracket strokes.
- **Elevation:** tonal-first. Shelf background `surface`; cards `surfaceContainer` with 1 dp `outlineVariant` border — no drop shadows except the FAB and result sheet (M3 level 1/2).
- **Covers:** fixed **2:3 aspect ratio**, `ContentScale.Crop`, placeholder = `surfaceVariant` tile with a centered `Icons.Outlined.AutoStories` glyph tinted `onSurfaceVariant`.

### 4.4 Component inventory

| Screen / area | Material 3 component |
|---|---|
| Shelf top bar | `TopAppBar`, `IconButton` (search, more), `DropdownMenu` (sort) |
| Shelf search | `SearchBar` (docked, expands into app bar) |
| Status filter | `FilterChip` row (`SingleChoiceSelection`) |
| Book cards | `Card` + `AsyncImage` + `Text` + status `Box` dot |
| Scan entry | `FloatingActionButton` (extended on ≥600 dp width) |
| Scan result | `ModalBottomSheet` (`rememberModalBottomSheetState`) |
| Scanner controls | `IconButton`, custom `Canvas` overlay |
| Permission state | `AlertDialog` (rationale) + placeholder `Column` |
| Detail status | `SegmentedButton` |
| Detail notes | `OutlinedTextField` (multiline) |
| Add/Edit fields | `OutlinedTextField`s, `FilledTonalButton` (Fetch metadata) |
| Delete confirm | `AlertDialog` |
| Feedback | `SnackbarHost` + `Scaffold` (added / updated / undo / errors) |
| Empty/loading | custom `Column` states, skeleton `Box`s with `surfaceVariant` |

---

## 5. Data model

### 5.1 Room entity: `BookEntity`

Table name `books`, database `bookshelf.db`, **version 1**, `exportSchema = true`.

| Column | Type | Nullable | Default | Notes |
|---|---|---|---|---|
| `id` | `Long` | no | autoGenerate | PK |
| `title` | `String` | no | — | Required. Placeholder books get `"Unknown book"` |
| `authors` | `String` | yes | `null` | Display string, authors joined `", "`. OL "Last, First" normalized to "First Last" (§8.3) |
| `isbn` | `String` | yes | `null` | Normalized **ISBN-13, digits only** (no hyphens). `null` for manual books without ISBN |
| `coverId` | `Long` | yes | `null` | Open Library cover id (`cover_i`); UI derives the URL (§8.4) |
| `publisher` | `String` | yes | `null` | First publisher name |
| `year` | `Int` | yes | `null` | First publish year (from `first_publish_year` / `publish_date`) |
| `pages` | `Int` | yes | `null` | |
| `status` | `String` (enum) | no | `'TO_READ'` | `ReadingStatus` via `TypeConverter` |
| `notes` | `String` | yes | `null` | User notes |
| `isPlaceholder` | `Boolean` | no | `false` | `true` when created from a failed/unfound lookup |
| `addedAt` | `Long` | no | `System.currentTimeMillis()` | Epoch millis; default sort key |
| `updatedAt` | `Long` | no | `System.currentTimeMillis()` | Bumped on every update |

**Indices:**

| Index | Columns | Why |
|---|---|---|
| `index_books_isbn` (**unique**) | `isbn` | One shelf entry per ISBN. SQLite treats `NULL` as distinct, so unlimited ISBN-less books are fine |
| `index_books_status` | `status` | Filter queries |
| `index_books_addedAt` | `addedAt` | Default sort |

Title/author search uses `LIKE` across a handful of columns — fine at personal-library scale; no FTS in v1.

### 5.2 Enums & value objects

| Type | Kind | Values / shape |
|---|---|---|
| `ReadingStatus` | enum | `TO_READ`, `READING`, `READ` |
| `SortOption` | enum | `RECENTLY_ADDED`, `TITLE`, `AUTHOR` |
| `Isbn` | value object (sealed) | `Isbn13(String digits)` / `Isbn10(String digits)` with `validate()`, `toIsbn13()`, `formatted` (hyphenated display). Pure-Kotlin, unit-testable |
| `BarcodeHit` | data class | `rawValue: String`, `format: Barcode.Format`, `kind: BookKind` |
| `BookKind` | enum | `ISBN`, `OTHER` |
| `LookupOutcome` | sealed interface | `Found(OpenLibraryBook)`, `NotFound`, `Failed(cause)` |
| `OpenLibraryBook` | data class | API-mapped DTO for the domain: `title, authors: List<String>, isbn, coverId, publisher, year, pages` |

**Why `ReadingStatus` earns its place:** it's the second job ("track what I'm reading") and costs almost nothing — one enum column, one `SegmentedButton`, three chips. It also makes the shelf feel alive without ratings, reviews, or sync. Ratings are deliberately **out** (v1.1 candidate).

**Deliberately absent in v1:** shelf/position hierarchy (a book lives on exactly one shelf: the whole shelf), reading progress, multiple copies of the same ISBN (see §9), tags/custom shelves.

---

## 6. Architecture

### 6.1 File tree

```
app/src/main/java/com/bookshelf/
├── BookshelfApp.kt              # Application; owns AppContainer
├── MainActivity.kt              # enableEdgeToEdge + setContent { BookshelfTheme { BookshelfNavHost() } }
├── di/
│   └── AppContainer.kt          # Service locator: db, dao, api, repository, viewModelFactory helpers
├── data/
│   ├── local/
│   │   ├── BookshelfDatabase.kt
│   │   ├── BookDao.kt
│   │   └── BookEntity.kt        # + ReadingStatus TypeConverter lives here or in Converters.kt
│   ├── remote/
│   │   ├── OpenLibraryApi.kt    # Retrofit interface
│   │   ├── dto/                 # SearchResponse, SearchDoc, EditionRecord (Gson models)
│   │   └── Network.kt           # OkHttp client builder (timeouts, User-Agent)
│   └── BookRepository.kt        # Interface + Impl: merge local + remote, all writes go here
├── domain/
│   ├── model/                   # Book (domain model), ReadingStatus, SortOption
│   └── isbn/Isbn.kt             # validation, normalization, ISBN-10→13
├── scanner/
│   ├── BarcodeAnalyzer.kt       # ImageAnalysis.Analyzer + debounce + ISBN classification
│   └── ScanFormats.kt           # enabled ML Kit format list (single source of truth)
├── ui/
│   ├── theme/                   # Color.kt, Theme.kt, Type.kt, Shape.kt, Dimens.kt
│   ├── navigation/
│   │   ├── Routes.kt            # route strings + arg builders/parsers
│   │   └── BookshelfNavHost.kt
│   ├── shelf/                   # ShelfScreen.kt, ShelfViewModel.kt, ShelfUiState.kt
│   ├── scanner/                 # ScannerScreen.kt, ScannerViewModel.kt, ScannerUiState.kt
│   ├── detail/                  # BookDetailScreen.kt, BookDetailViewModel.kt
│   ├── addedit/                 # AddEditScreen.kt, AddEditViewModel.kt, BookFormUiState.kt
│   └── components/              # BookCoverImage, BookCard, StatusDot, EmptyState, ConfirmDialog, ScannedCodeSheet
└── util/                        # small helpers (e.g., authorNameFlip, debounce) — no framework deps
```

### 6.2 Layers & responsibilities

| Layer | Contents | Rules |
|---|---|---|
| **UI** | Compose screens + ViewModels (`StateFlow<UiState>`), one per screen | ViewModels never touch Retrofit/Room directly; only `BookRepository`. No Android framework types in `UiState` |
| **Domain** | `Isbn`, `ReadingStatus`, `OpenLibraryBook` | Pure Kotlin, no Android imports; unit-testable |
| **Data** | `BookRepository` (interface + impl), Room DAO, Retrofit API, mapping functions | Only layer that knows both Room entities and API DTOs; all DB writes and all network calls live here |
| **DI** | `AppContainer` built in `BookshelfApp.onCreate()` | Screens get it via `LocalContext.current.applicationContext as BookshelfApp` → `container`; ViewModels via `viewModel { ... }` factory lambdas capturing the container |

### 6.3 MVVM + unidirectional data flow

```
User event ──► ViewModel method ──► Repository ──► Room / OpenLibraryApi
                                        │
Room Flow<List<BookEntity>> ◄───────────┘ (Room emits on every write)
        │
        ▼
ShelfViewModel: combine(dbFlow, queryState, sortState) ──► StateFlow<ShelfUiState>
        │
        ▼
Compose recomposition (Shelf grid)
```

- **Single source of truth:** Room. Every screen that shows books observes DAO flows; writes only happen through the repository, so all views update automatically.
- **State holders:** each ViewModel exposes exactly one `StateFlow<XUiState>`; the screen renders it and sends events back via lambdas/method calls (`onScanFabClick()`, `onStatusChange(...)`, …).
- **Scan → shelf flow, end to end:**
  1. `BarcodeAnalyzer` (CameraX background thread) emits decoded values into a `MutableSharedFlow<BarcodeHit>` (replay 0, extraBufferCapacity 1).
  2. `ScannerScreen` collects via `LaunchedEffect` → `scannerViewModel.onBarcode(hit)`.
  3. VM validates ISBN (domain `Isbn`), calls `repository.lookupIsbn(isbn)`; emits `ScannerUiState.ResultSheet(Found(...))` or `.NotABook(raw)`.
  4. Sheet's **Add to shelf** → `scannerViewModel.confirmAdd()` → `repository.add(mappedBook)` → Room insert.
  5. Nav pops the scanner; `ShelfViewModel`'s DAO flow already delivered the new row → grid updates. No manual refresh, no event bus.
- **Detail & edit** load by `bookId` nav arg through the same repository; the detail screen observes `repository.observeBook(id): Flow<Book?>` so an edit elsewhere refreshes it.

### 6.4 Navigation graph

String routes (keeps the existing dependency set; no kotlinx-serialization needed).

| Route | Args | Destination |
|---|---|---|
| `shelf` | — | ShelfScreen (start destination) |
| `scanner` | — | ScannerScreen |
| `book/{bookId}` | `bookId: Long` | BookDetailScreen |
| `add` | — (optional prefills passed via a lightweight in-memory `AddPrefill` object held by the nav graph, e.g. scanned ISBN) | AddEditScreen (add mode) |
| `edit/{bookId}` | `bookId: Long` | AddEditScreen (edit mode) |

Transitions: Shelf→Scanner slide-up; everything else standard fade/slide; `popUpTo(shelf)` where appropriate.

### 6.5 Error handling & offline behavior

| Situation | Behavior |
|---|---|
| Open Library unreachable / timeout / 5xx / 429 | Scanner still latches the ISBN. `LookupOutcome.Failed` → sheet shows "Couldn't reach Open Library" with **Save anyway** (placeholder book, `isPlaceholder = true`) and **Scan again**. Retry later from detail (F7) |
| ISBN unknown to Open Library (`numFound = 0`, HTTP 404) | `LookupOutcome.NotFound` → same "Save anyway" path; book kept as placeholder with ISBN so a re-lookup can succeed later (OL catalog grows) |
| Offline entirely | Shelf/detail/edit/notes all work (local DB). Lookups fail fast (OkHttp 10 s connect timeout) → same placeholder path. No connectivity permission needed — just catch `IOException` |
| Room write failure | Snackbar "Couldn't save"; never silently drop user input (keep form state in the VM) |
| Camera/permission failures | Dedicated scanner states (§3 S2), never crash |
| All network errors | Mapped to `LookupOutcome` inside the repository; UI never sees Retrofit exceptions |

Retry policy in `Network.kt`: OkHttp `retryOnConnectionFailure(true)`, plus one manual retry with 1 s backoff for 429/5xx on lookups (repository-level, so the UI sees a single outcome). 429 response body is logged and shown as "Open Library is busy — try again in a minute".

---

## 7. Barcode scanning design

### 7.1 CameraX + ML Kit setup

- **Binding:** in `ScannerScreen`'s `DisposableEffect`/`AndroidViewProducer`, get `ProcessCameraProvider`, build a `Preview` + one `ImageAnalysis`, bind both with `previewView.lifecycleOwner`/activity. Unbind on dispose.
- **Preview:** back lens only (`CameraSelector.DEFAULT_BACK_CAMERA`), `PreviewView` with `FILL_CENTER`.
- **ImageAnalysis:** `ResolutionSelector` targeting **1280×720**, `STRATEGY_KEEP_ONLY_LATEST` (dropped frames are fine — we want the newest view of the barcode), `setTargetRotation(display.rotation)`.
- **Analyzer:** `BarcodeAnalyzer : ImageAnalysis.Analyzer` holding an `InputImage`-based `Scanner` (ML Kit bundled model — no Play Services download needed). In `analyze(image)`:
  1. Build `InputImage.fromMediaImage(proxy.toInputImage(), imageInfo.rotationDegrees)`.
  2. Guard with the debounce rules below; call `scanner.process(image)`; on success hand the hit to the `SharedFlow` and close the image; on failure just close it (no user-visible error — scanning continues).
- **Torch:** `preview.torchEnableTorch()` / `disableTorch()` via the bound `Camera` use case; button only shown when `cameraInfo.hasFlashUnit()`.

### 7.2 Enabled barcode formats

| Format | Enable? | Why |
|---|---|---|
| `EAN_13` | ✅ | ISBN-13 back-cover barcodes (the common case) |
| `EAN_8` | ✅ | Rare small-format books; cheap to include |
| `UPC_A` | ✅ | Some US books/editions carry UPC instead of EAN |
| `UPC_E` | ✅ | Legacy compressed UPC on older US books |
| `CODE_128` | ✅ | Many library/inventory spine labels |
| `CODE_39` | ✅ | Older library spine labels |
| `QR_CODE`, `DATA_MATRIX`, `PDF_417`, `AZTEC` | ❌ | Not book barcodes; including them adds mis-scans (menus, stickers). Explicit non-goal (§9) |

Single source of truth: `scanner/ScanFormats.kt` returns the `IntArray` for `BarcodeScannerOptions.Builder().setBarcodeFormats(...)`.

### 7.3 Debounce & duplicate suppression

1. **Latch on hit:** once a value is accepted, set `analyzerEnabled = false` until the sheet is dismissed or the user taps "Scan again" (re-enables). This prevents a burst of identical frames producing a stack of sheets.
2. **Time window:** ignore any value identical to the last accepted one within **2 500 ms** (guards rapid re-scans of the same barcode across sessions).
3. **Different values:** if a *different* code is decoded while the sheet is open, ignore it (latch still down) — the user consciously re-scans.
4. Processing runs on the analyzer's background executor; only the `SharedFlow` emit touches the main thread.

### 7.4 Is it a book ISBN?

`BarcodeHit.kind` classification, in order:

1. **13 digits + starts with `978`/`979`** (Bookland prefix) → `ISBN`. Validate the mod-10 check digit; on mismatch *still attempt the lookup* (a misread check digit shouldn't block a real book) but treat it as best-effort.
2. **10 characters matching `ISBN-10`** (`\d{9}[\dXx]`) with a valid mod-11 check → `ISBN`; convert to ISBN-13 via `Isbn.toIsbn13()` (prefix `978`, recompute check digit) before lookup and storage.
3. Anything else (short codes, non-Bookland EANs, Code 39/128 library labels, QR remnants) → `OTHER` → "Not a book barcode" sheet (F8).

### 7.5 Orientation & user guidance

- Hint text under the frame: **"Align the barcode inside the frame — try the back cover first, or a spine label."**
- Back covers: EAN-13 sits in a white box, usually bottom-right; tell users to hold the book flat and let the frame do the work.
- Spines: narrow and often curved — CODE_39/128 labels are common; those land in the `OTHER` path where the user can type the printed ISBN manually (spines usually also print the ISBN digits).
- Frame occupies the middle of the preview (not the full screen) so partial barcodes at the edges still decode.

---

## 8. Open Library integration

### 8.1 Endpoints

Base URL: `https://openlibrary.org/` (no API key). OkHttp client sends `User-Agent: Bookshelf/1.0.0 (Android)` per Open Library's etiquette guidelines.

| # | Endpoint | Role |
|---|---|---|
| 1 | `GET /search.json?q=isbn:{isbn}&fields=key,title,author_name,cover_i,first_publish_year,publisher,number_of_pages_median` | **Primary.** One request returns everything the Book entity needs |
| 2 | `GET /isbn/{isbn}.json` | **Fallback** when search returns `numFound = 0` or errors; richer edition record |

Both were verified live (Dec 2026). Representative primary response:

```json
{ "numFound": 1, "docs": [ {
    "key": "/works/OL4781294W",
    "title": "Introduction to Algorithms",
    "author_name": ["Thomas H. Cormen", "Charles E. Leiserson", "Ronald L. Rivest", "Clifford Stein"],
    "cover_i": 2341462,
    "first_publish_year": 1990,
    "publisher": ["The MIT Press", "McGraw-Hill", "..."],
    "number_of_pages_median": 1292
} ] }
```

Fallback `/isbn/{isbn}.json` highlights: `title`, `publishers: [String]`, `publish_date: "2009"` (string — extract a 4-digit year), `covers: [Long]` (ids), `contributions: ["Cormen, Thomas H."]` **or** `authors: [{key}]` (needs a second `/authors/{key}.json` call — cap at 3 authors, fetch in parallel), `number_of_pages`, `subjects: [String]`, `edition_name`. Note `description` may be a plain string *or* `{"type":"/type/text","value":…}` — handle both (we don't store description in v1, but keep the DTO tolerant).

### 8.2 Lookup algorithm (repository)

1. Normalize input to ISBN-13 digits (`Isbn.toIsbn13()` when input is ISBN-10).
2. Call endpoint 1 with the normalized ISBN.
3. `docs[0]` present → `Found`. Otherwise call endpoint 2 with the normalized ISBN; map its fields → `Found`. 404/403 on both → `NotFound`. IOException/timeout/5xx/429 → `Failed`.
4. Optional micro-cache: in-memory LRU (last 20 ISBNs → `LookupOutcome`) so re-scanning a book during one session doesn't re-hit the API. (Open Library asks for ≤1 req/s; a human scanning books is far below that, but the cache is ~10 lines.)

### 8.3 Field mapping

| Book column | Primary (search.json) | Fallback (isbn.json) | Transform |
|---|---|---|---|
| `title` | `docs[0].title` | `title` | trim |
| `authors` | `author_name` joined `", "` | `contributions` joined, else fetch up to 3 `authors[].key` | Flip `"Last, First"` → `"First Last"` when the segment contains `", "` and doesn't end in a suffix like `Jr.`/`III` (`util/authorNameFlip`) |
| `isbn` | normalized ISBN-13 (input) | same | store digits-only |
| `coverId` | `cover_i` | `covers[0]` | nullable |
| `publisher` | `publisher[0]` | `publishers[0]` | strip trailing noise (e.g. `"Brand: …"` entries — take the first *clean* name) |
| `year` | `first_publish_year` | 4-digit year from `publish_date` (regex `\b(1[89]\d{2}|20\d{2})\b`) | nullable |
| `pages` | `number_of_pages_median` | `number_of_pages` | nullable, >0 |
| `subjects`/`edition_name` | — | *(not stored in v1; available in DTO for future)* | |

`status` is always `TO_READ` on insert (user changes it later); `isPlaceholder = false` on `Found`, `true` on `NotFound`/`Failed` saves.

### 8.4 Cover image strategy

- **Stored:** only `coverId` (the raw OL id). URLs are derived at render time — keeps the DB clean and lets us change sizes without migration.
- **Derivation:**
  - Grid/thumbnail: `https://covers.openlibrary.org/b/id/{coverId}-S.jpg` (small)
  - Detail/form: `…-M.jpg` (medium)
  - No `coverId` but ISBN known: try `https://covers.openlibrary.org/b/isbn/{isbn}-M.jpg` once (some ISBNs resolve even without a catalog cover).
- **Coil:** `AsyncImage` with `Crossfade`, placeholder = surfaceVariant tile + book glyph, error = same tile (a 404 on covers is normal, never an error state). Coil's disk cache handles repeat loads; no manual image downloading.

### 8.5 Failure & rate-limit handling

| Case | Handling |
|---|---|
| Timeout (connect 10 s, read 15 s) | `Failed` → placeholder path + retry affordance |
| HTTP 429 | One automatic retry after 1 s; if still 429 → `Failed("Open Library is busy")` |
| HTTP 5xx | Same single-retry path |
| 404 / `numFound=0` | `NotFound` (not an error — the book may simply not be cataloged) |
| Malformed JSON | Gson tolerant DTOs (all optional); mapping failure → `Failed` |
| Offline | `UnknownHostException`/`IOException` → `Failed`, fail-fast |

---

## 9. Edge cases & non-goals

### 9.1 Edge cases

| Edge case | Handling |
|---|---|
| **Duplicate ISBN scanned** | Unique index on `isbn` + pre-check (`dao.findByIsbn`) before insert. If it exists: result sheet becomes "Already on your shelf" with **View book** → detail. No "keep both" in v1 (multi-copy is a non-goal) |
| **No cover anywhere** | `coverId = null`; derived ISBN-cover attempt fails → permanent placeholder tile. Never blocks saving |
| **ISBN-10 vs ISBN-13** | Both accepted at scan and manual entry; normalized to ISBN-13 digits for storage and lookup; ISBN-10 must pass mod-11 checksum or it's treated as `OTHER` |
| **Bad check digit on a Bookland EAN** | Prefix+length pass ⇒ lookup attempted anyway (misread-tolerant); a hit confirms it was real |
| **Offline** | Everything local works; lookups → placeholder; retry from detail when back online |
| **Camera permission denied** | Scanner placeholder state + rationale dialog + settings shortcut; manual add always available |
| **Camera unavailable / in use** | Placeholder "Camera unavailable" + retry + manual-add escape hatch |
| **Non-ISBN barcode (library spine label)** | `OTHER` sheet (F8): raw value shown; manual entry offered with the raw code pre-filled into notes |
| **Lookup finds nothing** | Placeholder book with ISBN; F7 retry flow |
| **User edits API-provided fields** | Form state is the single writer on save; API values only pre-fill. Retry-lookup merges carefully: user-entered non-empty fields win over API values |
| **Long titles / many authors** | 2-line ellipsis on cards; full text on detail; authors wrap naturally |
| **Deleted book still observed** | Detail observes `Flow<Book?>`; null ⇒ pop to shelf with snackbar |
| **Undo after delete** | Deleted entity held in VM memory for the session; Undo re-inserts with the same `id` (autoGenerate allows explicit id on insert) |
| **Two devices / reinstall** | Out of scope — local-only DB (see non-goals) |

### 9.2 Non-goals for v1 (explicitly out of scope)

- **No cloud sync, accounts, or multi-device** — everything is local SQLite.
- **No import/export** (Goodreads CSV, library export) — v1.1 candidate.
- **No ratings, reviews, or social features.**
- **No ebook/reading features** — no EPUB, no progress tracking, no timer.
- **No QR / menu / product barcode handling** (formats disabled); no barcode *generation*.
- **No multi-copy handling** for the same ISBN.
- **No MARC / library-system integration** despite spine-barcode support (spine codes that aren't ISBNs just route to manual entry).
- **No tablet-specific layout** (phone-first; grid adapts but no specialized panes), **no localization** beyond default English strings, **no widgets**, **no notifications**.
- **No OCR / title-page scanning** — barcode only.

---

## 10. Implementation order

Each step ends in a runnable, testable app.

| # | Step | Deliverable / verification |
|---|---|---|
| 1 | **Theme + nav scaffold** | `Color.kt`/`Type.kt`/`Dimens.kt` per §4; `Routes.kt` + `BookshelfNavHost` with placeholder Shelf screen; edge-to-edge + dynamic-color toggle off (§4 palette is the brand). *Verify: app runs, dark mode flips warm palette.* |
| 2 | **Data layer** | `BookEntity` + DAO (CRUD, flows, `findByIsbn`, status filter, search `LIKE`) + `BookshelfDatabase` (v1, schema export) + domain `Book`/`ReadingStatus` + `AppContainer` wiring. Unit-test DAO with in-memory Room. *Verify: insert/query/delete tests green; schema JSON committed.* |
| 3 | **Shelf screen (local only)** | Grid, sort menu, filter chips, search bar, empty state, FAB (routes to scanner placeholder). Seed a debug-only sample list behind a build flag for visual checks. *Verify: grid/sort/filter/search against seeded + inserted rows.* |
| 4 | **Add/Edit + Detail** | Form with validation, save/pop; detail screen with status control, notes autosave, delete + confirm + undo. *Verify: full CRUD loop through the UI.* |
| 5 | **Open Library client** | `Network.kt`, `OpenLibraryApi`, DTOs, `BookRepository.lookupIsbn` with fallback + cache + retry policy; `Isbn` value object with unit tests (check digits, 10→13, Bookland). *Verify: unit tests; a debug button that looks up a hardcoded ISBN and prints the mapping.* |
| 6 | **Lookup into the UI** | "Fetch metadata" in Add/Edit; placeholder-save path on `NotFound`/`Failed`; F7 retry from detail. *Verify: airplane-mode and real-ISBN paths both behave.* |
| 7 | **Scanner** | `ScanFormats`, `BarcodeAnalyzer` (debounce/latch), permission flow, CameraX binding, overlay frame, torch, result sheet (found / already-on-shelf / not-a-book), confirm-add wiring. *Verify on a real device: physical book back cover, spine label, non-book code; duplicate scan of the same ISBN.* |
| 8 | **Polish & hardening** | Empty/loading/error states everywhere, snackbars, Coil cover pipeline (S/M sizes + ISBN fallback), edge cases from §9.1 walk-through, R8 release build check (`isMinifyEnabled` is on — verify Gson models keep their names via `@Keep`/proguard rules). |

**Suggested manual test checklist (end of step 8):** scan a known ISBN → confirm → shelf; scan same ISBN → duplicate dialog; scan a library spine label → OTHER sheet; offline scan → placeholder → retry online → metadata fills; manual add with ISBN-10 → normalized to 13; delete → undo; search "tolst" finds *Anna Karenina* by author; dark-mode pass on every screen.

---

*End of design. Next action: implement step 1.*
