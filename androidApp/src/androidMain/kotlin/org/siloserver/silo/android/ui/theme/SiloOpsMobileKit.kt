package org.siloserver.silo.android.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified Warm Peach Silo Ops Portal design system for the Silo Android mobile
 * app, matching the Android TV overhaul:
 * - Deep obsidian-midnight ground (#0A0C11) & flat dark slate surfaces (#0E141D)
 * - Single top-right 45° chamfered cut corner on interactive buttons, tabs,
 *   chips, inputs, bottom-nav active highlights, and settings groups
 * - Smooth 10dp rounded corners preserved on all media posters, episode stills,
 *   audiobook covers, and ebook covers
 * - Reactive 7-preset colour scheme engine (Warm Peach default)
 */
enum class MobileAccentTheme(
    val id: String,
    val label: String,
    val description: String,
    val baseAccent: Color,
    val brightAccent: Color,
    val onAccent: Color,
) {
    WarmPeach(
        id = "warm_peach",
        label = "Warm Peach",
        description = "Signature warm apricot accent on obsidian",
        baseAccent = Color(0xFFF3AF93),
        brightAccent = Color(0xFFF9C5AF),
        onAccent = Color(0xFF171210),
    ),
    CinemaGold(
        id = "cinema_gold",
        label = "Cinema Gold",
        description = "Warm marquee amber-gold",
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
        description = "Adapts to the active title backdrop",
        baseAccent = Color(0xFFF3AF93),
        brightAccent = Color(0xFFF9C5AF),
        onAccent = Color(0xFF121417),
    ),
    ;

    companion object {
        fun fromId(id: String?): MobileAccentTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: WarmPeach
    }
}

object MobileThemeState {
    var selectedTheme by mutableStateOf(MobileAccentTheme.WarmPeach)
        private set

    private var dynamicAccent by mutableStateOf<Color?>(null)

    val accent: Color
        get() = when (selectedTheme) {
            MobileAccentTheme.DynamicArtwork -> dynamicAccent ?: MobileAccentTheme.WarmPeach.baseAccent
            else -> selectedTheme.baseAccent
        }

    val bright: Color
        get() = when (selectedTheme) {
            MobileAccentTheme.DynamicArtwork -> dynamicAccent ?: MobileAccentTheme.WarmPeach.brightAccent
            else -> selectedTheme.brightAccent
        }

    val onAccent: Color get() = selectedTheme.onAccent

    fun applyTheme(theme: MobileAccentTheme) {
        selectedTheme = theme
    }

    fun updateDynamicAccent(color: Color?) {
        dynamicAccent = color
    }
}

class MobileThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): MobileAccentTheme {
        val theme = MobileAccentTheme.fromId(prefs.getString(KEY_ACCENT, null))
        MobileThemeState.applyTheme(theme)
        return theme
    }

    fun setTheme(theme: MobileAccentTheme) {
        prefs.edit().putString(KEY_ACCENT, theme.id).apply()
        MobileThemeState.applyTheme(theme)
    }

    private companion object {
        const val PREFS_NAME = "silo_mobile_theme_prefs"
        const val KEY_ACCENT = "accent_theme"
    }
}

val SiloOpsButtonShape = CutCornerShape(
    topStart = 2.dp,
    topEnd = 9.dp,
    bottomEnd = 2.dp,
    bottomStart = 2.dp,
)

val SiloOpsCompactShape = CutCornerShape(
    topStart = 2.dp,
    topEnd = 7.dp,
    bottomEnd = 2.dp,
    bottomStart = 2.dp,
)

val SiloOpsPanelShape = CutCornerShape(
    topStart = 2.dp,
    topEnd = 12.dp,
    bottomEnd = 2.dp,
    bottomStart = 2.dp,
)

/** Smooth rounded corners preserved for all movie/episode/book artwork cards. */
val SiloOpsCardShape = RoundedCornerShape(10.dp)

val OpsObsidianBg = Color(0xFF0A0C11)
val OpsSurface = Color(0xFF0E141D)
val OpsSurfaceElevated = Color(0xFF151C28)
val OpsBorder = Color.White.copy(alpha = 0.16f)
val OpsBorderSubtle = Color.White.copy(alpha = 0.10f)
val OpsMuted = Color(0xFF9AA6B8)
val OpsGreen = Color(0xFF4FD08A)
val OpsAmber = Color(0xFFFFB14A)
val OpsBlue = Color(0xFF49B6FF)

val SiloOpsAlignedPlatformStyle = PlatformTextStyle(includeFontPadding = false)

/**
 * Static single-triangle dog-ear notch in the chamfered top-right corner of
 * idle Silo Ops buttons. Zero animation frames, zero shadows.
 */
fun Modifier.siloOpsCornerNotch(
    visible: Boolean = true,
    color: Color = MobileThemeState.accent,
    notchSize: Dp = 7.dp,
): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val n = notchSize.toPx()
    val w = size.width
    val path = Path().apply {
        moveTo(w - n, 0f)
        lineTo(w, 0f)
        lineTo(w, n)
        close()
    }
    drawPath(path = path, color = color)
}
