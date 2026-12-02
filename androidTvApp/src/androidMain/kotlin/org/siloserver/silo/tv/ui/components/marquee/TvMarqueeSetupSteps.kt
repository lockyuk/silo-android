package org.siloserver.silo.tv.ui.components.marquee

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.ui.marquee.MarqueeColors
import org.siloserver.silo.tv.R
import org.siloserver.silo.tv.ui.theme.SiloPeach

/**
 * How to set this TV up from a phone: three numbered steps inside an Ops Monitor
 * smoked-glass panel with `3-STEP PHONE SETUP` + `● BROADCASTING` header.
 */
@Composable
fun TvMarqueeSetupSteps(modifier: Modifier = Modifier) {
    val cardShape = org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
    Column(
        modifier
            .width(365.dp)
            .clip(cardShape)
            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.92f))
            .border(1.dp, org.siloserver.silo.tv.ui.theme.OpsBorderSubtle, cardShape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "3-STEP PHONE SETUP",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
                color = SiloPeach,
            )
            Text(
                text = "● BROADCASTING",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
                color = org.siloserver.silo.tv.ui.theme.SuccessGreen,
            )
        }
        Step(1, stringResource(CommonR.string.setup_step_open)) { AppIconPicture() }
        Step(2, stringResource(CommonR.string.shell_phoneSetup_tapSetUp)) { SetupCardPicture() }
        Step(3, stringResource(CommonR.string.setup_step_finish)) { DonePicture() }
    }
}

@Composable
private fun Step(number: Int, title: String, picture: @Composable () -> Unit) {
    val spoken = stringResource(CommonR.string.setup_step_audio, LocaleFormat.integer(number), title)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) { picture() }
            Box(
                Modifier
                    .offset(x = (-6).dp, y = (-6).dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text(number.toString(), color = org.siloserver.silo.tv.ui.theme.FocusedContent, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
        Text(
            title,
            color = org.siloserver.silo.tv.ui.theme.SiloOnSurface,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
    }
}

/** The Silo app icon: Obsidian Silk champagne monogram. */
@Composable
private fun AppIconPicture() {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF28231D), Color(0xFF14110E))))
            .border(1.dp, SiloPeach.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "S",
            color = SiloPeach,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

/** The setup card Silo shows on a nearby phone, with its Set up button ringed. */
@Composable
private fun SetupCardPicture() {
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF262626).copy(alpha = 0.95f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(start = 6.dp, end = 6.dp, top = 7.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)))
        Box(Modifier.width(28.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)))
        Box(
            Modifier
                .fillMaxWidth()
                .border(2.dp, MarqueeColors.BrandOrange.copy(alpha = 0.85f), CircleShape)
                .padding(2.dp)
                .height(15.dp)
                .clip(CircleShape)
                .background(MarqueeColors.Ink),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(CommonR.string.companion_offerSetupAction), color = Color.Black, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** A green check: the rest happens on the phone. */
@Composable
private fun DonePicture() {
    val green = MarqueeColors.Live
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(green.copy(alpha = 0.16f))
            .border(1.5.dp, green, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = green, modifier = Modifier.size(24.dp))
    }
}
