# Bookshelf App Design

## Design Philosophy

This app uses a **custom bookshelf aesthetic** instead of Material 3 theming. The design evokes a warm "private library" with wooden shelves, leather-bound books, and gold accents.

## Color Palette

### Light Mode
- **Wood**: Warm walnut (#8B6F47) with deep shadow (#5C4A32)
- **Paper**: Cream background (#FFF8F0)
- **Leather**: Aged brown (#7C5E43) for book spines and buttons
- **Olive Cloth**: (#6B7C4F) for secondary accents
- **Gold**: (#D4AF37) for accent lines and borders
- **Text**: Dark brown (#201A14) primary, muted brown (#4F4539) secondary

### Dark Mode
- Inverted palette with lighter wood tones and cream text on dark backgrounds

## Components

### BookSpine
Books render as **vertical spines standing on wooden shelves**, not as Material 3 cards. Each spine has:
- Varied color based on book ID (leather, olive, faded red, walnut)
- Gold accent line at the top
- Title and author text in white/gold
- Subtle shadow gradient at the bottom

### WoodShelf
Horizontal wooden plank with:
- Gradient from light to dark walnut
- Edge/rim detail
- Subtle wood grain texture overlay
- Shadow beneath for depth

### BookshelfButton (Custom)
Leather-bound button with gold border accent. Not Material 3 filled/outlined buttons.

### BookshelfCard (Custom)
Wooden panel with subtle border. Not Material 3 elevated cards.

## Material You Accents (Optional)

The app can optionally use **Material You dynamic colors** as accent overlays. This is controlled by the `useMaterialYouAccents` parameter in `BookshelfTheme()`.

When enabled:
- The custom bookshelf palette remains the base
- Material You dynamic colors can be injected as accent overrides via `LocalBookshelfColors`

## Architecture

- **No Material 3 components** for primary UI elements
- Uses Compose foundation (Text, Layout, Box) directly
- Custom theme via `CompositionLocal` for colors
- Material 3 kept only for infrastructure (typography, shapes, basic scaffolding)

## Typography

Custom typography system in `Type.kt` with serif fonts for a literary feel.

## File Structure

```
ui/
  theme/
    BookshelfColors.kt    # Custom color data classes
    BookshelfTheme.kt     # Theme provider with optional Material You
    Color.kt              # Legacy color constants (kept for compatibility)
    Type.kt               # Typography
    Shape.kt              # Shapes
    Dimens.kt             # Spacing tokens
  components/
    BookSpine.kt          # Vertical book spine rendering
    WoodShelf.kt          # Wooden shelf component
    BookshelfComponents.kt # Custom buttons, cards
```

## Why Not Material 3?

The user requested a bookshelf metaphor. Material 3's design language (rounded cards, tonal surfaces, dynamic color) doesn't match the warm, tactile, physical-book aesthetic. Custom components give full control over the visual design while still using Compose's powerful layout and state systems.