package com.bookshelf.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wall color themes inspired by Robine's Books / Novely (`glados.swc-it.nl/book-case/`).
 */
enum class WallTheme(
    val label: String,
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val isLight: Boolean = false,
) {
    DARK_GREEN(
        label = "Dark Green",
        top = Color(0xFF4B5245),
        middle = Color(0xFF3A4036),
        bottom = Color(0xFF20241D),
    ),
    DARK(
        label = "Dark",
        top = Color(0xFF3B342A),
        middle = Color(0xFF262019),
        bottom = Color(0xFF181410),
    ),
    WARM_GRAY(
        label = "Warm Gray",
        top = Color(0xFFB7ADA0),
        middle = Color(0xFFAFA597),
        bottom = Color(0xFFA89D8F),
        isLight = true,
    ),
    WHITE(
        label = "White",
        top = Color(0xFFF2EFE9),
        middle = Color(0xFFEBE7DF),
        bottom = Color(0xFFE4DFD5),
        isLight = true,
    ),
    TERRACOTTA(
        label = "Terracotta",
        top = Color(0xFFC97E5A),
        middle = Color(0xFFC17552),
        bottom = Color(0xFFB96D4B),
    ),
    WOOD(
        label = "Wood",
        top = Color(0xFF9C7A54),
        middle = Color(0xFF8B6943),
        bottom = Color(0xFF7A5A37),
    ),
    NIGHT_BLUE(
        label = "Night Blue",
        top = Color(0xFF2C3A55),
        middle = Color(0xFF27344C),
        bottom = Color(0xFF232E44),
    ),
    ;

    companion object {
        fun fromName(name: String?): WallTheme =
            entries.firstOrNull { it.name == name } ?: DARK_GREEN
    }
}

/**
 * Ambient room lighting overlay.
 */
enum class RoomLight(val label: String) {
    NONE("None"),
    WARM("Warm"),
    COOL("Cool"),
    ;

    companion object {
        fun fromName(name: String?): RoomLight =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

data class RoomSettings(
    val wall: WallTheme = WallTheme.DARK_GREEN,
    val light: RoomLight = RoomLight.NONE,
    /** Book size multiplier (0.7x to 1.3x, mirroring the reference scale slider). */
    val bookScale: Float = 1.0f,
    /** Low-vision / Large Print mode: larger text, 64–72dp buttons, and large shelf cards. */
    val largePrintMode: Boolean = false,
    /** Whether the user has completed or dismissed the first-run onboarding tutorial. */
    val hasSeenTutorial: Boolean = false,
)

/**
 * Persists room appearance settings in SharedPreferences.
 */
class RoomSettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("bookshelf_room_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<RoomSettings> = _settings.asStateFlow()

    private fun load(): RoomSettings = RoomSettings(
        wall = WallTheme.fromName(prefs.getString(KEY_WALL, null)),
        light = RoomLight.fromName(prefs.getString(KEY_LIGHT, null)),
        bookScale = prefs.getFloat(KEY_SCALE, 1.0f).coerceIn(0.7f, 1.3f),
        largePrintMode = prefs.getBoolean(KEY_LARGE_PRINT, false),
        hasSeenTutorial = prefs.getBoolean(KEY_SEEN_TUTORIAL, false),
    )

    fun update(newSettings: RoomSettings) {
        val clamped = newSettings.copy(bookScale = newSettings.bookScale.coerceIn(0.7f, 1.3f))
        prefs.edit()
            .putString(KEY_WALL, clamped.wall.name)
            .putString(KEY_LIGHT, clamped.light.name)
            .putFloat(KEY_SCALE, clamped.bookScale)
            .putBoolean(KEY_LARGE_PRINT, clamped.largePrintMode)
            .putBoolean(KEY_SEEN_TUTORIAL, clamped.hasSeenTutorial)
            .apply()
        _settings.value = clamped
    }

    private companion object {
        const val KEY_WALL = "wall_theme"
        const val KEY_LIGHT = "room_light"
        const val KEY_SCALE = "book_scale"
        const val KEY_LARGE_PRINT = "large_print_mode"
        const val KEY_SEEN_TUTORIAL = "has_seen_tutorial"
    }
}
