# Bookshelf — Low-Vision & Accessibility Redesign Specification

> **Target Audience:** Users with low vision, reduced contrast sensitivity, age-related vision loss (presbyopia, macular degeneration, cataracts), and difficulty perceiving or tapping small UI controls.  
> **Platform:** Android Jetpack Compose (Material 3)  
> **Standard:** WCAG 2.1 **Level AAA** (≥ 7:1 contrast for normal text, ≥ 4.5:1 for large text & UI components) + Android Accessibility Guidelines (enhanced to **56–64 dp** minimum touch targets).

---

## 1. Core Accessibility Principles

1. **Zero Tiny Icon-Only Buttons:** Every interactive action has a **minimum height of 56 dp** (64 dp for primary CTAs and in Large Print Mode) and pairs a **bold 24–28 dp icon with a clear, high-contrast text label** (≥ 18 sp).
2. **WCAG AAA Warm-Library Contrast (7:1+):** Preserve Bookshelf's cozy library wall and wooden shelf identity while replacing muted sage/coral-on-dark combinations with high-luminance cream/white on deep charcoal-pine (Dark High-Contrast) and pure ink on warm parchment (Light High-Contrast).
3. **Never Rely on Color Alone:** Selected states always combine **3–4 dp high-contrast borders**, a **leading checkmark (`Icons.Filled.Check`)** or **thick 4 dp underline**, and **Bold weight**. Destructive actions use a warning icon + border + confirmation step.
4. **Effortless Typography:** Default body text starts at **18 sp** (`FontWeight.Medium`), headers at **28–36 sp**, and button labels at **18–20 sp Bold**. Avoid thin italics for body/metadata; use clean sans-serif for UI/metadata and bold serif only for large display titles.
5. **Two-Tier Accessibility:**
   - **Default Mode (Accessible by Design):** Immediately comfortable for low-vision users (56 dp buttons, 18 sp body, 7:1+ contrast).
   - **Large Print / Low-Vision Mode** (toggleable in *Room Settings*): Scales typography by **1.25×**, increases buttons to **64 dp+**, switches the Home Shelf to **Large Cover Cards** (or extra-wide readable spines with horizontal title labels), and enforces solid opaque surfaces with **4 dp** borders.

---

## 2. Design Tokens (Implementation-Ready Compose Values)

### 2.1 High-Contrast Color Palettes (WCAG AAA)

Create a centralized `AccessiblePalette` in `com.bookshelf.ui.theme.HomeColors.kt` (or `AccessibleTheme.kt`) that adapts cleanly to `WallTheme.isLight`.

#### Dark High-Contrast Palette (Default — Deep Library Pine)

| Token | Hex | Role | Contrast vs. Surface |
|---|---|---|---|
| `DarkWallTop` | `#1E241C` | Wall gradient top | — |
| `DarkWallMid` | `#171C15` | Wall gradient middle | — |
| `DarkWallBottom` | `#0F130E` | Wall gradient bottom | — |
| `DarkCardSurface` | `#1C211A` | Opaque cards, dialogs, input fill | — |
| `DarkCardBorder` | `#8C9A84` | 2 dp default card/input border | 5.6:1 (UI) |
| `DarkTextPrimary` | `#FFFFFF` | Titles, primary labels, inputs | **16.2:1 (AAA)** |
| `DarkTextSecondary` | `#E6E2D5` | Subtitles, metadata, helper text | **12.8:1 (AAA)** |
| `DarkPrimaryBtnBg` | `#FFF6E0` | Primary CTA fill (warm cream) | **15.0:1** vs wall |
| `DarkPrimaryBtnFg` | `#141410` | Primary CTA text & icon | **16.9:1 (AAA)** |
| `DarkSecondaryBtnBg` | `#2B3328` | Secondary CTA fill | — |
| `DarkSecondaryBtnFg` | `#FFFFFF` | Secondary CTA text & icon | **13.4:1 (AAA)** |
| `DarkAccent` | `#FF8A65` | Active underline, focus ring, progress bar | **7.4:1 (AAA)** vs `#1C211A` |
| `DarkAccentBtnBg` | `#FFB84D` | High-vis active chip / play button | **10.1:1** vs wall |
| `DarkAccentBtnFg` | `#141410` | Text/icon on `DarkAccentBtnBg` | **11.1:1 (AAA)** |
| `DarkDangerBg` | `#5C1616` | Destructive button fill | — |
| `DarkDangerFg` | `#FFD6D6` | Destructive button text & icon | **10.8:1 (AAA)** |
| `DarkDangerBorder` | `#FF8A8A` | 3 dp destructive border | 7.2:1 |

