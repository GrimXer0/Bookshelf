package com.bookshelf.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * "My Shelf" theme matching the reference: a dark green-gray library wall
 * with warm wooden shelves, cream pill button, and coral accent.
 */

// Wall background (dark desaturated green with vignette)
val WallTop = Color(0xFF4B5245)
val WallMiddle = Color(0xFF3A4036)
val WallBottom = Color(0xFF20241D)
val WallVignette = Color(0xFF12150F)

// Header text
val ShelfTitle = Color(0xFFF5F1E8)        // Warm off-white serif
val ShelfSubtitle = Color(0xFFA8AFA0)     // Muted sage italic

// Tabs
val TabActiveText = Color(0xFFFFFFFF)
val TabInactiveText = Color(0xFF8F978A)
val TabUnderline = Color(0xFFE85D4A)      // Coral underline

// Wooden shelf
val WoodSurface = Color(0xFF9C7A4F)       // Top face
val WoodGradientMid = Color(0xFF7A5C38)
val WoodEdge = Color(0xFF4E3A22)          // Front edge
val WoodShadow = Color(0xFF0C0E0A)        // Drop shadow below shelf
val WoodDots = Color(0xFFD9C49A)          // Decorative nail dots

// Floating pill button
val PillBackground = Color(0xFFF2EDE2)    // Cream
val PillText = Color(0xFF2A2A26)          // Near-black text

// Book spine palette — high-contrast cloth-bound hues (WCAG AAA with white text)
val BookColors = listOf(
    Color(0xFF1F3A52),  // Deep navy
    Color(0xFF6B2222),  // Deep crimson
    Color(0xFF284737),  // Deep forest
    Color(0xFF3E2D52),  // Deep plum
    Color(0xFF5C3A1E),  // Saddle brown
    Color(0xFF1E474C),  // Deep teal
    Color(0xFF4A3B22),  // Dark ochre
    Color(0xFF2B3548),  // Charcoal slate
    Color(0xFF59283D),  // Burgundy
    Color(0xFF384A24),  // Deep olive
    Color(0xFF6E3524),  // Deep terracotta
    Color(0xFF23323B),  // Midnight blue
)

/** Vertical wall gradient (subtle vignette toward the bottom). */
fun wallBrush(): Brush = Brush.verticalGradient(
    colors = listOf(WallTop, WallMiddle, WallBottom),
)