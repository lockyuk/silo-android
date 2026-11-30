package org.siloserver.silo.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.siloserver.silo.android.ui.theme.MobileAccentTheme
import org.siloserver.silo.android.ui.theme.MobileThemePreferences
import org.siloserver.silo.android.ui.theme.MobileThemeState
import org.siloserver.silo.android.ui.theme.OpsBorder
import org.siloserver.silo.android.ui.theme.OpsBorderSubtle
import org.siloserver.silo.android.ui.theme.OpsMuted
import org.siloserver.silo.android.ui.theme.OpsObsidianBg
import org.siloserver.silo.android.ui.theme.OpsSurface
import org.siloserver.silo.android.ui.theme.OpsSurfaceElevated
import org.siloserver.silo.android.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.android.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.android.ui.theme.SiloOpsCompactShape
import org.siloserver.silo.android.ui.theme.SiloOpsPanelShape

/**
 * Interactive Silo Ops Portal colour scheme selector right inside mobile Settings.
 * Offers the same 7 curated palettes as Android TV (Warm Peach default, Cinema Gold,
 * Emerald, Electric Cobalt, Amethyst, Crimson Rose, and Dynamic Artwork).
 */
@Composable
fun MobileAccentSchemeSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember(context) { MobileThemePreferences(context) }
    val active = MobileThemeState.selectedTheme
    val fixedThemes = remember {
        MobileAccentTheme.entries.filter { it != MobileAccentTheme.DynamicArtwork }
    }

    SettingsSection(
        title = "Appearance",
        footer = "Switches navigation, buttons, progress bars, and highlights live across the app.",
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Active header bar in solid accent cut-corner shape
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SiloOpsButtonShape)
                    .background(MobileThemeState.accent, SiloOpsButtonShape)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Accent colour",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MobileThemeState.onAccent,
                    style = androidx.compose.ui.text.TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
                )
                Text(
                    text = active.label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MobileThemeState.onAccent.copy(alpha = 0.85f),
                    style = androidx.compose.ui.text.TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
                )
            }

            // 2 rows x 3 columns of cut-corner colour swatches
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SiloOpsPanelShape)
                    .background(OpsObsidianBg, SiloOpsPanelShape)
                    .border(1.dp, OpsBorderSubtle, SiloOpsPanelShape)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                fixedThemes.chunked(3).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowThemes.forEach { theme ->
                            val selected = theme == active
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { prefs.setTheme(theme) },
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .clip(SiloOpsCompactShape)
                                        .background(theme.baseAccent, SiloOpsCompactShape)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) Color.White else Color.Black.copy(alpha = 0.25f),
                                            shape = SiloOpsCompactShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = theme.onAccent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = theme.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else OpsMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Dynamic Artwork full-width cut-corner option
                val dynamicSelected = active == MobileAccentTheme.DynamicArtwork
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SiloOpsCompactShape)
                        .background(
                            if (dynamicSelected) OpsSurfaceElevated else OpsSurface,
                            SiloOpsCompactShape,
                        )
                        .border(
                            width = if (dynamicSelected) 1.5.dp else 1.dp,
                            color = if (dynamicSelected) MobileThemeState.accent else OpsBorder,
                            shape = SiloOpsCompactShape,
                        )
                        .clickable { prefs.setTheme(MobileAccentTheme.DynamicArtwork) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MobileThemeState.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = MobileAccentTheme.DynamicArtwork.label,
                        fontSize = 13.5.sp,
                        fontWeight = if (dynamicSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    if (dynamicSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MobileThemeState.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