#### Light High-Contrast Palette (Warm Parchment Wall)

| Token | Hex | Role | Contrast vs. Surface |
|---|---|---|---|
| `LightWallTop` | `#FAF7F0` | Wall gradient top | — |
| `LightWallMid` | `#F4EFE4` | Wall gradient middle | — |
| `LightWallBottom` | `#ECE5D6` | Wall gradient bottom | — |
| `LightCardSurface` | `#FFFFFF` | Opaque cards, dialogs, inputs | — |
| `LightCardBorder` | `#4A453C` | 2 dp default card/input border | 9.2:1 |
| `LightTextPrimary` | `#121210` | Titles, primary labels, inputs | **18.5:1 (AAA)** |
| `LightTextSecondary` | `#2E2B25` | Subtitles, metadata, helper text | **13.7:1 (AAA)** |
| `LightPrimaryBtnBg` | `#1E241C` | Primary CTA fill (deep pine) | **15.1:1** vs wall |
| `LightPrimaryBtnFg` | `#FFFFFF` | Primary CTA text & icon | **16.2:1 (AAA)** |
| `LightSecondaryBtnBg` | `#E8E2D4` | Secondary CTA fill | — |
| `LightSecondaryBtnFg` | `#121210` | Secondary CTA text & icon | **14.3:1 (AAA)** |
| `LightAccent` | `#A82818` | Active underline, focus ring, progress | **7.3:1 (AAA)** vs `#FFFFFF` |
| `LightAccentBtnBg` | `#9E2A1B` | High-vis active chip / play button | **7.8:1 (AAA)** |
| `LightAccentBtnFg` | `#FFFFFF` | Text/icon on `LightAccentBtnBg` | **7.8:1 (AAA)** |
| `LightDangerBg` | `#FDE8E8` | Destructive button fill | — |
| `LightDangerFg` | `#7F1111` | Destructive button text & icon | **8.9:1 (AAA)** |
| `LightDangerBorder` | `#A81C1C` | 3 dp destructive border | 7.4:1 |

#### High-Contrast Book Spine Palette
Replace mixed-luminance `BookColors` with deep, rich cloth-bound tones where `#FFFFFF` text always achieves **≥ 7:1 contrast**:

```kotlin
val AccessibleBookColors = listOf(
    Color(0xFF1F3A52), // Deep Navy (11.5:1 with White)
    Color(0xFF6B1D1D), // Oxblood Red (10.4:1 with White)
    Color(0xFF234232), // Forest Green (11.2:1 with White)
    Color(0xFF3E2A52), // Deep Plum (11.8:1 with White)
    Color(0xFF5C3A18), // Saddle Brown (9.8:1 with White)
    Color(0xFF263840), // Charcoal Slate (11.9:1 with White)
    Color(0xFF4F2B3D), // Burgundy (10.6:1 with White)
    Color(0xFF2F4526), // Moss Olive (10.5:1 with White)
)
```

---

### 2.2 Typography Scale

Use `FontFamily.SansSerif` for all UI controls, metadata, and body copy for maximum legibility; reserve `FontFamily.Serif` for large display headings (≥ 28 sp). Always allow system `fontScale` to apply (`sp` units) and avoid `maxLines = 1` where text can wrap.

