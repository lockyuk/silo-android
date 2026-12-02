package org.siloserver.silo.tv.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.Person
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.TvRailScrollBehavior
import org.siloserver.silo.tv.ui.theme.tvRailPinOnFocus

/**
 * Cast and crew matching the search, styled as smoked-glass `.cast-pill` chips
 * matching `admin-ops-monitor.html` (`PEOPLE · LIVE FILMOGRAPHY`). Selecting one
 * opens that person's Filmography screen.
 */
@Composable
internal fun TvSearchPeopleRow(
    people: List<Person>,
    firstItemFocusRequester: FocusRequester,
    onPersonClick: (Person, Int) -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    restoreItemIndex: Int = -1,
    restoreItemFocusRequester: FocusRequester? = null,
    onItemFocusChanged: (Person, Int, Boolean) -> Unit = { _, _, _ -> },
) {
    if (people.isEmpty()) return
    val rowState = rememberLazyListState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "PEOPLE  ·  LIVE FILMOGRAPHY",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            letterSpacing = 1.2.sp,
            color = SiloPeach.copy(alpha = 0.78f),
            maxLines = 1,
        )
        TvRailScrollBehavior {
            LazyRow(
                state = rowState,
                modifier = Modifier
                    .bleedStart(Spacing.safeArea)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = Spacing.safeArea, end = Spacing.safeArea, top = 4.dp, bottom = 4.dp),
            ) {
                itemsIndexed(
                    people,
                    key = { _, person -> person.id },
                    contentType = { _, _ -> "search-person" },
                ) { index, person ->
                    val isRestoreTarget = restoreItemFocusRequester != null && index == restoreItemIndex
                    val requester = if (isRestoreTarget) {
                        restoreItemFocusRequester
                    } else {
                        firstItemFocusRequester.takeIf { index == 0 }
                    }
                    SearchPersonPill(
                        person = person,
                        modifier = cardModifier
                            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                            .tvRailPinOnFocus(rowState, index, Spacing.safeArea)
                            .onFocusChanged { onItemFocusChanged(person, index, it.hasFocus) },
                        onClick = { onPersonClick(person, index) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchPersonPill(
    person: Person,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused = interactionSource.collectIsFocusedAsState().value
    val shape = SiloOpsButtonShape
    val initials = remember(person.name) {
        person.name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = OpsSurfaceTranslucent,
            contentColor = SiloOnSurface,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, OpsBorderIdle), shape = shape),
            focusedBorder = Border(BorderStroke(1.dp, FocusedContainer), shape = shape),
        ),
        modifier = modifier
            .height(36.dp)
            .siloOpsCornerNotch(visible = !isFocused, color = SiloPeach.copy(alpha = 0.35f), notchSize = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isFocused) FocusedContent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                if (!person.photoUrl.isNullOrBlank()) {
                    ThumbhashImage(
                        url = person.photoUrl,
                        thumbhash = person.photoThumbhash,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(26.dp).clip(CircleShape),
                    )
                } else {
                    Text(
                        text = initials,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) FocusedContent else SiloPeach,
                    )
                }
            }
            Text(
                text = person.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) FocusedContent else SiloOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
