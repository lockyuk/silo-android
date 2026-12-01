package org.siloserver.silo.tv.ui.screens.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.InterFamily
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloPeach

/**
 * The TV player's visual language, shared with the phone player: smoked
 * panels over the picture, Paper for whatever has focus, Inter with tabular
 * figures for anything that counts time. Focus is an inversion to Paper with
 * Ink content, never a scale, as on tvOS.
 */
internal object TvPlayerChrome {
    val Paper = Color(0xFFF6F1E7)
    val Accent: Color get() = SiloPeach
    val FocusFill: Color get() = FocusedContainer
    val Ink: Color get() = SiloOnPeach
    val Graphite = Paper.copy(alpha = 0.64f)
    val Faint = Paper.copy(alpha = 0.40f)
    val InkMuted: Color get() = Ink.copy(alpha = 0.68f)

    /** Panels and menus over the picture. Deep obsidian smoked slate. */
    val Smoke = OpsSurfaceTranslucent

    /** Dialog and anchored-menu cards: deep obsidian slate. */
    val Card = OpsSurface
    val PanelStroke = OpsBorderIdle

    /** Transport buttons at rest: dark obsidian surface and subtle border. */
    val ButtonRest = OpsSurfaceTranslucent
    val ButtonRing = OpsBorderIdle

    /** A selected row that does not have focus. */
    val Selected: Color get() = Accent.copy(alpha = 0.14f)
    val Chip = Color.White.copy(alpha = 0.10f)

    /** Destructive: bright red text at rest, a red fill on focus. */
    val Stop = Color(0xFFFF453A)
    val StopText = Color(0xFFFF6961)
    val StopRest = Stop.copy(alpha = 0.12f)

    val SideInset = 48.dp
    val BottomInset = 26.dp
}

/**
 * Text that is read meets the TV app's 14sp floor. The two exceptions are
 * chrome at tvOS half scale, approved in TvTypographyReadabilityTest: the
 * uppercase eyebrow above titles and sections, and the SDH/FORCED chips.
 */
internal object TvPlayerType {
    private val base = TextStyle(
        fontFamily = InterFamily,
        color = TvPlayerChrome.Paper,
        textDirection = TextDirection.Content,
        textAlign = TextAlign.Left,
    )

    val Eyebrow = base.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.14.em,
        color = TvPlayerChrome.Graphite,
    )
    val Title = base.copy(fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.018).em)
    val Time = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val ButtonLabel = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val ButtonValue = ButtonLabel.copy(fontWeight = FontWeight.Medium)
    val Tab = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val Row = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val RowDetail = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = TvPlayerChrome.Graphite)
    /** A row's value. Not tabular: Inter's tnum also widens hyphens ("X - Large"). */
    val Value = RowDetail

    /** Columns of times and counts that must line up, such as chapter starts. */
    val Figures = RowDetail.copy(fontFeatureSettings = "tnum")
    val Chip = base.copy(
        fontSize = 9.sp,
        lineHeight = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.07.em,
        color = TvPlayerChrome.Paper.copy(alpha = 0.78f),
    )
    val DialogTitle = base.copy(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em)
    val ConfirmTitle = base.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.015).em)
    val Body = base.copy(fontSize = 15.sp, lineHeight = 22.sp, color = TvPlayerChrome.Graphite)
    val Button = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
}