| Role | Default Size | Large Print (1.25×) | Weight | Line Height |
|---|---|---|---|---|
| Display Header (`My Shelf`) | `34.sp` | `42.sp` | `Bold` | `40.sp` / `48.sp` |
| Screen Title (`Detail`, `Add`, `Log`) | `28.sp` | `34.sp` | `Bold` | `34.sp` / `40.sp` |
| Section Header | `22.sp` | `26.sp` | `Bold` | `28.sp` / `32.sp` |
| Card / Book Title | `20.sp` | `24.sp` | `Bold` | `26.sp` / `30.sp` |
| Primary Button Label | `18.sp` | `22.sp` | `Bold` | `22.sp` / `26.sp` |
| Body / Metadata | `18.sp` | `22.sp` | `Medium` | `26.sp` / `30.sp` |
| Input Field Text | `20.sp` | `24.sp` | `Medium` | `26.sp` / `30.sp` |
| Input Label / Chip Label | `16.sp` | `20.sp` | `SemiBold` | `20.sp` / `24.sp` |
| Timer Readout (`ReadingScreen`) | `64.sp` | `76.sp` | `Bold` | `72.sp` / `84.sp` |
| Spine Title (`BookSpine`) | `16.sp` | `20.sp` | `Bold` | `18.sp` / `22.sp` |

---

### 2.3 Sizing, Spacing & Border Tokens

```kotlin
object A11yDimens {
    val MinTouchTarget = 56.dp          // Standard minimum button/chip height
    val PrimaryButtonHeight = 64.dp     // Primary CTAs (Add, Save, Finish)
    val LargePrintButtonHeight = 72.dp  // Primary CTAs in Large Print Mode
    val IconSizeStandard = 26.dp        // Icons inside 56–64dp buttons
    val IconSizeLarge = 32.dp           // Icons in Large Print Mode / Play-Pause
    val BorderDefault = 2.dp            // Resting card/input/chip border
    val BorderSelected = 4.dp           // Active/focused/selected border
    val CornerButton = 16.dp            // Clear, unmistakable button silhouette
    val CornerCard = 18.dp
    val ScreenPadding = 20.dp
    val ItemSpacing = 14.dp             // Minimum gap between interactive items
    val SectionSpacing = 24.dp
}
```

---

## 3. Reusable Accessible Components

Create `com.bookshelf.ui.components.AccessibleControls.kt` to replace ad-hoc clickable `Box` / `Icon` patterns across all screens:

1. **`AccessibleButton`:**
   - `heightIn(min = if (largePrint) 72.dp else 60.dp)`
   - Always displays `Icon(size = 26.dp)` + `Spacer(10.dp)` + `Text(fontSize = 18.sp, fontWeight = Bold)`
   - Explicit `2.dp` border (or `3.dp` for danger/secondary) so button edges are unmistakable.
   - `Modifier.semantics { role = Role.Button }`
2. **`AccessibleBackButton`:**
   - Replaces all bare `ArrowBack` icons.
   - `heightIn(min = 56.dp)`, `RoundedCornerShape(16.dp)`, `DarkSecondaryBtnBg` fill, `2.dp` border, displays `[ ← Back ]` with `26.dp` arrow + `18.sp Bold` "Back" text.
3. **`AccessibleChip`:**
   - `heightIn(min = 52.dp)` (56 dp in Large Print).
   - When `selected == true`: filled with `AccentBtnBg`, `3.dp` high-contrast border, leading `Icons.Filled.Check` (20 dp), `FontWeight.Bold`.
   - When `selected == false`: `SecondaryBtnBg`, `2.dp` `CardBorder`, `FontWeight.SemiBold`.
   - `Modifier.semantics { role = Role.RadioButton; this.selected = selected }`
4. **`AccessibleTextField`:**
   - `OutlinedTextField` with `minHeight = 64.dp`, `textStyle = TextStyle(fontSize = 20.sp, fontWeight = Medium)`, opaque `CardSurface` container fill, `2.dp` unfocused border, `3.dp` focused border.
   - Place a persistent, high-contrast **above-field label** (`18.sp Bold`) rather than relying solely on small floating labels.

