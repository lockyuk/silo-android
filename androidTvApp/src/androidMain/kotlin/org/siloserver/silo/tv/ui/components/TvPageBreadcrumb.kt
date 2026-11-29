package org.siloserver.silo.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import java.util.Locale
import org.siloserver.silo.tv.ui.theme.SiloPeach

/**
 * Single canonical vertical inset for every screen's top-left breadcrumb
 * across Android TV (Home, Libraries, Calendar, Search, Requests, Detail,
 * Filmography), so navigating between pages never shifts the breadcrumb.
 */
internal val TvPageBreadcrumbTopInset = 24.dp

/**
 * Unified top-left page breadcrumb / eyebrow used across every TV screen.
 */
@Composable
internal fun TvPageBreadcrumb(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(Locale.US),
        fontFamily = FontFamily.Monospace,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 2.0.sp,
        fontWeight = FontWeight.SemiBold,
        color = SiloPeach,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
