package org.siloserver.silo.tv.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Arctic Cinema design tokens & zero-shadow GPU-fast shapes for Android TV.
 *
 * - Controls use crisp `6.dp` matte dark graphite rectangles anchored on focus
 *   with a glowing warm-amber left vertical bar (`#F5A642`).
 * - Cards & panels use `8.dp` rounded rectangles with thin `1.dp` hairlines and
 *   a warm-amber bottom highlight strip on focus.
 */
val SiloOpsButtonShape = RoundedCornerShape(6.dp)

val SiloOpsCompactButtonShape = RoundedCornerShape(6.dp)

val SiloOpsPanelShape = RoundedCornerShape(8.dp)

/** Crisp rounded corners for movie/episode/collection artwork cards. */
val SiloOpsCardShape = RoundedCornerShape(8.dp)

val OpsSurface = Color(0xFF11141B)
val OpsSurfaceTranslucent = Color(0xFF11141B).copy(alpha = 0.94f)
val OpsInnerSurface = Color(0xFF0B0D12)
val OpsBorderIdle = Color.White.copy(alpha = 0.14f)
val OpsBorderSubtle = Color.White.copy(alpha = 0.08f)
val OpsMuted = Color(0xFF9AA6B8)
val OpsGreen = Color(0xFF4FD08A)
val OpsAmber = Color(0xFFF5A642)
val OpsBlue = Color(0xFF49B6FF)
val OpsRed = Color(0xFFFF6E6E)

/** Removes vertical ascender/descender font padding so button labels sit dead-center. */
val SiloOpsAlignedPlatformStyle = PlatformTextStyle(includeFontPadding = false)

/**
 * Draws the Arctic Cinema warm-amber vertical left accent bar along the left
 * edge of focused primary buttons, active nav items, and list rows.
 */
fun Modifier.siloOpsCornerNotch(
    visible: Boolean,
    color: Color = SiloPeach,
    notchSize: Dp = 7.dp,
): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val barWidth = 3.dp.toPx().coerceAtMost(size.width * 0.25f)
    val verticalInset = 5.dp.toPx().coerceAtMost(size.height * 0.22f)
    val barHeight = (size.height - verticalInset * 2f).coerceAtLeast(2.dp.toPx())
    val radius = CornerRadius(1.5.dp.toPx())
    drawRoundRect(
        color = color.copy(alpha = 0.28f),
        topLeft = Offset(0f, (verticalInset - 1.dp.toPx()).coerceAtLeast(0f)),
        size = Size(barWidth + 2.dp.toPx(), (barHeight + 2.dp.toPx()).coerceAtMost(size.height)),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(1.dp.toPx(), verticalInset),
        size = Size(barWidth, barHeight),
        cornerRadius = radius,
    )
}

/** Draws the razor-clean Arctic Cinema warm-amber bottom highlight bar on focused cards. */
fun Modifier.arcticBottomFocusBar(
    visible: Boolean,
    color: Color = SiloPeach,
    barHeight: Dp = 3.dp,
): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val h = barHeight.toPx()
    val horizontalInset = 10.dp.toPx().coerceAtMost(size.width * 0.15f)
    drawRoundRect(
        color = color,
        topLeft = Offset(horizontalInset, size.height - h),
        size = Size((size.width - horizontalInset * 2f).coerceAtLeast(8.dp.toPx()), h),
        cornerRadius = CornerRadius(h / 2f),
    )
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