---

## 4. Screen-by-Screen Redesign Specifications

### 4.1 HomeScreen (`HomeScreen.kt`, `BookSpine.kt`, `BookshelfShelf.kt`)

**Current Problems:**
- Top-right History & Settings icons are `28.dp` icon-only targets.
- Tabs use `TabInactiveText` (`#8F978A`, 2.3:1 contrast) and `18.dp` icons.
- Book spines can be `19.dp` wide with `10.sp` rotated text — nearly impossible to read or tap accurately.
- Bottom "＋ Decor" and "＋ Add to Shelf" pills are small (`16.sp`, ~44 dp height).
- Decoration delete confirmation has bare `15.sp` text links.

**Redesign:**
- **Header:**
  - Title `"My Shelf"` (`34.sp Bold Serif`) + book count (`18.sp Medium`, e.g., `"12 books"`).
  - Below the title, a **2-column action bar** with full-width equal-weight buttons (`56.dp` height, `12.dp` gap):
    - `[ ⏱ Reading Log ]` (`Icons.Outlined.History` + `"Reading Log"`)
    - `[ ⚙ Settings ]` (`Icons.Outlined.Settings` + `"Settings"`)
- **Shelf Tabs (`To read`, `Reading`, `Read`, `Wishlist`, `Favourites`):**
  - Horizontally scrollable row of **pill-shaped `AccessibleChip` tabs** (`56.dp` height, `18.sp Bold`, `24.dp` icon, `12.dp` gap).
  - Selected tab: `AccentBtnBg` fill + `4.dp` `TextPrimary` border + checkmark/filled icon + `4.dp` bottom accent bar.
  - Unselected tabs: opaque `SecondaryBtnBg` + `2.dp` `CardBorder` + `TextPrimary` (13:1+ contrast).
- **Shelves & Books:**
  - **Default Mode:** Increase minimum book spine width from `19.dp` to **`48.dp`** (so every spine meets touch-target width) and spine title font from `10.sp` to **`16.sp Bold`** on `AccessibleBookColors` with a subtle `1.dp` light outline between adjacent books.
  - **Large Print Mode (or "Easy-Read Cards" toggle):** Render each book on the wooden shelf as a **Large Shelf Card** (`fillMaxWidth()`, `minHeight = 96.dp`, opaque `CardSurface`, `2.dp` border) showing:
    - Left: `56.dp × 84.dp` cover thumbnail (or high-contrast colored block).
    - Right: `22.sp Bold` title, `18.sp` author, and a thick `8.dp` progress bar + `"45% • Page 120 of 265"`.
    - Optional `▲` / `▼` (Move Up / Move Down) `56.dp` buttons when reorder mode is active, replacing long-press drag-and-drop.
- **Bottom Action Bar:**
  - Anchored inside a solid, high-contrast bottom bar (`CardSurface` with `2.dp` top border) so buttons never blend into books behind them:
    - Primary button (weight `1.4f`, `64.dp` height): `[ ＋ Add Book ]` (`PrimaryBtnBg` / `PrimaryBtnFg`, `20.sp Bold`).
    - Secondary button (weight `1f`, `64.dp` height): `[ ✦ Decor ]` (`SecondaryBtnBg` / `SecondaryBtnFg`, `18.sp Bold`).
- **Decoration Picker & Delete Confirmation:**
  - Picker chips: `88.dp × 96.dp` cards with `48.dp` art + `16.sp Bold` label + `2.dp` border.
  - Delete confirmation: Full-width banner with `18.sp Bold` `"Remove Plant?"` and two `56.dp` buttons: `[ Cancel ]` and `[ 🗑 Remove ]` (`DangerBg`/`DangerFg`).

---

### 4.2 BookPreviewDialog (`HomeScreen.kt`)

