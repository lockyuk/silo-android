package org.siloserver.silo.tv.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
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
 * Unified Silo Ops Portal design tokens & zero-shadow GPU-fast shapes for
 * Android TV.
 *
 * - Every interactive button, nav tab, filter chip, and action control uses a
 *   single top-right 45° chamfered corner ([SiloOpsButtonShape]) with zero drop
 *   shadows, zero blur halos, and zero bounce/glow springs.
 * - All media posters, episode thumbnails, and shelf cards keep smooth rounded
 *   corners ([SiloOpsCardShape]) framed by a crisp 2dp accent border on focus.
 * - The ONLY button animation allowed across the app is the smooth horizontal
 *   slide-open expansion on multi-option controls.
 */
val SiloOpsButtonShape = CutCornerShape(
    topStart = 2.dp,
    topEnd = 9.dp,
    bottomEnd = 2.dp,
    bottomStart = 2.dp,
)

val SiloOpsCompactButtonShape = CutCornerShape(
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

/** Smooth rounded corners preserved for all movie/episode/collection artwork cards. */
val SiloOpsCardShape = RoundedCornerShape(10.dp)

val OpsSurface = Color(0xFF0E141D)
val OpsSurfaceTranslucent = Color(0xFF0E141D).copy(alpha = 0.92f)
val OpsInnerSurface = Color(0xFF080B10)
val OpsBorderIdle = Color.White.copy(alpha = 0.18f)
val OpsBorderSubtle = Color.White.copy(alpha = 0.11f)
val OpsMuted = Color(0xFF9AA6B8)
val OpsGreen = Color(0xFF4FD08A)
val OpsAmber = Color(0xFFFFB14A)
val OpsBlue = Color(0xFF49B6FF)
val OpsRed = Color(0xFFFF6E6E)

/** Removes vertical ascender/descender font padding so button labels sit dead-center. */
val SiloOpsAlignedPlatformStyle = PlatformTextStyle(includeFontPadding = false)

/**
 * Draws the subtle static Warm Peach (active accent) dog-ear triangle in the
 * cut top-right corner of idle Silo Ops buttons. Single 3-vertex GPU triangle:
 * gives buttons a crisp kinetic look with zero animation frames or shadows.
 */
fun Modifier.siloOpsCornerNotch(
    visible: Boolean,
    color: Color = SiloPeach,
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

/**
 * Runtime Fire TV / low-power device performance profile. Auto-detects Amazon
 * Fire OS and low-RAM Android TV sticks at startup and exposes a clean toggle
 * for Settings -> Performance.
 */
object TvPerformanceProfile {
    private const val PREFS_NAME = "silo_tv_perf_prefs"
    private const val KEY_LOW_POWER_OVERRIDE = "low_power_mode_override"

    var isAmazonFireTv: Boolean = false
        private set

    var isLowRamDevice: Boolean = false
        private set

    /** True when low-power GPU/RAM optimizations are active (default ON on Fire TV / low-RAM). */
    var lowPowerMode by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val mfg = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        isAmazonFireTv = mfg.equals("Amazon", ignoreCase = true) ||
            brand.equals("Amazon", ignoreCase = true) ||
            model.startsWith("AFT", ignoreCase = true)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        isLowRamDevice = am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 192
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lowPowerMode = if (prefs.contains(KEY_LOW_POWER_OVERRIDE)) {
            prefs.getBoolean(KEY_LOW_POWER_OVERRIDE, isAmazonFireTv || isLowRamDevice)
        } else {
            isAmazonFireTv || isLowRamDevice
        }
    }

    fun setLowPowerMode(context: Context, enabled: Boolean) {
        lowPowerMode = enabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOW_POWER_OVERRIDE, enabled)
            .apply()
    }
}
