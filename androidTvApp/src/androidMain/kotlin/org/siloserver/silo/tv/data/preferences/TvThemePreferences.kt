package org.siloserver.silo.tv.data.preferences

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Curated high-contrast accent palettes for the Android TV interface.
 * Every preset pairs a luminous pastel accent against deep obsidian surfaces
 * with dark espresso/ink foregrounds so focus pills stay legible at 10 ft.
 */
enum class TvAccentTheme(
    val id: String,
    val label: String,
    val description: String,
    val baseAccent: Color,
    val brightAccent: Color,
    val onAccent: Color,
) {
    ObsidianSilk(
        id = "obsidian_silk",
        label = "Obsidian Silk",
        description = "Warm obsidian cinema canvas with brushed champagne accents and ivory focus",
        baseAccent = Color(0xFFE5D1B0),
        brightAccent = Color(0xFFF6F1E7),
        onAccent = Color(0xFF14110E),
    ),
    MoonfinPureGlass(
        id = "moonfin_pure_glass",
        label = "Moonfin Pure Glass",
        description = "Backdrop-adaptive neutral slate frosted glass with crisp crystal focus",
        baseAccent = Color(0xFFFFFFFF),
        brightAccent = Color(0xFFF1F5F9),
        onAccent = Color(0xFF0E131D),
    ),
    ArcticAmber(
        id = "arctic_amber",
        label = "Arctic Amber",
        description = "Signature Arctic Cinema warm amber accent on matte charcoal",
        baseAccent = Color(0xFFF5A642),
        brightAccent = Color(0xFFFFBC66),
        onAccent = Color(0xFF0B0D12),
    ),
    WarmPeach(
        id = "warm_peach",
        label = "Warm Peach",
        description = "Signature warm apricot accent on deep obsidian",
        baseAccent = Color(0xFFF3AF93),
        brightAccent = Color(0xFFF9C5AF),
        onAccent = Color(0xFF171210),
    ),
    CinemaGold(
        id = "cinema_gold",
        label = "Cinema Gold",
        description = "Classic warm marquee amber-gold",
        baseAccent = Color(0xFFF2C97D),
        brightAccent = Color(0xFFF9DC9F),
        onAccent = Color(0xFF17130A),
    ),
    Emerald(
        id = "emerald",
        label = "Emerald",
        description = "Crisp jade-mint theatre accent",
        baseAccent = Color(0xFF6EE7B7),
        brightAccent = Color(0xFF9DF0CF),
        onAccent = Color(0xFF0A1712),
    ),
    ElectricCobalt(
        id = "electric_cobalt",
        label = "Electric Cobalt",
        description = "Cool sapphire studio blue",
        baseAccent = Color(0xFF7CC4FA),
        brightAccent = Color(0xFFA8D8FC),
        onAccent = Color(0xFF0A131A),
    ),
    Amethyst(
        id = "amethyst",
        label = "Amethyst",
        description = "Soft twilight violet accent",
        baseAccent = Color(0xFFC4B5FD),
        brightAccent = Color(0xFFDDD6FE),
        onAccent = Color(0xFF120E1B),
    ),
    CrimsonRose(
        id = "crimson_rose",
        label = "Crimson Rose",
        description = "Muted premiere ruby-rose",
        baseAccent = Color(0xFFFDA4AF),
        brightAccent = Color(0xFFFECDD3),
        onAccent = Color(0xFF1B0B0E),
    ),
    DynamicArtwork(
        id = "dynamic_artwork",
        label = "Dynamic Artwork",
        description = "Adapts live to each title's hero backdrop",
        baseAccent = Color(0xFFF3AF93),
        brightAccent = Color(0xFFF9C5AF),
        onAccent = Color(0xFF121417),
    ),
    ;

    companion object {
        fun fromId(id: String?): TvAccentTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ObsidianSilk
    }
}

/**
 * Reactive Compose-backed colour theme holder read by `Color.kt`, `SiloTvTheme`,
 * focus rings, progress bars, and navigation chrome.
 */
object TvThemeState {
    var selectedTheme by mutableStateOf(TvAccentTheme.ObsidianSilk)
        private set

    private var dynamicBackdropTint by mutableStateOf<Color?>(null)

    private var dynamicBaseAccent: Color = TvAccentTheme.ObsidianSilk.baseAccent
    private var dynamicBrightAccent: Color = TvAccentTheme.ObsidianSilk.brightAccent

    val accent: Color
        get() = when (selectedTheme) {
            TvAccentTheme.DynamicArtwork ->
                if (dynamicBackdropTint != null) dynamicBaseAccent else TvAccentTheme.WarmPeach.baseAccent
            else -> selectedTheme.baseAccent
        }

    val bright: Color
        get() = when (selectedTheme) {
            TvAccentTheme.DynamicArtwork ->
                if (dynamicBackdropTint != null) dynamicBrightAccent else TvAccentTheme.WarmPeach.brightAccent
            else -> selectedTheme.brightAccent
        }

    val soft: Color get() = accent.copy(alpha = 0.22f)
    val muted: Color get() = accent.copy(alpha = 0.14f)
    val glow: Color get() = accent.copy(alpha = 0.36f)
    val onAccent: Color get() = selectedTheme.onAccent

    fun applyTheme(theme: TvAccentTheme) {
        selectedTheme = theme
    }

    fun updateDynamicTint(rawTint: Color?) {
        dynamicBackdropTint = rawTint
        if (rawTint == null) {
            dynamicBaseAccent = TvAccentTheme.ObsidianSilk.baseAccent
            dynamicBrightAccent = TvAccentTheme.ObsidianSilk.brightAccent
            return
        }
        val (base, bright) = liftDynamicAccent(rawTint)
        dynamicBaseAccent = base
        dynamicBrightAccent = bright
    }
}

private fun liftDynamicAccent(raw: Color): Pair<Color, Color> {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(raw.toArgb(), hsv)
    if (hsv[1] < 0.08f) {
        return TvAccentTheme.ObsidianSilk.baseAccent to TvAccentTheme.ObsidianSilk.brightAccent
    }
    hsv[1] = hsv[1].coerceIn(0.32f, 0.72f)
    hsv[2] = hsv[2].coerceIn(0.86f, 0.95f)
    val base = Color(AndroidColor.HSVToColor(hsv))
    hsv[1] = (hsv[1] * 0.76f)
    hsv[2] = (hsv[2] + 0.05f).coerceAtMost(1f)
    val bright = Color(AndroidColor.HSVToColor(hsv))
    return base to bright
}

class TvThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): TvAccentTheme {
        val theme = TvAccentTheme.fromId(prefs.getString(KEY_ACCENT_THEME, null))
        TvThemeState.applyTheme(theme)
        return theme
    }

    fun setTheme(theme: TvAccentTheme) {
        prefs.edit().putString(KEY_ACCENT_THEME, theme.id).apply()
        TvThemeState.applyTheme(theme)
    }

    private companion object {
        const val PREFS_NAME = "silo_tv_theme_prefs"
        const val KEY_ACCENT_THEME = "accent_theme_obsidian_silk_v1"
    }
}