**Current Problems:**
- Four `36.dp` icon-only circular buttons at the top (Edit, Cover/Spine, Favourite, Close).
- `"Open Details"` button is `14.sp` (~38 dp height).
- Progress text is `12.sp` muted sage.

**Redesign:**
- Use a generous modal container (`fillMaxWidth(0.95f)`, `CardSurface`, `3.dp` `CardBorder`, `20.dp` padding, vertically scrollable for Large Print).
- **Top Row:** Clear `"Book Preview"` (`20.sp Bold`) + **`[ ✕ Close ]`** button (`56.dp` height, `SecondaryBtnBg`).
- **Book Summary:** Cover (`180.dp` height) + Title (`24.sp Bold`) + Author (`18.sp Medium`) + thick `10.dp` progress bar + `"45% • Page 120 of 265"` (`18.sp SemiBold`).
- **Primary CTA (Full-Width, `64.dp` height):**
  - `[ 📖 Open Book Details ]` (`PrimaryBtnBg` / `PrimaryBtnFg`, `20.sp Bold`).
- **2-Column Action Grid (`56.dp` height each, `12.dp` gap, Icon + Text):**
  - Row 1: `[ ✏ Edit Book ]` | `[ ❤ Favourite / Favourited ✓ ]`
  - Row 2 (full-width): `[ 📕 Show Cover on Shelf ]` / `[ 📚 Show Spine on Shelf ]` (with explicit checkmark when active).

---

### 4.3 DetailScreen (`DetailScreen.kt`)

**Current Problems:**
- Top bar has tiny `24.dp` icon-only Back, Edit, and Favourite icons.
- Metadata lines are `14.sp` muted sage.
- Page stepper buttons (`−10`, `+10`) are small `14.sp` chips; `"Save"` is bare `14.sp` text.
- Timer button is `44.dp` icon-only; `"Fullscreen"` is a small `13.sp` pill.
- Recent session rows use `12.sp` text on translucent black.

**Redesign:**
- **Top Bar:** `[ ← Back ]` (`56.dp`) on the left.
- **Hero Section:** Cover (`220.dp` height), Title (`30.sp Bold Serif`), Author (`20.sp Medium`).
- **Quick Actions Row (2-column, `56.dp` height):**
  - `[ ✏ Edit Book ]` | `[ ❤ Favourite ]` (filled + checkmark + `3.dp` border when favourited).
- **Metadata Card:** Opaque `CardSurface` with `2.dp` border, `16.dp` padding. Key-value rows with `16.sp SemiBold` label (`TextSecondary`) and `18.sp Bold` value (`TextPrimary`).
- **Reading Progress Card:**
  - Header: `"Reading Progress"` (`22.sp Bold`) + `"Page 120 of 320 (38%)"` (`20.sp Bold`, `Accent`).
  - Thick slider (`trackHeight = 10.dp`, thumb `28.dp`).
  - **Large Page Steppers Row:** `[ −10 ]` (`56.dp` height) | `OutlinedTextField` (`64.dp` height, `22.sp Bold` centered) | `[ +10 ]` (`56.dp` height).
  - Full-width **`[ ✓ Save Page ]`** button (`56.dp` height, `PrimaryBtnBg`).
- **Reading Session Card:**
  - Live timer readout (`28.sp Bold`) + total time (`18.sp`).
  - Two full-width stacked `64.dp` buttons:
    - `[ ▶ Start Reading Timer ]` / `[ ⏸ Stop & Save Timer ]` (`AccentBtnBg` / `AccentBtnFg`)
    - `[ ⛶ Open Fullscreen Reading Mode ]` (`PrimaryBtnBg` / `PrimaryBtnFg`)
- **Recent Sessions List:** Opaque `CardSurface` cards (`16.dp` padding), `18.sp Bold` duration, `16.sp` date & pages read.

---

### 4.4 Fullscreen ReadingScreen (`ReadingScreen.kt`)

**Current Problems:**
- Top-right Close icon is `24.dp` icon-only.
- Play/Pause is `64.dp` icon-only circle without text state.
- Page steppers (`−10`, `−1`, `+1`, `+10`) are cramped in one horizontal row with an `84.dp` text field.

**Redesign:**
- **Top Bar:** `"Reading Session"` (`20.sp Bold`) + **`[ ✕ Cancel ]`** (`56.dp` button, `SecondaryBtnBg`).
- **Compact Header (to keep timer & controls above the fold):**
  - Horizontal row with `72.dp × 108.dp` cover + Title (`24.sp Bold`) & Author (`18.sp`).
- **Giant High-Contrast Timer Card:**
  - `64.sp Bold` tabular digits (`76.sp` in Large Print) + status badge (`"● READING"` or `"❚❚ PAUSED"`, `18.sp Bold`).
  - Full-width **`[ ⏸ Pause Timer ]`** / **`[ ▶ Resume Timer ]`** button (`64.dp` height, `AccentBtnBg` / `AccentBtnFg`).
- **Page Progress Controls (Uncluttered 2-Row Layout):**
  - `"Page 120 of 320 (38%)"` (`20.sp Bold`) + thick slider.
  - Row 1: Full-width centered `OutlinedTextField` (`64.dp` height, `24.sp Bold` text) with `"Current Page"` label.
  - Row 2 (4 equal-weight buttons, `56.dp` height, `10.dp` gap): `[ −10 ]` `[ −1 ]` `[ +1 ]` `[ +10 ]` (`18.sp Bold`).
- **Bottom Primary CTA:** Full-width **`[ ✓ Finish & Save Session ]`** (`68.dp` height, `PrimaryBtnBg` / `PrimaryBtnFg`, `20.sp Bold`).

---

### 4.5 EditBookDialog (`EditBookDialog.kt`)

**Current Problems:**
- Tiny `ArrowBack` icon in header.
- `12.sp` field labels and `12.sp` shelf/cover chips.
- `"Remove from shelf"` is `14.sp` low-contrast red (`#C0574A`) with no confirmation dialog.

**Redesign:**
- **Top Bar:** `[ ← Back ]` (`56.dp`) + `"Edit Book"` (`28.sp Bold`).
- **Cover Section:** `84.dp × 126.dp` preview + stacked `56.dp` buttons: `[ 🖼 Choose Cover Photo ]` and `[ ↺ Reset Cover ]`.
- **Form Fields:** All use `AccessibleTextField` (`64.dp` height, `20.sp` input text, `18.sp Bold` above-field label). In Large Print Mode, stack `Pages`/`Year` and `Height`/`Thickness` vertically (1 column) instead of 2 columns so numbers never clip.
- **Shelf Status & Shelf Display:** 2-column grid of `56.dp` `AccessibleChip` buttons (with checkmark + `3.dp` border when selected) — no hidden horizontal scroll required.
- **Sticky Bottom Action Bar:**
  - 2-column row (`64.dp` height): `[ ✕ Cancel ]` (`SecondaryBtnBg`) | `[ ✓ Save Changes ]` (`PrimaryBtnBg`).
- **Destructive Zone (separated by `24.dp` + divider):**
  - Full-width `60.dp` button: `[ 🗑 Remove Book from Shelf ]` (`DangerBg` / `DangerFg` + `3.dp` `DangerBorder`).
  - Tapping opens a high-contrast confirmation dialog (`"Remove this book?"` with `60.dp` `[ Keep Book ]` and `[ 🗑 Yes, Remove ]`).

---

### 4.6 AddScreen (`AddScreen.kt`)

**Current Problems:**
- Tiny `ArrowBack` icon.
- `"Scan barcode"` is a small `14.sp` pill; `"Choose cover photo"` is `13.sp`.
- Search results have `13.sp` / `12.sp` metadata and bare `"Add"` text.
- CSV Import/Export buttons at the bottom are small.

**Redesign:**
- **Top Bar:** `[ ← Back ]` (`56.dp`) + `"Add to Shelf"` (`28.sp Bold`).
- **Primary Search & Scan Controls:**
  - `AccessibleTextField` (`64.dp` height, `20.sp` text, leading `26.dp` Search icon, trailing `56.dp` `[ ✕ Clear ]` button when non-empty).
  - Full-width **`[ 📷 Scan Book Barcode ]`** button (`64.dp` height, `PrimaryBtnBg` / `PrimaryBtnFg`, `20.sp Bold`).
- **Search Results (`SearchResultRow`):**
  - Opaque `CardSurface` with `2.dp` border, `16.dp` padding.
  - Title (`20.sp Bold`), Author (`18.sp`), Year (`16.sp`).
  - Explicit **`[ ＋ Add ]`** button (`56.dp` height, `PrimaryBtnBg`) on the right (or full-width below in Large Print Mode).
- **Manual Entry Form:**
  - Same `AccessibleTextField` and 2-column `AccessibleChip` shelf selector as `EditBookDialog`.
  - Full-width **`[ ＋ Put Book on Shelf ]`** CTA (`64.dp` height).
- **Goodreads CSV Section:**
  - Stacked or 2-column `56.dp` buttons with icons: `[ 📥 Import CSV ]` and `[ 📤 Export CSV ]`.
- **Feedback Banner:** High-contrast `PrimaryBtnBg` / `PrimaryBtnFg` banner (`18.sp Bold`, `16.dp` padding, visible for `4000ms` so low-vision users have time to read it) with `liveRegion = LiveRegionMode.Polite`.

---

### 4.7 ReadingLogScreen (`ReadingLogScreen.kt`)

**Current Problems:**
- Tiny `ArrowBack` icon.
- Stat tiles use `11.sp` labels on `12%` alpha background.
- Session cards use `12.sp` dates and a tiny `22.dp` delete icon with no confirmation.

**Redesign:**
- **Top Bar:** `[ ← Back ]` (`56.dp`) + `"Reading Log"` (`28.sp Bold`).
- **Summary Stats Strip:**
  - Opaque `CardSurface` tiles with `2.dp` border, `14.dp` padding: Value (`24.sp Bold`), Label (`16.sp SemiBold`, `TextSecondary`). In Large Print Mode, display as a clean vertical stack or 2+1 grid so numbers never wrap awkwardly.
- **Session Cards (`SessionRow`):**
  - Opaque `CardSurface` with `2.dp` border, `16.dp` padding.
  - Book Title (`20.sp Bold`), Date (`16.sp Medium`), Duration (`20.sp Bold`, `Accent`), Pages (`18.sp Medium`).
  - Bottom action row inside each card (`56.dp` height):
    - `[ 📖 Open Book ]` (weight `1.5f`, `SecondaryBtnBg`)
    - `[ 🗑 Delete ]` (weight `1f`, `DangerBg` / `DangerFg`) — triggers a 2-step confirmation dialog.

---

### 4.8 RoomSettingsDialog (`RoomSettings.kt` & `HomeScreen.kt`)

**Current Problems:**
- Close icon is `24.dp` icon-only.
- Wall swatches are `38.dp` circles with `10.sp` truncated labels (`"Dark"` instead of `"Dark Green"`).
- Lighting chips are `13.sp`; Book size slider has no quick-step buttons.
- No Large Print / Low-Vision Mode toggle.

**Redesign:**
- **Data Model Update (`RoomSettings.kt`):**
  ```kotlin
  data class RoomSettings(
      val wall: WallTheme = WallTheme.DARK_GREEN,
      val light: RoomLight = RoomLight.NONE,
      val bookScale: Float = 1.0f, // Expand range to 0.8f..1.5f
      val largePrintMode: Boolean = false,
      val highContrastMode: Boolean = true,
  )
  ```
- **Dialog Layout (Scrollable, `fillMaxWidth(0.95f)`, `CardSurface`, `3.dp` border):**
  - **Header:** `"Room & Accessibility"` (`24.sp Bold`) + `[ ✕ Close ]` (`56.dp`).
  - **Accessibility Section (Top — Most Prominent):**
    - **`Large Print & Easy-Read Mode`** card (`minHeight = 72.dp`, `2.dp` border):
      - Title (`20.sp Bold`) + description (`"Bigger text, 64dp+ buttons, and large book cards"`, `16.sp`) + large Material 3 `Switch` (scaled or with explicit `"ON"` / `"OFF"` badge).
    - **`High-Contrast Wall Themes`** (2-column grid of `56.dp` cards instead of tiny `38.dp` circles):
      - Each card shows a `28.dp` color swatch circle + full `16.sp Bold` label (`"Dark Green"`, `"Warm White"`, etc.) + checkmark & `4.dp` border when selected.
  - **Lighting:** 3 equal-weight `56.dp` `AccessibleChip` buttons (`None`, `Warm`, `Cool`).
  - **Book Size:**
    - Label: `"Book Size: 120%"` (`18.sp Bold`).
    - Row with `[ − ]` (`56.dp` button) + thick `Slider(0.8f..1.5f)` + `[ ＋ ]` (`56.dp` button).
  - **Bottom CTA:** Full-width **`[ ✓ Done ]`** (`64.dp` height, `PrimaryBtnBg` / `PrimaryBtnFg`, `20.sp Bold`).

---

## 5. TalkBack & Semantic Accessibility Guidelines

1. **Merge Complex Cards:** Apply `Modifier.semantics(mergeDescendants = true) {}` on `SessionRow`, `SearchResultRow`, and `LargeShelfCard` so TalkBack announces the entire book/session in one swipe, while keeping explicit child buttons (`Delete`, `Add`, `Open Book`) as separate focusable nodes or custom `CustomAccessibilityAction`s.
2. **State Descriptions:**
   - Tabs & Chips: `Modifier.semantics { role = Role.Tab; selected = isSelected; stateDescription = if (isSelected) "Selected" else "Not selected" }`.
   - Favourite button: `stateDescription = if (book.isFavorite) "Favourited" else "Not favourited"`.
   - Timer: Do **not** set `liveRegion` on the ticking per-second clock (it would spam TalkBack); announce only on Start/Pause/Stop state changes.
3. **Headings:** Mark every screen title and section header with `Modifier.semantics { heading() }` so TalkBack users can jump between sections (e.g., *Progress*, *Reading Session*, *Recent Sessions*).
4. **Live Regions for Feedback:** Set `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` on `addedMessage` banners in `AddScreen` and error/confirmation banners.
5. **Focus & Keyboard/Switch Access:** Every interactive element must use `clickable` with `Indication` (high-contrast ripple) and a visible `3.dp` focus border when navigated via external keyboard or Switch Access.
6. **System Font Scale Respect:** Never hardcode fixed `height(48.dp)` on containers holding text — always use `heightIn(min = 56.dp)` so Android's 200% system font scale expands buttons cleanly without clipping text.

---

## 6. Implementation Priority Checklist

1. **Theme & Tokens:** Add `AccessiblePalette`, `AccessibleBookColors`, and `A11yDimens` in `HomeColors.kt`; add `largePrintMode` to `RoomSettings.kt` & `RoomSettingsStore`.
2. **Shared Controls:** Create `AccessibleControls.kt` (`AccessibleButton`, `AccessibleBackButton`, `AccessibleChip`, `AccessibleTextField`).
3. **Home & Preview:** Upgrade `HomeScreen.kt`, `BookSpine.kt`, `BookPreviewDialog`, and `RoomSettingsDialog` (including Large Print card view).
4. **Reading & Details:** Upgrade `DetailScreen.kt` and `ReadingScreen.kt` with 56–64 dp controls and high-contrast cards.
5. **Forms & Log:** Upgrade `EditBookDialog.kt`, `AddScreen.kt`, and `ReadingLogScreen.kt` with confirmation dialogs for destructive actions and `AccessibleTextField`.
