@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package org.siloserver.silo.tv.ui.screens.player

import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.displayUppercase
import org.siloserver.silo.common.i18n.stringResourceWithNames
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.playback.SubtitleSyncNotice
import android.app.Activity
import android.content.ComponentName
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.components.trimTransparentLogo
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCardShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.Timeline
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.google.common.util.concurrent.MoreExecutors
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.koinInject
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.settings.SeekIntervalStore
import org.siloserver.silo.model.settings.SeekIntervalPair
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.cast.SiloCastPlaybackState
import org.siloserver.silo.cast.SiloCastQualityOption
import org.siloserver.silo.cast.SiloCastTrack
import org.siloserver.silo.common.pip.SiloPictureInPictureCoordinator
import org.siloserver.silo.common.pip.SiloPictureInPicturePlaybackState
import org.siloserver.silo.common.pip.SiloPictureInPictureSurface
import org.siloserver.silo.common.player.allowsAudioDelay
import org.siloserver.silo.common.player.videoPlayerViewport
import org.siloserver.silo.common.player.videoViewportBounds
import org.siloserver.silo.common.player.ActivePlayerHolder
import org.siloserver.silo.common.player.AudioCapabilityManager
import org.siloserver.silo.common.player.DisplayHdrProbe
import org.siloserver.silo.common.player.playbackDisplayId
import org.siloserver.silo.common.player.HdrDisplayController
import org.siloserver.silo.common.player.LetterboxInsets
import org.siloserver.silo.common.player.PlayWhenReadyReconciliationGate
import org.siloserver.silo.common.player.PlaybackCapabilityDetector
import org.siloserver.silo.common.player.PlaybackPreflightListener
import org.siloserver.silo.common.player.NoticeTone
import org.siloserver.silo.common.player.PlayerNotice
import org.siloserver.silo.common.player.video.markerSkipTarget
import org.siloserver.silo.common.player.video.MarkerSkipTarget
import org.siloserver.silo.common.player.video.ManualMarkerKind
import org.siloserver.silo.common.player.SessionState
import org.siloserver.silo.common.player.rememberPlayerSpinnerVisible
import org.siloserver.silo.common.player.SiloPlaybackService
import org.siloserver.silo.common.player.SleepTimerState
import org.siloserver.silo.common.player.SubtitleManager
import org.siloserver.silo.common.player.VideoPlayerMediaSpec
import org.siloserver.silo.common.player.subtitlesForVideoMediaMount
import org.siloserver.silo.common.player.mediaMountKey
import org.siloserver.silo.common.player.mountedPlaybackKey
import org.siloserver.silo.common.player.videoMountToken
import org.siloserver.silo.common.player.backend.VideoPlaybackBackend
import org.siloserver.silo.common.player.backend.VideoPlaybackBackendFactory
import org.siloserver.silo.common.player.validatedColorRangeFallback
import org.siloserver.silo.common.player.video.PlaybackRuntimeCorrectionMetrics
import org.siloserver.silo.common.player.video.PlaybackStartupStallDetector
import org.siloserver.silo.common.player.video.PostResumeVideoStallDetector
import org.siloserver.silo.common.player.video.VideoPlayerTrackEntry
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.playback.subtitleLabelIndicatesHearingImpaired
import org.siloserver.silo.domain.player.BufferingQualityNotice
import org.siloserver.silo.domain.player.BufferingQualityPill
import org.siloserver.silo.domain.player.IntroAutoSkipState
import org.siloserver.silo.model.playback.PlaybackExecutionPlan
import org.siloserver.silo.model.playback.SubtitleIdentity
import org.siloserver.silo.model.playback.executableMedia3ClientTransformations
import org.siloserver.silo.model.playback.activeOriginalHttpClaims
import org.siloserver.silo.model.settings.SubtitleAppearance
import org.siloserver.silo.model.settings.SubtitlePositionPreset
import org.siloserver.silo.model.watchtogether.RoomSnapshot
import org.siloserver.silo.watchtogether.RoomTransportIntent
import org.siloserver.silo.watchtogether.roomTransportAuthorized
import org.siloserver.silo.player.formatSubtitleTrackDisplayLabel
import org.siloserver.silo.tv.R
import org.siloserver.silo.tv.cast.SiloCastVolumeState
import org.siloserver.silo.tv.cast.TvSiloCastPlayerAdapter
import org.siloserver.silo.tv.cast.TvSiloCastReceiver
import org.siloserver.silo.tv.data.preferences.PlaybackQuality
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvMediaCard
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import org.siloserver.silo.tv.ui.focus.TvFocusLog
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.theme.TvSmoothBringIntoViewSpec
import org.siloserver.silo.tv.ui.components.bidiIsolated
import org.siloserver.silo.common.i18n.isRightToLeftText
import org.siloserver.silo.common.i18n.currentNumberLocale
import org.siloserver.silo.model.catalog.EpisodeLabel
import org.siloserver.silo.model.catalog.EpisodeCodeStyle
import org.siloserver.silo.common.i18n.text

private const val CONTROLS_AUTO_HIDE_MS = 5_000L
// Pre-revision-9 relative seeks: 10s back, 30s forward, matching tvOS
// (gobackward.10 / goforward.30). A server with the profile-wide
// player.video_skip_* settings replaces them (see resolvedSkip*Ms below).
private val LEGACY_TV_VIDEO_SEEK_INTERVALS = SeekIntervalPair(backSeconds = 10, forwardSeconds = 30)
// How long the transient skip indicator stays up after the last D-pad skip.
private const val SKIP_FEEDBACK_HIDE_MS = 1_200L
private const val CLEAN_SEEK_HOLD_THRESHOLD_MS = 300L
private const val CLEAN_QUICK_SKIP_CAPTURE_MS = 200L

private enum class TvIdleOverlayFocusTarget {
    Scrubber,
    Transport,
}

private data class TvIdleOverlayFocusRequest(
    val target: TvIdleOverlayFocusTarget = TvIdleOverlayFocusTarget.Transport,
    val nonce: Int = 0,
)

/**
 * Manual rate step for a hidden-controls hold-seek. Delegates to
 * [TvSeekRateLadder] so this control and the focused scrubber walk the same
 * ladder as the Apple clients.
 */
internal fun adjustedCleanPlaybackSeekRate(currentRate: Int, adjustment: Int): Int {
    if (adjustment == 0) return currentRate
    return TvSeekRateLadder.bumped(currentRate, adjustment)
}

/**
 * The HUD tab a Down press from clean playback should land on.
 *
 * Mirrors tvOS `preferredPlaybackHUDTab`: that press is nearly always reaching
 * for an audio or subtitle track, so route straight there rather than making
 * the viewer traverse from Info every time. Falls back to Video, which — like
 * Info and Subtitles — is always present in [visibleHudTabs], so this can
 * never name a tab the HUD would reject.
 */
internal fun preferredPlaybackHudTab(
    hasAudioTracks: Boolean,
    hasSubtitleTracks: Boolean,
): HudTab = when {
    hasAudioTracks -> HudTab.Audio
    hasSubtitleTracks -> HudTab.Subtitles
    else -> HudTab.Video
}

internal fun shouldEnterCleanPlaybackSeekHold(
    allowsHold: Boolean,
    pressDurationMs: Long,
): Boolean = allowsHold && pressDurationMs >= CLEAN_SEEK_HOLD_THRESHOLD_MS

internal fun isCleanPlaybackSeekAdjustmentTap(
    repeated: Boolean,
    pressDurationMs: Long,
): Boolean = !repeated && pressDurationMs < CLEAN_SEEK_HOLD_THRESHOLD_MS

/**
 * One hold-seek tick for the hidden-controls scan. Advances by the ladder's
 * content-per-elapsed-time so the speed matches tvOS `beginHoldSeek`.
 */
internal fun advanceCleanPlaybackSeekPreview(
    previewSec: Double,
    durationSec: Double,
    rate: Int,
    elapsedMillis: Long = TvSeekRateLadder.TICK_MILLIS,
): Double {
    val safePreview = previewSec.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    val next = (safePreview + TvSeekRateLadder.elapsedSeconds(rate, elapsedMillis)).coerceAtLeast(0.0)
    return if (durationSec.isFinite() && durationSec > 0.0) {
        next.coerceAtMost(durationSec)
    } else {
        next
    }
}

/**
 * Full-screen TV player. The ExoPlayer itself lives in [SiloPlaybackService];
 * we drive it via a [MediaController]. The Compose overlay ([TvPlayerControls])
 * replaces the default [PlayerView] controller so we own focus, skip buttons,
 * and the subtitle / audio menus.
 */
@Composable
fun TvPlayerScreen(
    contentId: String,
    libraryId: Int? = null,
    onExit: () -> Unit,
    // Watch Party host Stop: the room is back in its lobby and this device is
    // still a member. Receives the room id.
    onReturnToWatchPartyLobby: (String) -> Unit,
    // The Watch Party ended under this player (or its membership is gone);
    // the hub explains why and offers Rejoin.
    onWatchPartyEnded: () -> Unit = onExit,
    // Up Next On Deck pick: replace this player with one for that item.
    onPlayOnDeckItem: (contentId: String, itemType: String) -> Unit = { _, _ -> },
    preferredFileId: Int? = null,
    // The viewer picked preferredFileId's version: the start pins it.
    versionChosen: Boolean = false,
    preferredQuality: String? = null,
    // Watch Party room. When non-null, [WatchPartyPlayback] binds this player
    // to the room for the lifetime of the screen and the room's playback
    // context, not the route's content, decides what plays.
    roomId: String? = null,
    resumePositionOverride: Double? = null,
    // Pre-playback track selections chosen on the detail screen (null = auto;
    // subtitle -1 = Off). Audio goes to the server session start; subtitle is
    // applied client-side once the player's tracks land.
    initialAudioTrackIndex: Int? = null,
    initialAudioPickedThisSession: Boolean = false,
    initialSubtitleTrackIndex: Int? = null,
    // True when the carried subtitle index is the detail row's Auto preview
    // rather than the viewer's own pick (it still decides what starts).
    initialSubtitleAutoResolved: Boolean = false,
    // Consecutive auto-advance count (pass-out protection); 0 = manual start.
    autoAdvanceCount: Int = 0,
    episodeSelectionHandoff: org.siloserver.silo.common.player.video.EpisodeSelectionHandoff? = null,
    // False while Navigation fades this screen in or out. True Black Bars
    // keeps the black plate meanwhile (see `clearBars`).
    navigationSettled: Boolean = true,
    // The running shuffle this item is a pick of; picks play from the beginning.
    shuffleId: String? = null,
    // The phone launch that opened this player, checked when it registers.
    castLaunchId: String? = null,
    // Called when that launch went stale before this player registered. It
    // runs stopPlayback and leaves only while this player is still on top.
    onStaleCastLaunch: (stopPlayback: () -> Unit) -> Unit = { stopPlayback ->
        stopPlayback()
        onExit()
    },
    // Scope the ViewModel key by fileId too so switching 4K <-> 1080p on
    // the detail screen and replaying actually spins up a fresh player
    // session instead of reusing the cached one bound to the first fileId.
    viewModel: TvPlayerViewModel = koinViewModel(
        key = "tv-player-$contentId-$libraryId-${preferredFileId ?: "auto"}${if (versionChosen) "-chosen" else ""}-${preferredQuality ?: "quality-auto"}-${roomId ?: "solo"}-${resumePositionOverride ?: "server"}-${initialAudioTrackIndex ?: "a"}-${initialSubtitleTrackIndex ?: "s"}-${shuffleId ?: "in-order"}",
        parameters = {
            parametersOf(
                TvPlayerLaunchArgs(
                    libraryId = libraryId,
                    contentId = contentId,
                    preferredFileId = preferredFileId,
                    versionChosen = versionChosen,
                    preferredQuality = preferredQuality,
                    roomId = roomId,
                    resumePositionOverride = resumePositionOverride,
                    initialAudioTrackIndex = initialAudioTrackIndex,
                    initialAudioPickedThisSession = initialAudioPickedThisSession,
                    initialSubtitleTrackIndex = initialSubtitleTrackIndex,
                    initialSubtitleAutoResolved = initialSubtitleAutoResolved,
                    autoAdvanceCount = autoAdvanceCount,
                    episodeSelectionHandoff = episodeSelectionHandoff,
                    shuffleId = shuffleId,
                ),
            )
        },
    ),
    backendFactory: VideoPlaybackBackendFactory = koinInject(),
    subtitleManager: SubtitleManager = koinInject(),
    audioCapabilityManager: AudioCapabilityManager = koinInject(),
    capabilityDetector: PlaybackCapabilityDetector = koinInject(),
    activePlayerHolder: ActivePlayerHolder = koinInject(),
    pictureInPictureCoordinator: SiloPictureInPictureCoordinator = koinInject(),
    siloCastReceiver: TvSiloCastReceiver = koinInject(),
    seekIntervalStore: SeekIntervalStore = koinInject(),
) {
    // Profile-wide video intervals. Key handlers read the store at press time
    // (they are installed once), so a settings change applies to the next
    // skip without restarting playback; the displayed glyphs recompose.
    val seekIntervalState by seekIntervalStore.state.collectAsState()
    val seekIntervals = seekIntervalState.video(LEGACY_TV_VIDEO_SEEK_INTERVALS)
    fun resolvedSkipBackMs(): Long = seekIntervalStore.state.value.video(LEGACY_TV_VIDEO_SEEK_INTERVALS).backMs
    fun resolvedSkipForwardMs(): Long =
        seekIntervalStore.state.value.video(LEGACY_TV_VIDEO_SEEK_INTERVALS).forwardMs
    // Player open is a refresh edge (Android has no settings realtime consumer).
    LaunchedEffect(seekIntervalStore) { seekIntervalStore.refresh() }
    // The player never takes text input, so any soft keyboard visible here
    // leaked in from a prior screen (e.g. starting playback from a search with
    // the IME up). Dismiss it on entry — belt-and-braces over the source fixes
    // in TvSearchScreen / TvTextInputDialog.
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { runCatching { keyboardController?.hide() } }
    val state by viewModel.presentationState.collectAsState()
    val trickplayThumbnail by viewModel.trickplayThumbnail.collectAsState()
    val isInPictureInPictureMode by pictureInPictureCoordinator.isInPictureInPictureMode.collectAsState()
    // PlayerView surface must bind to THIS, not the MediaController, so the
    // swap. Mirrors phone PlayerScreen. The MediaController is kept for transport.
    val sessionPlayer by activePlayerHolder.player.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val hudSubtitleSync by viewModel.hudSubtitleSync.collectAsState()
    val remoteMessage by viewModel.remoteMessage.collectAsState()
    LaunchedEffect(remoteMessage?.id) {
        remoteMessage?.let { message ->
            kotlinx.coroutines.delay(message.durationMs)
            viewModel.clearRemoteMessage()
        }
    }
    val sessionState by viewModel.sessionState.collectAsState()
    val introSkipState by viewModel.introSkipState.collectAsState()
    val activeMarkerSkipTarget by viewModel.manualMarkerSkipTarget.collectAsState()
    val introSkipCountdownRun by viewModel.introSkipCountdownRun.collectAsState()
    val introSkipTimerRunning by viewModel.introSkipTimerRunning.collectAsState()
    val bufferingPill by viewModel.bufferingPill.collectAsState()
    val bufferingCountdownRun by viewModel.bufferingCountdownRun.collectAsState()
    val bufferingTimerRunning by viewModel.bufferingTimerRunning.collectAsState()
    val bufferingNoticeKind by viewModel.bufferingNotice.collectAsState()
    val bufferingAutoLimited by viewModel.bufferingAutoLimited.collectAsState()
    // The buffering pill's focused action, if any: root Select acts on it.
    var bufferingPillFocusedAction by remember { mutableStateOf<TvBufferingPillAction?>(null) }
    val subtitleAppearance by viewModel.subtitleAppearance.collectAsState()
    val subtitleTextOpacitySupported by viewModel.subtitleTextOpacitySupported.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val introSkipMode by viewModel.introSkipMode.collectAsState()
    val autoPlayNextEnabled by viewModel.autoPlayNextEnabled.collectAsState()
    val audioDelayMs by viewModel.audioDelayMs.collectAsState()
    val audioOutputPath by viewModel.audioOutputPath.collectAsState()
    val subtitleDelayMs by viewModel.subtitleDelayMs.collectAsState()
    val hdrEnabled by viewModel.hdrEnabled.collectAsState()
    val dolbyVisionEnabled by viewModel.dolbyVisionEnabled.collectAsState()
    val forceHdrPassthrough by viewModel.forceHdrPassthrough.collectAsState()
    val trueBlackBars by viewModel.trueBlackBars.collectAsState()
    val dolbyVisionSwitchInFlight by viewModel.dolbyVisionSwitchInFlight.collectAsState()
    val subtitleSearch by viewModel.subtitleSearch.collectAsState()
    val aiTranslate by viewModel.aiTranslate.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnExit by rememberUpdatedState(onExit)
    val context = LocalContext.current
    val hdrDisplayController = remember { HdrDisplayController() }
    // Bind the playback display before anything plans: the ViewModel's
    // initializer starts loading as soon as it exists, so the binding has to
    // happen during composition, not in a later effect.
    // The binding is owned: during a player-to-player transition the incoming
    // screen binds while the outgoing one is still composed, and the outgoing
    // screen's release only clears its own claim.
    // Keyed on the display id itself so an Activity that moves to another
    // display rebinds and the next plan describes the new panel. The
    // binding is a RememberObserver: Compose releases it when this player
    // leaves, when the key changes, and when a composition is abandoned
    // before it commits, and the owned release never clears a newer claim.
    val currentPlaybackDisplayId = context.playbackDisplayId()
    remember(currentPlaybackDisplayId, capabilityDetector) {
        capabilityDetector.bindPlaybackDisplay(currentPlaybackDisplayId)
    }
    // Re-probe whenever the output route generation moves, so track
    // selection sees the same display facts as capability detection.
    val outputRouteGeneration by audioCapabilityManager.outputRouteGeneration.collectAsState()
    val displayHdr = remember(outputRouteGeneration, currentPlaybackDisplayId, forceHdrPassthrough) {
        DisplayHdrProbe.probeDetailed(
            context, currentPlaybackDisplayId, forcePassthrough = forceHdrPassthrough,
        ).hdr
    }
    val audioCaps by audioCapabilityManager.capabilities.collectAsState()
    val rootFocus = remember { FocusRequester() }
    var playerRootHasFocus by remember { mutableStateOf(false) }
    var exitRequested by remember { mutableStateOf(false) }
    var requestedDockSection by remember { mutableStateOf<TvCinemaDockSectionRequest?>(null) }
    fun requestLowerMenuSection(section: TvCinemaDockSection) {
        requestedDockSection = TvCinemaDockSectionRequest(section, (requestedDockSection?.nonce ?: 0) + 1)
    }
    var showQuickSubtitlePicker by remember { mutableStateOf(false) }
    var subtitleFocusedStableId by remember { mutableStateOf<String?>(null) }
    // Captured PlayerView reference so subtitleManager.applyAppearance can hit
    // the inflated subtitleView after the AndroidView factory runs. Mirrors
    // the phone PlayerScreen's `playerViewRef` pattern.
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    // Latched on the first rendered frame and kept for this screen's life, so
    // remounts (subtitle changes, recovery) don't repaint the bars.
    var pictureShown by remember { mutableStateOf(false) }
    var idleOverlayFocusRequest by remember { mutableStateOf(TvIdleOverlayFocusRequest()) }
    val cleanPlaybackSeekScope = rememberCoroutineScope()
    var pendingCleanSeekDirection by remember { mutableStateOf(0) }
    var pendingCleanSeekGeneration by remember { mutableStateOf(0L) }
    var pendingCleanSeekBecameHold by remember { mutableStateOf(false) }
    var pendingCleanSeekAllowsHold by remember { mutableStateOf(false) }
    var cleanSeekHoldJob by remember { mutableStateOf<Job?>(null) }
    var cleanSeekTickJob by remember { mutableStateOf<Job?>(null) }
    var cleanSeekRampJob by remember { mutableStateOf<Job?>(null) }
    var cleanSeekRate by remember { mutableStateOf(0) }
    var cleanSeekPreviewSec by remember { mutableStateOf(0.0) }
    // The hidden-controls hold seek asks for the server's preview of where
    // it is landing; the focused scrubber's comes from the view model.
    LaunchedEffect(viewModel) {
        snapshotFlow { cleanSeekPreviewSec.takeIf { cleanSeekRate != 0 } }
            .distinctUntilChanged()
            .drop(1)
            .collect(viewModel::showTrickplay)
    }
    var cleanSeekAdjustmentDirection by remember { mutableStateOf(0) }
    var cleanSeekAdjustmentRepeated by remember { mutableStateOf(false) }
    var quickSkipCaptureGeneration by remember { mutableStateOf(0L) }
    var quickSkipCaptureActive by remember { mutableStateOf(false) }
    var quickSkipCaptureJob by remember { mutableStateOf<Job?>(null) }
    // Hidden-controls D-pad skip feedback: a transient chip + progress line so
    // the seek isn't invisible. Kept OUTSIDE showControls on purpose — showing
    // the transport would flip Left/Right from discrete skips into scrubber
    // nudges mid-sequence (dpadHorizontalSeek gates on !showControls).
    var skipSeekFeedback by remember { mutableStateOf<SkipSeekFeedback?>(null) }
    LaunchedEffect(skipSeekFeedback?.nonce) {
        if (skipSeekFeedback != null) {
            kotlinx.coroutines.delay(SKIP_FEEDBACK_HIDE_MS)
            skipSeekFeedback = null
        }
    }
    val startupStallDetector = remember { PlaybackStartupStallDetector() }
    val postResumeStallDetector = remember { PostResumeVideoStallDetector() }
    var dvSanitizerReported by remember { mutableStateOf(false) }
    var pictureInPictureVideoWidth by remember { mutableStateOf(16) }
    var pictureInPictureVideoHeight by remember { mutableStateOf(9) }
    var nextUpVideoBounds by remember { mutableStateOf<Rect?>(null) }
    var playerRootBounds by remember { mutableStateOf<Rect?>(null) }
    var pictureInPictureSourceRect by remember { mutableStateOf<Rect?>(null) }

    // Watch Party binding. Built once per roomId; null for solo playback.
    // The process RoomSession owns the room socket; this screen owns only its
    // playback binding, and disposing it never leaves the room.
    val watchParty = rememberTvWatchParty(roomId, viewModel)
    // This member's unanswered room seek: skips build on it and the timeline holds on it.
    val roomPendingSeekSeconds by remember(watchParty) {
        watchParty?.playback?.pendingSeekSeconds ?: kotlinx.coroutines.flow.MutableStateFlow<Double?>(null)
    }.collectAsState()
    val roomSnapshot: RoomSnapshot? = watchParty?.playback?.room?.collectAsState()?.value
    // Back in a party opens the party panel over the retained player.
    var showPartyPanel by remember { mutableStateOf(false) }

    // Per-session playback control socket (admin remote control). Bound for the
    // lifetime of a sessionId; reconnects on its own and never interrupts
    // playback. Separate from the Watch Party room socket above.
    val playbackRealtimeClient: org.siloserver.silo.network.PlaybackRealtimeClient = koinInject()
    LaunchedEffect(state.sessionId) {
        val id = state.sessionId ?: return@LaunchedEffect
        TvPlaybackRealtimeController(
            sessionId = id,
            client = playbackRealtimeClient,
            viewModel = viewModel,
            scope = this, // cancelled when sessionId changes / screen leaves
            // Admin transport follows the room; Stop ends only this device's
            // engagement (the exit follows through remoteStopRequests).
            roomTransport = watchParty?.let { party ->
                { action -> party.onRemoteTransport(action, exit = viewModel::remoteStop) }
            },
        ).start()
    }

    // Connect a MediaController to the SiloPlaybackService. Async —
    // downstream effects gate on a non-null controller.
    var mediaController by remember { mutableStateOf<MediaController?>(null) }
    var mountedTransportNonce by remember { mutableStateOf<Long?>(null) }
    val playWhenReadyReconciliationGate = remember(mediaController, roomId) {
        PlayWhenReadyReconciliationGate()
    }
    val backendPlayer = sessionPlayer ?: mediaController
    val videoBackend = remember(backendPlayer, backendFactory) {
        backendPlayer?.let { player ->
            backendFactory.create(
                player = player,
            )
        }
    }
    // False until presets have been applied once for the current backend, so
    // only later capability changes wait for the route to settle.
    var trackPresetsApplied by remember(videoBackend) { mutableStateOf(false) }
    LaunchedEffect(videoBackend) {
        videoBackend?.let { backend ->
            viewModel.onBackendCapabilities(backend.capabilities)
        }
    }
    // A plan that promised the Dolby Vision Profile 8 base-layer route is
    // only valid while an ordinary HEVC decoder is reading the stream. The
    // renderer reports the decoder it actually opened; anything else becomes
    // a typed replan rather than an unverified presentation.
    LaunchedEffect(videoBackend) {
        val backend = videoBackend ?: return@LaunchedEffect
        backend.baseLayerDecoderMismatch.collect { decoderName ->
            if (decoderName == null) return@collect
            val mountNonce = mountedTransportNonce ?: return@collect
            val plan = viewModel.uiState.value.playbackPlan
            viewModel.onUnsupportedPlayback(
                org.siloserver.silo.common.player.Playability.DvBaseLayerDecoderUnavailable(
                    decoderName = decoderName,
                    baseRange = plan?.source?.hdrFormat.orEmpty(),
                ),
                mountNonce,
            )
        }
    }
    var staleCastLaunch by remember(castLaunchId) { mutableStateOf(false) }
    TvSiloCastPlayerRegistration(
        siloCastReceiver = siloCastReceiver,
        viewModel = viewModel,
        contentId = contentId,
        castLaunchId = castLaunchId,
        onStaleCastLaunch = { staleCastLaunch = true },
        watchParty = watchParty,
        mediaController = mediaController,
        playbackSpeed = playbackSpeed,
        subtitleDelayMs = subtitleDelayMs,
        hdrEnabled = hdrEnabled,
        subtitleAppearance = subtitleAppearance,
    )
    /**
     * The one terminal exit. It leaves the Watch Party when [leaveRoom]
     * (explicit host-close paths depart first; leaving is idempotent). Host
     * Stop and an ended party exit without leaving: the first keeps the
     * membership for the lobby, the second has nothing left to leave.
     *
     * Lambdas rather than local functions: every caller captures one value
     * instead of the exit's dependencies, which keeps this composable's
     * method within ART's JIT limit.
     */
    val exitPlayer: (Boolean, (() -> Unit)?) -> Unit = { leaveRoom, destination ->
        if (!exitRequested) {
            exitRequested = true
            if (leaveRoom) watchParty?.leave()
            mediaController?.let { controller ->
                viewModel.stopSessionForExitAsync(
                    positionMs = controller.currentPosition,
                    durationMs = controller.duration.coerceAtLeast(0L),
                )
                controller.pause()
                controller.stop()
                controller.clearMediaItems()
            } ?: viewModel.stopSessionForExitAsync()
            (destination ?: latestOnExit)()
        }
    }
    val stopPlaybackAndExit = { exitPlayer(true, null) }
    val latestOnPlayOnDeckItem by rememberUpdatedState(onPlayOnDeckItem)
    val latestOnStaleCastLaunch by rememberUpdatedState(onStaleCastLaunch)
    // The phone's launch went stale just before this player registered. The
    // callback checks this player is still on top right before stopping what
    // it started, so a newer launch's player is never stopped or popped.
    LaunchedEffect(staleCastLaunch) {
        if (staleCastLaunch) latestOnStaleCastLaunch { exitPlayer(false) {} }
    }
    // A remote "stop"/"terminate" command tears the screen down like a Back press.
    // An administrator's stop, or the server's end of a session paused too
    // long, also says why, once: a 410 for the same stop arriving after the
    // command finds the exit already under way.
    LaunchedEffect(Unit) {
        viewModel.remoteStopRequests.collect { notice ->
            if (notice != null && !exitRequested) {
                Toast.makeText(context, notice.text(context), Toast.LENGTH_LONG).show()
            }
            stopPlaybackAndExit()
        }
    }
    val latestOnReturnToWatchPartyLobby by rememberUpdatedState(onReturnToWatchPartyLobby)
    val latestOnWatchPartyEnded by rememberUpdatedState(onWatchPartyEnded)
    if (watchParty != null && roomId != null) {
        TvWatchPartyEffects(
            watchParty = watchParty,
            roomId = roomId,
            viewModel = viewModel,
            player = mediaController,
            onReturnToLobby = { exitPlayer(false) { latestOnReturnToWatchPartyLobby(roomId) } },
            onPartyEnded = { exitPlayer(false) { latestOnWatchPartyEnded() } },
        )
    }
    // Members who may not seek get no intro pill: its only action is a seek.
    val canSeekInRoom = watchParty == null || roomTransportAuthorized(roomSnapshot, RoomTransportIntent.Seek)
    val canPlayPauseInRoom = watchParty == null ||
        roomTransportAuthorized(roomSnapshot, RoomTransportIntent.PlayPause)
    val visibleIntroSkipState = if (canSeekInRoom) introSkipState else IntroAutoSkipState.Hidden
    val latestIntroSkipState by rememberUpdatedState(visibleIntroSkipState)
    // After repeated stalls in a room: a one-line offer to step down the same
    // file's quality ladder, taken with OK while the transport is hidden.
    val qualityOffer = remember { TvWatchPartyQualityOfferState() }
    val lowerQuality = tvWatchPartyLowerQuality(
        watchParty = watchParty,
        offerState = qualityOffer,
        videoQualities = state.videoQualities,
        selectedFileResolution = state.selectedFileResolution,
    )
    val latestLowerQuality by rememberUpdatedState(lowerQuality)

    val qualityOfferVisible = lowerQuality != null &&
        !state.showControls && !state.hudOpen && !state.showNextUp
    val manualSkipTarget = tvManualMarkerSkipTarget(
        activeMarkerSkipTarget, canSeekInRoom, visibleIntroSkipState.isVisible,
        state.isLoading || state.error != null, qualityOfferVisible,
    )
    val latestManualSkipTarget by rememberUpdatedState(manualSkipTarget)
    // The intro, recap and credits skip pills and Next Up outrank the
    // buffering pill: it hides (its timer frozen) while any of them shows.
    // As displayed: in a room the intro pill shows only to members who may
    // seek, and the marker pill only when its own gates allow. The HUD shows
    // no pill, so the buffering pill waits there the same way. Picture in
    // picture is reported on its own below: an undo pill runs on unseen
    // there. Leaving the player otherwise pauses or closes it.
    val bufferingPillBlocked = visibleIntroSkipState.isVisible || manualSkipTarget != null ||
        state.showNextUp || state.hudOpen
    LaunchedEffect(bufferingPillBlocked) {
        viewModel.onOtherPillDisplayed(bufferingPillBlocked)
    }
    LaunchedEffect(isInPictureInPictureMode) {
        viewModel.onPlayerViewHiddenChanged(isInPictureInPictureMode)
    }
    val latestRoomSnapshot by rememberUpdatedState(roomSnapshot)
    val latestShowPartyPanel by rememberUpdatedState(showPartyPanel)
    val latestShowQuickSubtitlePicker by rememberUpdatedState(showQuickSubtitlePicker)
    val selectTvSubtitle: (SubtitleIdentity) -> Unit = { identity ->
        subtitleFocusedStableId = tvSubtitleOptionStableId(identity)
        viewModel.selectSubtitleOption(identity)
    }
    fun applyQuickSubtitlePickerExit(exit: TvQuickSubtitlePickerExit) {
        val chrome = tvQuickSubtitlePickerChromeState(exit)
        showQuickSubtitlePicker = chrome.pickerVisible
        viewModel.setControlsVisible(chrome.controlsVisible)
    }
    val labelResources = tvLabelResources()
    val subtitlePresentation = buildTvSubtitleHudPresentation(
        options = buildTvSubtitleHudOptions(
            subtitleUrls = state.subtitleUrls,
            subtitleTracks = state.subtitleTracks,
            resources = labelResources,
        ),
        committedIdentity = state.committedSubtitleIdentity,
        pendingIdentity = state.pendingSubtitleIdentity,
        hudOpen = state.hudOpen || showQuickSubtitlePicker,
        focusedStableId = subtitleFocusedStableId,
        resources = labelResources,
        onSelect = selectTvSubtitle,
        onFocused = { stableId -> subtitleFocusedStableId = stableId },
    )

    fun requestIdleOverlayFocus(target: TvIdleOverlayFocusTarget) {
        idleOverlayFocusRequest = TvIdleOverlayFocusRequest(
            target = target,
            nonce = idleOverlayFocusRequest.nonce + 1,
        )
    }

    fun handleIntroPromptSelect(): Boolean {
        val playerState = viewModel.uiState.value
        if (!latestIntroSkipState.isVisible) return false
        // The controller decides where Select goes — the intro's end for the
        // `ask` offer, its start for `always`'s undo — and resolves the intro.
        // In a room the pill only shows to members who may seek, and its Skip
        // is a room seek; permission is checked BEFORE resolving, so a refused
        // press leaves the pill (and the intro) exactly as it was.
        if (watchParty != null) {
            if (!watchParty.canSeek()) return true
            val target = viewModel.onSelectIntroPrompt() ?: return false
            watchParty.seek(target)
        } else {
            val soloTarget = viewModel.onSelectIntroPrompt() ?: return false
            viewModel.seekImmediate(soloTarget)
        }
        // The pill unmounts with the intro state, taking its focus with it, so
        // aim at the scrubber (where Down from the pill goes). Only with the
        // controls up: otherwise the overlay owning the scrubber isn't composed.
        if (playerState.showControls) {
            requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Scrubber)
        }
        return true
    }

    // Root Select while the buffering pill shows: the action that has focus,
    // so "Keep quality" works, else the pill's primary action.
    fun handleBufferingSelect(): Boolean = when (bufferingPillFocusedAction) {
        TvBufferingPillAction.Lower -> {
            viewModel.onBufferingLower()
            true
        }
        TvBufferingPillAction.Keep -> {
            viewModel.onBufferingKeep()
            true
        }
        TvBufferingPillAction.Restore -> {
            viewModel.onBufferingRestore()
            true
        }
        null -> viewModel.onBufferingSelectPrimary()
    }

    // A pill takes its focus with it when it hides. Aim where the intro
    // pill's dismissal does: the scrubber with the controls up, otherwise the
    // player root, which must own focus while the overlay is hidden.
    suspend fun refocusAfterPillHides() {
        if (viewModel.uiState.value.showControls) {
            requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Scrubber)
        } else {
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = rootFocus::requestFocus,
                isFocused = { playerRootHasFocus },
            )
        }
    }
    var bufferingPillHeldFocus by remember { mutableStateOf(false) }
    LaunchedEffect(bufferingPill.isVisible) {
        if (bufferingPill.isVisible || !bufferingPillHeldFocus) return@LaunchedEffect
        bufferingPillHeldFocus = false
        refocusAfterPillHides()
    }
    // The same for the skip pills: one that times out or leaves its range
    // while focused would otherwise strand focus with the controls up, where
    // Left/Right then do nothing (silo-android#926). Tracked per pill, since
    // the intro pill can hand straight over to the recap or credits pill.
    val refocusAfterSkipPillHides: suspend () -> Unit = {
        // The HUD and Up Next replace the pills and own focus themselves.
        val current = viewModel.uiState.value
        if (!current.hudOpen && !current.showNextUp) refocusAfterPillHides()
    }
    val onIntroPillFocusChanged = rememberRefocusWhenPillHides(
        visible = visibleIntroSkipState.isVisible,
        refocus = refocusAfterSkipPillHides,
    )
    val onMarkerPillFocusChanged = rememberRefocusWhenPillHides(
        visible = manualSkipTarget != null,
        refocus = refocusAfterSkipPillHides,
    )
    val onBufferingPillFocusChanged: (TvBufferingPillAction?) -> Unit = remember(viewModel) {
        { action ->
            bufferingPillFocusedAction = action
            if (action != null) {
                bufferingPillHeldFocus = true
            } else if (viewModel.bufferingPill.value.isVisible) {
                // Focus moved off a pill that stays up (or a menu covered it).
                bufferingPillHeldFocus = false
            }
        }
    }

    fun handleManualMarkerSelect() {
        val current = viewModel.uiState.value
        val target = markerSkipTarget(current.position, current.markerTimeline) ?: return
        if (watchParty != null) {
            if (!watchParty.canSeek()) return
            watchParty.seek(target.endSeconds)
        } else {
            viewModel.seekImmediate(target.endSeconds)
        }
        if (current.showControls) requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Scrubber)
    }

    fun armQuickSkipCapture() {
        quickSkipCaptureJob?.cancel()
        quickSkipCaptureGeneration = if (quickSkipCaptureGeneration == Long.MAX_VALUE) {
            1L
        } else {
            quickSkipCaptureGeneration + 1L
        }
        val generation = quickSkipCaptureGeneration
        quickSkipCaptureActive = true
        quickSkipCaptureJob = cleanPlaybackSeekScope.launch {
            delay(CLEAN_QUICK_SKIP_CAPTURE_MS)
            if (quickSkipCaptureGeneration == generation) {
                quickSkipCaptureActive = false
                quickSkipCaptureJob = null
            }
        }
    }

    fun performRelativeSeek(
        deltaMs: Long,
        snapshot: RoomSnapshot?,
        revealControls: Boolean,
        captureQuickSkipBurst: Boolean = false,
    ): Boolean {
        val controller = mediaController ?: return true
        val playerState = viewModel.uiState.value
        val duration = playerState.duration.takeIf { it > 0.0 }
            ?: if (playerState.playbackPlan == null) controller.duration / 1000.0 else 0.0
        val targetSec = if (watchParty == null) {
            viewModel.onSkipBy(deltaMs / 1000.0)
        } else {
            // Presses inside the room's round trip build on the last request,
            // not on the position the player has not left yet.
            (watchParty.playback.relativeSeekOrigin(playerState.position) + deltaMs / 1000.0)
                .coerceAtLeast(0.0)
                .let { if (duration > 0.0) it.coerceAtMost(duration) else it }
        }
        // In a room the skip is a request; a refused one changes nothing here
        // and the room's notice explains why.
        if (watchParty != null && !watchParty.seek(targetSec)) return true
        if (revealControls) {
            if (!playerState.showControls) {
                requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Scrubber)
            }
            viewModel.setControlsVisible(true)
        }
        // The chip runs on BOTH paths. Revealing the transport shows where the
        // playhead landed but not that it moved, nor by how much — a solitary
        // press reads as the bar twitching. Room seeks commit per press with no
        // accumulator, so there the per-press delta IS the total.
        val burstDeltaSec = viewModel.quickSkipBurstOriginSec
            ?.takeIf { watchParty == null }
            ?.let { targetSec - it }
            ?: (deltaMs / 1000.0)
        skipSeekFeedback = SkipSeekFeedback(
            deltaSeconds = burstDeltaSec.roundToInt(),
            targetSec = targetSec,
            durationSec = duration.coerceAtLeast(0.0),
            nonce = (skipSeekFeedback?.nonce ?: 0) + 1,
        )
        if (captureQuickSkipBurst && watchParty == null) {
            armQuickSkipCapture()
        }
        return true
    }

    // The scrubber's tap skip, shared with the skip pills.
    fun overlaySkip(direction: Int) {
        if (!canSeekInRoom) return
        performRelativeSeek(
            if (direction < 0) -resolvedSkipBackMs() else resolvedSkipForwardMs(),
            roomSnapshot,
            revealControls = true,
        )
    }

    fun clearPendingCleanSeekPress() {
        cleanSeekHoldJob?.cancel()
        cleanSeekHoldJob = null
        pendingCleanSeekDirection = 0
        pendingCleanSeekBecameHold = false
        pendingCleanSeekAllowsHold = false
    }

    fun stopCleanPlaybackSeek() {
        cleanSeekTickJob?.cancel()
        cleanSeekTickJob = null
        cleanSeekRampJob?.cancel()
        cleanSeekRampJob = null
        cleanSeekRate = 0
        cleanSeekAdjustmentDirection = 0
        cleanSeekAdjustmentRepeated = false
        clearPendingCleanSeekPress()
    }

    fun beginCleanPlaybackSeek(direction: Int, snapshot: RoomSnapshot?) {
        pendingCleanSeekBecameHold = true
        if (cleanSeekRate != 0 || mediaController == null) return
        if (watchParty != null && !watchParty.canSeek()) {
            // Guests never seek: say so instead of scanning a preview nobody can commit.
            val denied = org.siloserver.silo.watchtogether.RoomPlaybackNotice.Denied(RoomTransportIntent.Seek)
            viewModel.showPlayerMessage(
                org.siloserver.silo.common.player.watchparty.watchPartyNoticeText(denied),
                textRes = org.siloserver.silo.common.player.watchparty.watchPartyNoticeRes(denied),
            )
            return
        }

        skipSeekFeedback = null
        quickSkipCaptureJob?.cancel()
        quickSkipCaptureJob = null
        quickSkipCaptureActive = false
        cleanSeekPreviewSec = (
            watchParty?.playback?.relativeSeekOrigin(viewModel.uiState.value.position)
                ?: viewModel.uiState.value.position
            ).coerceAtLeast(0.0)
        val sign = if (direction < 0) -1 else 1
        cleanSeekRate = TvSeekRateLadder.BASE_RATE * sign

        cleanSeekTickJob?.cancel()
        cleanSeekTickJob = cleanPlaybackSeekScope.launch {
            var lastTickAt = SystemClock.elapsedRealtime()
            while (isActive && cleanSeekRate != 0) {
                val now = SystemClock.elapsedRealtime()
                cleanSeekPreviewSec = advanceCleanPlaybackSeekPreview(
                    previewSec = cleanSeekPreviewSec,
                    durationSec = viewModel.uiState.value.duration,
                    rate = cleanSeekRate,
                    elapsedMillis = now - lastTickAt,
                )
                lastTickAt = now
                delay(TvSeekRateLadder.TICK_MILLIS)
            }
        }

        // Sustained ramp, Apple `startHoldSeekAutoRamp`: 1 → 2 → 4 → 8 on a
        // 1.2s beat, then the viewer taps to go faster. Each step only fires
        // while the rate is still the one the previous step left, so a tap
        // in the meantime (which is the viewer driving) wins.
        cleanSeekRampJob?.cancel()
        cleanSeekRampJob = cleanPlaybackSeekScope.launch {
            var previous = TvSeekRateLadder.BASE_RATE * sign
            for (magnitude in TvSeekRateLadder.rampRates) {
                delay(TvSeekRateLadder.RAMP_STEP_MILLIS)
                if (cleanSeekRate != previous) return@launch
                cleanSeekRate = magnitude * sign
                previous = cleanSeekRate
            }
        }
    }

    // Left/Right on a skip pill with the controls up (while they're hidden the
    // remote bridge takes them first) seek as with the controls hidden: a tap
    // skips by the seek interval, a hold starts the hold seek. Focus stays on
    // the pill; if the seek takes it away, focus moves on with it.
    fun handleSkipPillSeek(direction: Int, hold: Boolean) {
        // The pill can outlive the picture (an error, a reload); there the
        // remote does nothing, as in the bridge, rather than move the resume point.
        val current = viewModel.uiState.value
        if (current.streamUrl == null || current.isLoading || current.error != null || current.awaitingFirstFrame) return
        if (hold) beginCleanPlaybackSeek(direction, latestRoomSnapshot) else overlaySkip(direction)
    }

    fun beginCleanSeekPress(direction: Int, allowsHold: Boolean) {
        cleanSeekHoldJob?.cancel()
        pendingCleanSeekGeneration = if (pendingCleanSeekGeneration == Long.MAX_VALUE) {
            1L
        } else {
            pendingCleanSeekGeneration + 1L
        }
        val generation = pendingCleanSeekGeneration
        pendingCleanSeekDirection = direction
        pendingCleanSeekBecameHold = false
        pendingCleanSeekAllowsHold = allowsHold
        cleanSeekHoldJob = if (allowsHold) {
            cleanPlaybackSeekScope.launch {
                delay(CLEAN_SEEK_HOLD_THRESHOLD_MS)
                if (pendingCleanSeekGeneration == generation &&
                    pendingCleanSeekDirection == direction &&
                    !viewModel.uiState.value.showControls &&
                    !viewModel.uiState.value.showNextUp
                ) {
                    beginCleanPlaybackSeek(direction, latestRoomSnapshot)
                }
            }
        } else {
            null
        }
    }

    fun finishCleanSeekPress(
        direction: Int,
        pressDurationMs: Long,
        snapshot: RoomSnapshot?,
    ): Boolean {
        if (pendingCleanSeekDirection != direction) return true
        if (!pendingCleanSeekBecameHold &&
            shouldEnterCleanPlaybackSeekHold(pendingCleanSeekAllowsHold, pressDurationMs)
        ) {
            // Coroutine dispatch can be delayed under UI load. Classify from
            // the event timestamps as a fallback so a real 300ms hold never
            // degrades into an accidental quick skip.
            beginCleanPlaybackSeek(direction, snapshot)
        }
        val becameHold = pendingCleanSeekBecameHold
        clearPendingCleanSeekPress()
        if (!becameHold) {
            performRelativeSeek(
                deltaMs = if (direction < 0) -resolvedSkipBackMs() else resolvedSkipForwardMs(),
                snapshot = snapshot,
                revealControls = true,
                captureQuickSkipBurst = true,
            )
        }
        return true
    }

    fun adjustCleanPlaybackSeek(adjustment: Int) {
        cleanSeekRampJob?.cancel()
        cleanSeekRampJob = null
        cleanSeekRate = adjustedCleanPlaybackSeekRate(
            currentRate = cleanSeekRate,
            adjustment = adjustment,
        )
    }

    fun commitCleanPlaybackSeek(snapshot: RoomSnapshot?) {
        val targetSec = cleanSeekPreviewSec
        stopCleanPlaybackSeek()
        if (watchParty != null) {
            watchParty.seek(targetSec)
        } else {
            viewModel.seekImmediate(targetSec)
        }
        requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Scrubber)
        viewModel.setControlsVisible(true)
    }

    DisposableEffect(context) {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, SiloPlaybackService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        future.addListener(
            {
                if (future.isDone && !future.isCancelled) {
                    mediaController = runCatching { future.get() }.getOrNull()
                }
            },
            MoreExecutors.directExecutor(),
        )
        onDispose {
            // Stop + clear the service player before releasing the controller.
            // Releasing alone only disconnects this client; the session player in
            // SiloPlaybackService keeps running (background playback after
            // leaving the screen). MainTvActivity declares configChanges, so this
            // dispose only fires on a real screen exit, not a config change.
            // Mirrors phone PlayerScreen's dispose.
            mediaController?.let { controller ->
                runCatching {
                    controller.pause()
                    controller.stop()
                    controller.clearMediaItems()
                }
                controller.release()
            }
            mediaController = null
            if (!future.isDone) future.cancel(true)
        }
    }

    // More-specific overlays register their own BackHandlers later in the
    // composition and therefore run first. This screen callback owns the
    // remaining player-state ladder on Android 16, where KEYCODE_BACK is no
    // longer dispatched to apps targeting API 36.
    BackHandler {
        TvFocusLog.d {
            "player BackHandler hudOpen=${state.hudOpen} showControls=${state.showControls} " +
                "scrubbing=${state.isScrubbing} quickSubs=$showQuickSubtitlePicker " +
                "cleanSeek=$cleanSeekRate paused=${state.isPaused}"
        }
        when {
            cleanSeekRate != 0 -> stopCleanPlaybackSeek()
            state.isScrubbing -> viewModel.cancelScrub()
            // Below the seek/scrub entries deliberately: a Back during a scrub
            // belongs to the scrub. Above the overlays because the countdown is
            // the most transient thing on screen. Handled HERE and not only in
            // the legacy key bridge — on API 36 Back never reaches
            // dispatchKeyEvent, so a countdown Back would otherwise fall
            // through to hiding the controls or exiting the player.
            latestIntroSkipState.isVisible -> viewModel.onDismissIntroPrompt()
            // Same rank as the intro pill, while it is on screen (the HUD and
            // Up Next do not compose it). Falls through when the pill went
            // away first and did not consume the press.
            bufferingPill.isVisible && !state.hudOpen && !state.showNextUp &&
                viewModel.onBufferingBack() -> Unit
            lowerQuality != null && !state.showControls -> qualityOffer.dismissed = true
            showQuickSubtitlePicker -> showQuickSubtitlePicker = false
            // On the Up-Next overlay, Back exits the player (matches tvOS, where
            // the Up-Next "Back" button dismisses the whole player).
            state.showNextUp -> stopPlaybackAndExit()
            state.hudOpen -> viewModel.closeHUD()
            showPartyPanel -> showPartyPanel = false
            // While PLAYING, Back steps controls -> hidden before exiting.
            // While PAUSED, hiding controls would just strand a frozen frame,
            // so Back falls through to the exit (or room-leave) flow instead —
            // Apple parity (silo-apple f12a928).
            state.showControls && !state.isPaused -> viewModel.setControlsVisible(false)
            // In a party: Back opens the party panel over the retained
            // player (Leave, and for the host Stop and End). Never an exit.
            watchParty != null -> showPartyPanel = true
            else -> {
                stopPlaybackAndExit()
            }
        }
    }

    DisposableEffect(viewModel, watchParty) {
        // The downTime of the Back press a pill answered. The rest of that
        // press is the pill's, even after the hidden pill has recomposed: its
        // UP must not reach the transport's Back below.
        var pillBackDownTime = -1L
        val handler: (KeyEvent) -> Boolean = handler@{ event ->
            val playerState = viewModel.uiState.value
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                TvFocusLog.d {
                    "player bridge BACK action=${event.action} hudOpen=${playerState.hudOpen} " +
                        "showControls=${playerState.showControls} paused=${playerState.isPaused} " +
                        "quickSubs=$latestShowQuickSubtitlePicker cleanSeek=$cleanSeekRate"
                }
                if (event.downTime == pillBackDownTime) {
                    if (event.action == KeyEvent.ACTION_UP) pillBackDownTime = -1L
                    return@handler true
                }
            }
            // Stop leaves the player from every state, overlays and loading
            // included, so no Stop press can reach the Media3 session, whose
            // Player.stop() idles the player and leaves Play unable to resume.
            // In a party it opens the party panel, like Back: a local stop
            // would desync the room.
            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    if (watchParty != null) showPartyPanel = true else stopPlaybackAndExit()
                }
                return@handler true
            }
            // Until the item's first frame there are no controls to drive, so
            // the remote does nothing but Back (the BackHandler), as during the
            // session request.
            if (playerState.streamUrl == null || playerState.isLoading || playerState.error != null ||
                playerState.awaitingFirstFrame
            ) {
                return@handler false
            }
            val horizontalDirection = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> -1
                KeyEvent.KEYCODE_DPAD_RIGHT -> 1
                else -> 0
            }

            // Clean-playback seek owns the remote until Select commits or Back
            // cancels. The initial arrow's KeyUp only ends the physical hold;
            // it deliberately does not stop the persistent scan or its ramp.
            if (cleanSeekRate != 0) {
                if (pendingCleanSeekDirection != 0 && horizontalDirection != 0) {
                    if (event.action == KeyEvent.ACTION_UP &&
                        horizontalDirection == pendingCleanSeekDirection
                    ) {
                        clearPendingCleanSeekPress()
                    }
                    return@handler true
                }
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT,
                    -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) {
                                    cleanSeekAdjustmentDirection = horizontalDirection
                                    cleanSeekAdjustmentRepeated = false
                                } else if (cleanSeekAdjustmentDirection == horizontalDirection) {
                                    cleanSeekAdjustmentRepeated = true
                                }
                            }
                            KeyEvent.ACTION_UP -> {
                                val pressDurationMs =
                                    (event.eventTime - event.downTime).coerceAtLeast(0L)
                                val wasTap = cleanSeekAdjustmentDirection == horizontalDirection &&
                                    isCleanPlaybackSeekAdjustmentTap(
                                        repeated = cleanSeekAdjustmentRepeated,
                                        pressDurationMs = pressDurationMs,
                                    )
                                cleanSeekAdjustmentDirection = 0
                                cleanSeekAdjustmentRepeated = false
                                if (wasTap) adjustCleanPlaybackSeek(horizontalDirection)
                            }
                        }
                        return@handler true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER,
                    -> {
                        if (event.action == KeyEvent.ACTION_UP) {
                            commitCleanPlaybackSeek(latestRoomSnapshot)
                        }
                        return@handler true
                    }
                    KeyEvent.KEYCODE_BACK -> {
                        if (event.action == KeyEvent.ACTION_UP) {
                            stopCleanPlaybackSeek()
                        }
                        return@handler true
                    }
                    // Match Apple's focus sink: Up/Down do nothing during a
                    // persistent seek instead of moving focus underneath it.
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    -> return@handler true
                }
            }

            // A Down/Up pair that began while controls were hidden remains ours
            // until it is classified. Repeats are consumed; release before
            // 300ms becomes the normal -10/+30 quick-skip path.
            if (pendingCleanSeekDirection != 0 && horizontalDirection != 0) {
                return@handler if (event.action == KeyEvent.ACTION_UP) {
                    finishCleanSeekPress(
                        direction = horizontalDirection,
                        pressDurationMs = (event.eventTime - event.downTime).coerceAtLeast(0L),
                        snapshot = latestRoomSnapshot,
                    )
                } else {
                    true
                }
            }

            // Keep ownership briefly after revealing controls so another rapid
            // Down/Up pair still reaches TvPlayerViewModel.onSkipBy and extends
            // its 200ms trailing-edge accumulator. Once this window expires,
            // Left/Right falls through to the focused scrubber as normal.
            if (quickSkipCaptureActive && horizontalDirection != 0) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    beginCleanSeekPress(direction = horizontalDirection, allowsHold = false)
                }
                return@handler true
            }

            val action = tvPlayerRemoteKeyAction(
                keyCode = event.keyCode,
                action = event.action,
                repeatCount = event.repeatCount,
                // With the transport overlay or Up Next on screen, Left/Right
                // belong to Compose focus navigation, not seeking.
                dpadHorizontalSeek = !playerState.showControls && !playerState.showNextUp,
                // Same condition, different job: Down opens the HUD only from
                // clean playback. The HUD-open and modal cases never reach the
                // dispatch below — the guard beneath this call returns first.
                dpadDownOpensHud = !playerState.showControls && !playerState.showNextUp,
                metaState = event.metaState,
            )
            // Apple parity (TVPlayerControls.rearmAutoHideOnFocusMove): any key
            // activity while the overlay is up re-arms the 5s auto-hide so the
            // menu can't vanish out from under the user mid-navigation. Bumps
            // the visibility nonce only — the event still falls through.
            if (event.action == KeyEvent.ACTION_DOWN && playerState.showControls) {
                viewModel.setControlsVisible(true)
            }
            if (latestShowQuickSubtitlePicker ||
                playerState.hudOpen || latestShowPartyPanel ||
                // The Up-Next overlay is a focus-trapping Compose surface that
                // owns its own remote input (Play Now / Keep Watching / Back) —
                // don't let the transport bridge toggle play/pause underneath it.
                playerState.showNextUp
            ) {
                // While the Up-Next overlay is visible, swallow media Play/Pause
                // keys here so they can't reach Media3 / the system media-key
                // fallback and toggle playback underneath the countdown. The
                // overlay's own buttons (Play Now / Keep Watching) drive the
                // transition. D-pad and other keys still fall through (false) so
                // the overlay's focused buttons keep receiving navigation input.
                if (playerState.showNextUp &&
                    (action == TvPlayerRemoteKeyAction.PlayPause ||
                        action == TvPlayerRemoteKeyAction.ConsumeOnly)
                ) {
                    return@handler true
                }
                return@handler false
            }

            // Back takes the pill down and resolves the intro. Consumed so the
            // press cannot also exit playback; afterwards no pill is showing,
            // so a second Back behaves normally. Mirrors the BackHandler
            // ladder's priority: a scrub or clean seek owns Back first, so the
            // pill must not swallow it here on older Android and leave the
            // scrub running.
            if (latestIntroSkipState.isVisible &&
                event.keyCode == KeyEvent.KEYCODE_BACK &&
                cleanSeekRate == 0 &&
                !state.isScrubbing
            ) {
                // Both phases are consumed: a leaked ACTION_UP would reach the
                // activity's back dispatcher. The latch keeps the UP once the
                // pill has gone.
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    viewModel.onDismissIntroPrompt()
                    pillBackDownTime = event.downTime
                }
                return@handler true
            }

            // The buffering pill takes Back at the same rank: Keep quality on
            // the prompt, hide on the undo. The DOWN is consumed only when the
            // pill took it; the rest of the press stays with the pill, through
            // the latch once the pill has gone, so it cannot hide the controls
            // or reach the activity's back dispatcher.
            if (bufferingPill.isVisible &&
                event.keyCode == KeyEvent.KEYCODE_BACK &&
                cleanSeekRate == 0 &&
                !state.isScrubbing
            ) {
                if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return@handler true
                if (viewModel.onBufferingBack()) {
                    pillBackDownTime = event.downTime
                    return@handler true
                }
            }

            // D-pad directions deliberately do NOT touch the pill: the contract
            // says focus moves as normal and the timer keeps running, so the
            // viewer can look at the transport without losing the offer.

            // Except within the buffering prompt: with one of its actions
            // focused, Left/Right move between them (the pill keeps focus from
            // escaping sideways) instead of starting a clean-playback seek.
            if (horizontalDirection != 0 &&
                bufferingPill is BufferingQualityPill.Prompt &&
                bufferingPillFocusedAction != null
            ) {
                return@handler false
            }

            if (!playerState.showControls && !playerState.showNextUp && horizontalDirection != 0) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    beginCleanSeekPress(direction = horizontalDirection, allowsHold = true)
                }
                return@handler true
            }

            if (event.action == KeyEvent.ACTION_DOWN &&
                event.repeatCount == 0 &&
                latestIntroSkipState.isVisible &&
                // Only while the transport overlay is hidden: with controls up
                // a focused button owns Select — hijacking it here made every
                // OK press skip the intro for the whole intro window.
                !playerState.showControls &&
                event.keyCode in setOf(
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER,
                )
            ) {
                return@handler handleIntroPromptSelect()
            }

            if (latestManualSkipTarget != null && !playerState.showControls &&
                !playerState.isScrubbing && cleanSeekRate == 0 &&
                event.keyCode in setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)
            ) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) handleManualMarkerSelect()
                return@handler true
            }

            // The buffering pill, below the segment-skip pills that outrank
            // it, and likewise only while the transport is hidden. A focused
            // pill action takes Select here rather than through Compose: the
            // root's preview handler would reveal the controls on the press,
            // and their focus could land before the click did.
            if (event.action == KeyEvent.ACTION_DOWN &&
                event.repeatCount == 0 &&
                bufferingPill.isVisible &&
                !playerState.showControls &&
                event.keyCode in setOf(
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER,
                )
            ) {
                if (handleBufferingSelect()) return@handler true
            }

            // The lower-quality offer owns OK and Back while the transport is
            // hidden, like the intro pill.
            val offeredQuality = latestLowerQuality
            if (offeredQuality != null && !playerState.showControls && event.repeatCount == 0) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER,
                    -> {
                        if (event.action == KeyEvent.ACTION_DOWN) {
                            qualityOffer.dismissed = true
                            switchTvPlaybackQuality(viewModel, watchParty, offeredQuality.id)
                        }
                        return@handler true
                    }
                    KeyEvent.KEYCODE_BACK -> {
                        if (event.action == KeyEvent.ACTION_DOWN) qualityOffer.dismissed = true
                        return@handler true
                    }
                }
            }

            // Back while PLAYING with the transport overlay up: hide the
            // overlay HERE, at the key-dispatch bridge, before Compose's
            // focus system can eat the press as a button focus-deselection
            // (QA 2026-07-08: Back on a focused control deselected the button
            // instead of dismissing the overlay). Paused/room/dialog cases
            // stay with the BackHandler's stepping logic.
            if (event.keyCode == KeyEvent.KEYCODE_BACK &&
                playerState.showControls &&
                !playerState.isPaused &&
                !playerState.hudOpen &&
                !playerState.showNextUp &&
                !latestShowQuickSubtitlePicker &&
                !latestShowPartyPanel
            ) {
                if (event.action == KeyEvent.ACTION_UP) {
                    // While scrubbing, Back cancels the in-flight scrub (drop the
                    // preview, keep playing) rather than hiding the whole overlay.
                    if (playerState.isScrubbing) {
                        viewModel.cancelScrub()
                    } else {
                        viewModel.setControlsVisible(false)
                    }
                }
                return@handler true
            }

            when (action) {
                TvPlayerRemoteKeyAction.PlayPause -> {
                    // In a room every press goes to the room, which applies,
                    // refuses with a notice, or resumes a local hold.
                    if (watchParty != null) {
                        watchParty.togglePlayPause()
                    } else {
                        viewModel.onPlayPause()
                    }
                    viewModel.setControlsVisible(true)
                    requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Transport)
                    true
                }
                TvPlayerRemoteKeyAction.FocusTransport -> {
                    viewModel.setControlsVisible(true)
                    requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Transport)
                    true
                }
                TvPlayerRemoteKeyAction.SkipBack ->
                    performRelativeSeek(-resolvedSkipBackMs(), latestRoomSnapshot, revealControls = true)
                TvPlayerRemoteKeyAction.SkipForward ->
                    performRelativeSeek(resolvedSkipForwardMs(), latestRoomSnapshot, revealControls = true)
                TvPlayerRemoteKeyAction.OpenSettingsHud -> {
                    viewModel.setControlsVisible(true)
                    requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Transport)
                    requestLowerMenuSection(TvCinemaDockSection.Options)
                    true
                }
                TvPlayerRemoteKeyAction.OpenPlaybackHud -> {
                    viewModel.setControlsVisible(true)
                    requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Transport)
                    requestLowerMenuSection(
                        if (playerState.audioTracks.isNotEmpty()) {
                            TvCinemaDockSection.Audio
                        } else {
                            TvCinemaDockSection.Subtitles
                        },
                    )
                    true
                }
                // Handled above, before the overlay and loading guards.
                TvPlayerRemoteKeyAction.Stop,
                TvPlayerRemoteKeyAction.ConsumeOnly,
                -> true
                null -> {
                    if (
                        event.action == KeyEvent.ACTION_DOWN &&
                        event.keyCode != KeyEvent.KEYCODE_BACK &&
                        !playerState.showControls
                    ) {
                        viewModel.setControlsVisible(true)
                        requestIdleOverlayFocus(TvIdleOverlayFocusTarget.Transport)
                        true
                    } else {
                        false
                    }
                }
            }
        }
        TvPlayerRemoteKeyBridge.install(handler)
        onDispose { TvPlayerRemoteKeyBridge.clear(handler) }
    }

    // A subtitle or audio change that failed has to say so. Stage, validation,
    // commit, rollback and mount failures all populated subtitleFailureMessage
    // and nothing ever read it: "Applying…" simply vanished and the tick
    // returned to the previous track, which is indistinguishable from the
    // viewer having imagined pressing it. Audio replans share this adapter, so
    // they were equally silent.
    LaunchedEffect(state.subtitleFailureId) {
        val message = state.subtitleFailureMessage ?: return@LaunchedEffect
        // A catalog string a shared producer named, only while it still belongs to this message.
        val text = state.subtitleFailureRes?.takeIf { it.message == message }?.let { context.getString(it.res) }
            ?: context.resources.tvPlayerMessage(message)
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        viewModel.onSubtitleFailureShown(state.subtitleFailureId)
    }

    // Apply capability-aware track selection presets. Re-runs on HDMI
    // hot-plug / AVR power cycle so Atmos and DV stay preferred as the sink
    // reports them. Also re-runs when the user flips the HDR toggle in the
    // HUD so the new preference takes effect on the already-mounted player
    // (A.3d-hdr).
    LaunchedEffect(
        mediaController,
        videoBackend,
        audioCaps,
        state.preferredAudioLanguage,
        state.preferredTextLanguage,
        hdrEnabled,
        dolbyVisionEnabled,
        displayHdr,
    ) {
        val backend = videoBackend ?: return@LaunchedEffect
        // Let the audio route settle before asking media3 to reselect.
        //
        // A reselection is resolved by seeking the current media period, and
        // while an audio sink is being torn down and rebuilt there is no such
        // period — the seek then dereferences a null holder and kills playback
        // outright (MediaPeriodHolder.info in seekToCurrentPosition). A KVM
        // switching inputs produces exactly that: HDMI drops or returns, the
        // sink is rebuilt, and capabilities are re-reported mid-rebuild.
        //
        // Guarding by state cannot see this window — the player looks healthy
        // from here throughout, which is why two previous attempts (#182, #186)
        // did not help. Waiting does: this effect restarts on every capability
        // report, so route churn coalesces into a single application once the
        // reports stop. Only capability *changes* wait; the first application
        // for a backend still runs immediately, because startup track selection
        // must not be deferred.
        if (trackPresetsApplied) delay(TrackSelectionSettleMs)
        // With Dolby Vision off, drop DV profiles (except 5 — no watchable
        // base layer) so the DV MIME preference is not added and multi-track
        // content selects the HEVC/HDR10 variant. DolbyVisionPolicy is the
        // single decision source (Apple parity, silo-apple e9bd775).
        val effectiveDisplayHdr = displayHdr.copy(
            dolbyVisionProfiles = org.siloserver.silo.player.DolbyVisionPolicy.advertisableProfiles(
                displayHdr.dolbyVisionProfiles,
                org.siloserver.silo.player.DolbyVisionPolicy.Snapshot(dolbyVisionEnabled = dolbyVisionEnabled),
            ),
        )
        // Only a REAL application counts. The factory skips silently while the
        // player is idle or unmounted; letting that skip flip the flag would
        // reclassify the true first application as a "later capability change"
        // and defer startup track selection by the settle delay.
        if (backend.applyTrackSelection(
                audioCaps = audioCaps,
                displayHdr = effectiveDisplayHdr,
                preferredAudioLanguage = state.preferredAudioLanguage,
                preferredTextLanguage = state.preferredTextLanguage,
                hdrEnabled = hdrEnabled,
            )
        ) {
            trackPresetsApplied = true
        }
    }

    // HDR display-mode switching: attach the controller to the activity window
    // so we can drive `preferredDisplayModeId` when video size / frame rate
    // becomes known. Released on composition dispose.
    DisposableEffect(context) {
        (context as? Activity)?.let { hdrDisplayController.attach(it) }
        onDispose { hdrDisplayController.restore() }
    }

    // Hold the screen awake only while playback is actually advancing. The
    // flag used to be held for the life of the screen, which on a TV meant a
    // paused player suppressed the system screensaver indefinitely — a static
    // image parked on the panel for hours is exactly what burn-in protection
    // exists to prevent. Mirrors the phone player's gate (same user-visible
    // rule: pause long enough and the screensaver takes over, resume and the
    // screen is held again). Buffering counts as playing so a rebuffer at a
    // scene boundary cannot blank the screen mid-watch.
    val keepScreenAwake = !state.isPaused && (state.isPlaying || state.isBuffering)
    DisposableEffect(context, keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Lifecycle pausing — send pause to the service when we're backgrounded.
    // In a Watch Party leaving the foreground is a local hold instead: the
    // player pauses, nothing is reported or asked of the room, and the
    // membership survives. Coming back resyncs through the room binding.
    DisposableEffect(
        lifecycleOwner,
        mediaController,
        isInPictureInPictureMode,
        playWhenReadyReconciliationGate,
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> if (!isInPictureInPictureMode) {
                    if (watchParty != null) viewModel.holdRoomPlayback(TvRoomHold.Background)
                    mediaController?.let { controller ->
                        if (controller.playWhenReady) {
                            if (
                                playWhenReadyReconciliationGate
                                    .requestProgrammaticChange(false)
                            ) {
                                controller.pause()
                            }
                        }
                    }
                    // A TV/Fire TV can stop delivering lifecycle callbacks to
                    // the player while the process remains alive. Pausing
                    // alone leaves the 10s progress reporter heartbeating a
                    // dead server session indefinitely. Leave the player
                    // destination too: the session cannot be resumed after
                    // teardown, and keeping this route mounted would show a
                    // stopped/black player when the activity resumes.
                    //
                    // Not in a Watch Party: the room needs this session, and
                    // backgrounding must never leave the room.
                    if (event == Lifecycle.Event.ON_STOP && !exitRequested && watchParty == null) {
                        stopPlaybackAndExit()
                    }
                }
                Lifecycle.Event.ON_RESUME -> if (watchParty != null) {
                    viewModel.releaseRoomPlayback(TvRoomHold.Background)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Preflight listener — falls back to a transcoded stream if the selected
    // Tracks can't be direct-played (DV P7, TrueHD without passthrough, …).
    // The preflight listener is keyed on the controller and outlives engine
    // swaps; read the service player at error time, not at registration.
    val latestServicePlayerForErrors = rememberUpdatedState(sessionPlayer)
    DisposableEffect(mediaController) {
        val controller = mediaController
        if (controller == null) {
            onDispose { }
        } else {
            val preflight = PlaybackPreflightListener(
                detector = capabilityDetector,
                onUnsupported = { verdict ->
                    mountedTransportNonce?.let { mountNonce ->
                        viewModel.onUnsupportedPlayback(verdict, mountNonce)
                    }
                },
                onError = { error ->
                    viewModel.onPlayerError(
                        error,
                        servicePlayer = latestServicePlayerForErrors.value,
                        transportMountNonce = mountedTransportNonce,
                    )
                },
                forceHdrPassthrough = { viewModel.forceHdrPassthrough.value },
                plannedRoute = {
                    val plan = viewModel.uiState.value.playbackPlan
                    org.siloserver.silo.common.player.plannedVideoRouteFor(
                        decisionReason = plan?.decisionTrace?.firstOrNull(),
                        effectiveDynamicRange = plan?.source?.hdrFormat,
                        clientTransformations = plan?.executableMedia3ClientTransformations().orEmpty(),
                    )
                },
            )
            controller.addListener(preflight)
            onDispose { controller.removeListener(preflight) }
        }
    }

    // MediaController's first-frame callback has no media identity. Read the
    // immutable mount token from the ExoPlayer analytics event instead so a
    // queued predecessor callback cannot complete the successor transition.
    DisposableEffect(sessionPlayer) {
        val player = sessionPlayer as? ExoPlayer
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : AnalyticsListener {
                override fun onRenderedFirstFrame(
                    eventTime: AnalyticsListener.EventTime,
                    output: Any,
                    renderTimeMs: Long,
                ) {
                    val mountToken = eventTime.videoMountToken() ?: return
                    if (mountToken != viewModel.uiState.value.transportMountNonce) return
                    pictureShown = true
                    startupStallDetector.onFirstFrameRendered()
                    postResumeStallDetector.onFirstFrameRendered()
                    viewModel.onFirstVideoFrameRendered(mountToken)
                }

                // Audio renders no frame, so a mount with audio and no video
                // ends its first load when it plays. A video mount waits for
                // its frame: audio can start ahead of a wedged video decoder.
                override fun onIsPlayingChanged(eventTime: AnalyticsListener.EventTime, isPlaying: Boolean) {
                    if (!isPlaying) return
                    val mountToken = eventTime.videoMountToken() ?: return
                    val tracks = player.currentTracks
                    if (tracks.containsType(C.TRACK_TYPE_VIDEO) || !tracks.containsType(C.TRACK_TYPE_AUDIO)) return
                    viewModel.onAudioOnlyPlaybackStarted(mountToken)
                }
            }
            player.addAnalyticsListener(listener)
            // The buffering-quality adapter hears the in-process player.
            val detachBuffering = viewModel.bufferingQualityAdapter.attach(player)
            onDispose {
                player.removeAnalyticsListener(listener)
                detachBuffering()
            }
        }
    }

    // Player listener → ViewModel. Pushes play/pause state, refreshes the
    // track menu state on track changes, and drives HDMI display-mode
    // switching on video size changes.
    DisposableEffect(
        mediaController,
        state.effectiveFrameRate,
        playWhenReadyReconciliationGate,
    ) {
        val controller = mediaController
        if (controller == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    val provenance = playWhenReadyReconciliationGate
                        .onPlayWhenReadyChanged(playWhenReady, reason)
                    provenance.followUpProgrammaticValue?.let { controller.playWhenReady = it }
                    val party = watchParty ?: return
                    // Audio focus loss and a noisy route are local holds:
                    // nothing is sent to the room.
                    if (!playWhenReady &&
                        (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                            reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)
                    ) {
                        party.sample(controller)
                        viewModel.holdRoomPlayback(TvRoomHold.AudioFocus)
                        return
                    }
                    if (!provenance.shouldReconcile) {
                        party.sample(controller)
                        return
                    }
                    // A deliberate MediaSession play/pause: the room decides,
                    // and the player goes back to its room-applied state now.
                    val restore = party.onExternalPlayWhenReady(playWhenReady)
                    if (controller.playWhenReady != restore &&
                        playWhenReadyReconciliationGate.requestProgrammaticChange(restore)
                    ) {
                        controller.playWhenReady = restore
                    }
                    // Sample only after the restore (the controller masks it
                    // at once), so a report never carries the outside change.
                    party.sample(controller)
                }

                override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                    watchParty?.sample(controller)
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    val party = watchParty ?: return
                    // A seek this screen did not issue (notification, headset,
                    // MediaSession seek back/forward, any other controller).
                    // Mounts replace the item and never arrive as a seek.
                    if (reason == Player.DISCONTINUITY_REASON_SEEK &&
                        oldPosition.mediaItemIndex == newPosition.mediaItemIndex
                    ) {
                        party.onSeekDiscontinuity(oldPosition.positionMs, newPosition.positionMs)
                    }
                    // Restoring an outside seek marks it pending before the
                    // room can observe the unaccepted target.
                    party.sample(controller)
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    watchParty?.sample(controller)
                    viewModel.onPlayingChanged(isPlaying)
                    val live = viewModel.uiState.value
                    val key = live.sessionId?.let { sessionId ->
                        mountedPlaybackKey(sessionId, live.streamUrl, live.playbackPlan, live.transportMountNonce)
                    }
                    if (key != null) {
                        val rendered = (activePlayerHolder.player.value as? androidx.media3.exoplayer.ExoPlayer)
                            ?.videoDecoderCounters?.renderedOutputBufferCount
                        postResumeStallDetector.onIsPlayingChanged(
                            sessionKey = key,
                            isPlaying = isPlaying,
                            nowMs = SystemClock.elapsedRealtime(),
                            currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                            renderedOutputBufferCount = rendered,
                        )
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    // Readiness is evaluated on every signal that can mean
                    // playable media, not only on the sampling tick.
                    watchParty?.sample(controller)
                    // Buffering during normal playback flips the centered
                    // spinner. This complements the lifecycle's Reconnecting
                    // state which the player can't observe (server-outage
                    // probe loop runs out-of-band).
                    viewModel.onBufferingChanged(playbackState == Player.STATE_BUFFERING)
                    // F2 fallback: if the stream ends without a credits marker
                    // having fired the trigger, auto-advance / prompt now.
                    // A deliberate exit also stops the controller, which can
                    // report STATE_ENDED before navigation completes; ignore
                    // that teardown signal so the Up-Next surface does not
                    // briefly flash over the leaving player.
                    if (playbackState == Player.STATE_ENDED && !exitRequested) {
                        viewModel.onApproachingEnd(videoEnded = true)
                    }
                }
                override fun onTracksChanged(tracks: Tracks) {
                    val audio = extractTrackEntries(tracks, C.TRACK_TYPE_AUDIO)
                    val subtitle = extractTrackEntries(tracks, C.TRACK_TYPE_TEXT)
                    val video = extractTrackEntries(tracks, C.TRACK_TYPE_VIDEO)
                    // Quality is a server-transcode ladder built by the VM at
                    // session load (tvOS parity), not the adaptive variants.
                    viewModel.onTracksChanged(audio, subtitle, video)
                    // Read the live tracks, not the event's: a callback queued
                    // before a remount still describes the outgoing item.
                    if (controller.currentTracks.groups.any { it.type == C.TRACK_TYPE_TEXT && it.isSelected }) {
                        viewModel.onMountedSubtitleSelected()
                    }
                }
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    // MediaController doesn't expose ExoPlayer's `videoFormat`
                    // accessor, so read the frame rate off the currently
                    // selected video track in `currentTracks`. That's the
                    // same signal — `Format.frameRate` flows through both.
                    val mediaFrameRate = controller.currentTracks.groups
                        .firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
                        ?.let { g ->
                            val mg = g.mediaTrackGroup
                            if (mg.length > 0) mg.getFormat(0).frameRate else 0f
                        } ?: 0f
                    val frameRate = mediaFrameRate
                        .takeIf { it.isFinite() && it > 0f }
                        ?: state.effectiveFrameRate
                        ?: 0f
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        pictureInPictureVideoWidth = videoSize.width
                        pictureInPictureVideoHeight = videoSize.height
                        // Gated like Apple TV's "Match Content" (default off):
                        // the HDMI mode switch black-screens briefly, so it is
                        // the viewer's choice (QA 2026-07-08).
                        if (viewModel.matchContentFrameRate.value) {
                            hdrDisplayController.applyForMedia(
                                videoWidth = videoSize.width,
                                videoHeight = videoSize.height,
                                frameRateHz = frameRate,
                            )
                        }
                    }
                }
            }
            controller.addListener(listener)
            onDispose { controller.removeListener(listener) }
        }
    }

    LaunchedEffect(
        mediaController,
        state.sessionId,
        state.streamUrl,
        state.playMethod,
        state.playbackPlan?.decisionTrace?.size,
        state.transportMountNonce,
    ) {
        val controller = mediaController ?: return@LaunchedEffect
        val sessionId = state.sessionId ?: return@LaunchedEffect
        val streamUrl = state.streamUrl ?: return@LaunchedEffect
        val sessionKey = mountedPlaybackKey(sessionId, streamUrl, state.playbackPlan, state.transportMountNonce)
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val decoderCounters = (sessionPlayer as? androidx.media3.exoplayer.ExoPlayer)?.videoDecoderCounters
                // Buffered-position growth is the adapter's evidence that data
                // is still arriving.
                viewModel.bufferingQualityAdapter.sampleBuffer(
                    SystemClock.elapsedRealtime(),
                    controller.bufferedPosition.coerceAtLeast(0L),
                )
                val reason = startupStallDetector.sample(
                    sessionKey = sessionKey,
                    nowMs = SystemClock.elapsedRealtime(),
                    playWhenReady = controller.playWhenReady,
                    isPlaying = controller.isPlaying,
                    isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                    currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                    bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                    decoderInputBufferCount = decoderCounters?.queuedInputBufferCount ?: 0,
                    decoderRenderedOutputBufferCount = decoderCounters?.renderedOutputBufferCount ?: 0,
                    decoderSkippedOutputBufferCount = decoderCounters?.skippedOutputBufferCount ?: 0,
                    decoderDroppedBufferCount = decoderCounters?.droppedBufferCount ?: 0,
                )
                if (reason != null) {
                    if (
                        viewModel.bufferingQualityAdapter.ownsStartupStall(
                            reason = reason,
                            nowMs = SystemClock.elapsedRealtime(),
                            controllerEnabled = viewModel.bufferingQualityEnabled,
                        )
                    ) {
                        // A slow plan that is still receiving data belongs to
                        // the buffering-quality controller, and one in an
                        // outage to the reconnect path: no same-plan reopen
                        // and no failure replan, and the loop keeps sampling.
                        Log.i(
                            TAG,
                            "startup_stall owned_by=${if (viewModel.bufferingQualityAdapter.transportTroubleActive) "outage" else "buffering_quality"} " +
                                "classification=${reason.classification} " +
                                "stalled_for_ms=${reason.stalledForMs}",
                        )
                        startupStallDetector.onStallHandedOff(SystemClock.elapsedRealtime())
                    } else {
                        Log.i(TAG, "Startup stall fallback: $reason")
                        viewModel.onUnsupportedPlayback(reason, state.transportMountNonce)
                        return@repeatOnLifecycle
                    }
                }
                val sanitizedSamples = PlaybackRuntimeCorrectionMetrics.consumeDolbyVisionHdr10PlusSamples()
                if (sanitizedSamples > 0 && !dvSanitizerReported) {
                    dvSanitizerReported = true
                    viewModel.onRuntimeCorrection(
                        event = "runtime_correction_applied",
                        correctionId = "client_dv8_hdr10plus_sanitizer_v1",
                        stage = "sample_sanitized",
                        details = mapOf("sample_count" to sanitizedSamples.toString()),
                    )
                }
                when (val recovery = postResumeStallDetector.sample(
                    sessionKey = sessionKey,
                    nowMs = SystemClock.elapsedRealtime(),
                    playWhenReady = controller.playWhenReady,
                    isPlaying = controller.isPlaying,
                    isReady = controller.playbackState == Player.STATE_READY,
                    currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                    durationMs = controller.duration.coerceAtLeast(0L),
                    renderedOutputBufferCount = decoderCounters?.renderedOutputBufferCount,
                )) {
                    PostResumeVideoStallDetector.Signal.SeekBack -> {
                        val target = (controller.currentPosition - PostResumeVideoStallDetector.SEEK_BACK_MS)
                            .coerceAtLeast(0L)
                        // A local recovery action, never a room seek.
                        watchParty?.recordIssuedSeek(target)
                        controller.seekTo(target)
                        viewModel.onRuntimeCorrection(
                            "runtime_correction_applied",
                            "client_post_resume_video_recovery_v1",
                            "nonzero_seek",
                        )
                    }
                    PostResumeVideoStallDetector.Signal.Reprepare -> {
                        val position = controller.currentPosition.coerceAtLeast(0L)
                        val resume = controller.playWhenReady
                        controller.stop()
                        controller.prepare()
                        watchParty?.recordIssuedSeek(position)
                        controller.seekTo(position)
                        if (resume) controller.play()
                        viewModel.onRuntimeCorrection(
                            "runtime_correction_applied",
                            "client_surface_recovery_v1",
                            "codec_surface_reprepare",
                        )
                    }
                    is PostResumeVideoStallDetector.Signal.Recovered -> viewModel.onRuntimeCorrection(
                        "runtime_correction_succeeded",
                        recovery.correctionId,
                        "rendered_frame_progress",
                    )
                    is PostResumeVideoStallDetector.Signal.Failed -> {
                        viewModel.onRuntimeCorrection(
                            "runtime_correction_failed",
                            recovery.correctionId,
                            "bounded_recovery_exhausted",
                        )
                        // Tell the viewer too. This signal fires once and never
                        // again, so a frozen picture with running audio would
                        // otherwise sit there indefinitely, recorded in
                        // telemetry and invisible on screen.
                        viewModel.onPlaybackRecoveryExhausted()
                    }
                    null -> Unit
                }
                delay(1_000)
            }
        }
    }

    // Prepare the player when a stream URL becomes available. Keyed on the
    // plan's media mount key rather than the whole plan, so a plan applied in
    // place (same transport, another subtitle) keeps the mounted item.
    val mediaMountKey = remember(state.playbackPlan) { state.playbackPlan?.mediaMountKey() }
    LaunchedEffect(
        videoBackend,
        state.sessionId,
        state.streamUrl,
        state.playMethod,
        mediaMountKey,
        state.delivery,
        state.startPosition,
        state.transportMountNonce,
    ) {
        if (exitRequested) return@LaunchedEffect
        val backend = videoBackend ?: return@LaunchedEffect
        val url = state.streamUrl ?: return@LaunchedEffect
        val method = state.playMethod ?: return@LaunchedEffect
        val plan = state.playbackPlan
        val delivery = plan?.delivery ?: state.delivery
        val mediaSpec = VideoPlayerMediaSpec(
            contentId = state.contentId,
            mountToken = state.transportMountNonce,
            streamUrl = url,
            playMethod = method,
            delivery = delivery,
            serverUrl = state.serverUrl,
            container = state.container,
            subtitles = subtitlesForVideoMediaMount(
                subtitles = state.subtitleUrls,
                playbackPlan = plan,
                subtitleIdentity = state.pendingSubtitleIdentity
                    ?: state.committedSubtitleIdentity,
                preferMuxedTracks = true,
            ),
            title = state.title.ifBlank { null },
            artworkUrl = state.artworkUrl,
            startPositionSeconds = state.startPosition,
            timelineOffsetSeconds = plan?.timeline?.timelineOffsetSeconds ?: 0.0,
            durationSeconds = viewModel.uiState.value.duration.takeIf { it > 0.0 }
                ?: if (plan == null) {
                    mediaController?.duration
                        ?.takeIf { it > 0L }
                        ?.div(1000.0)
                } else {
                    null
                }
                ?: 0.0,
            audioPassthroughCodecs = plan.validatedPassthroughCodecs(),
            requestHeaders = state.requestHeaders,
            expectedDynamicRange = plan?.source?.hdrFormat,
            expectedColorRange = plan.validatedColorRangeFallback(),
            transformations = plan?.executableMedia3ClientTransformations().orEmpty(),
            runtimeCorrections = plan?.runtimeCorrections.orEmpty(),
            activeClaims = plan?.activeOriginalHttpClaims().orEmpty(),
            // Watch Party playback stays on the saved address.
            allowsLocalRoute = roomId.isNullOrBlank(),
        )
        state.sessionId?.let { sessionId ->
            PlaybackRuntimeCorrectionMetrics.reset()
            dvSanitizerReported = false
            startupStallDetector.onMounted(
                sessionKey = mountedPlaybackKey(sessionId, url, plan, state.transportMountNonce),
                playMethod = method,
                startPositionMs = mediaSpec.startPositionMs,
                nowMs = SystemClock.elapsedRealtime(),
                clientTransformations = mediaSpec.transformations,
            )
            postResumeStallDetector.onMounted(
                mountedPlaybackKey(sessionId, url, plan, state.transportMountNonce),
            )
        }
        backend.mount(mediaSpec, playWhenReady = !viewModel.uiState.value.isPaused)
        mountedTransportNonce = state.transportMountNonce
        viewModel.onTransportMountApplied(state.transportMountNonce)
        viewModel.onSubtitleCuesMounted(state.subtitleCueRevisions)
    }

    // Subtitle refresh (search download / AI completion): Media3 cannot add
    // SubtitleConfigurations to a live item, so rebuild the SAME MediaItem —
    // identical stream URL + playback session — with the merged sidecar list
    // and resume at the captured position. Keyed on the refresh nonce so the
    // initial prepare effect above remains the only session-start path.
    LaunchedEffect(videoBackend, state.subtitleRefreshNonce) {
        if (exitRequested) return@LaunchedEffect
        if (state.subtitleRefreshNonce == 0) return@LaunchedEffect
        val backend = videoBackend ?: return@LaunchedEffect
        val url = state.streamUrl ?: return@LaunchedEffect
        val method = state.playMethod ?: return@LaunchedEffect
        val plan = state.playbackPlan
        val delivery = plan?.delivery ?: state.delivery
        val mediaSpec = VideoPlayerMediaSpec(
            contentId = state.contentId,
            mountToken = state.transportMountNonce,
            streamUrl = url,
            playMethod = method,
            delivery = delivery,
            serverUrl = state.serverUrl,
            container = state.container,
            subtitles = subtitlesForVideoMediaMount(
                subtitles = state.subtitleUrls,
                playbackPlan = plan,
                subtitleIdentity = state.pendingSubtitleIdentity
                    ?: state.committedSubtitleIdentity,
                preferMuxedTracks = true,
            ),
            title = state.title.ifBlank { null },
            artworkUrl = state.artworkUrl,
            startPositionSeconds = state.startPosition,
            timelineOffsetSeconds = plan?.timeline?.timelineOffsetSeconds ?: 0.0,
            durationSeconds = viewModel.uiState.value.duration.takeIf { it > 0.0 }
                ?: if (plan == null) {
                    mediaController?.duration
                        ?.takeIf { it > 0L }
                        ?.div(1000.0)
                } else {
                    null
                }
                ?: 0.0,
            audioPassthroughCodecs = plan.validatedPassthroughCodecs(),
            requestHeaders = state.requestHeaders,
            expectedDynamicRange = plan?.source?.hdrFormat,
            expectedColorRange = plan.validatedColorRangeFallback(),
            transformations = plan?.executableMedia3ClientTransformations().orEmpty(),
            runtimeCorrections = plan?.runtimeCorrections.orEmpty(),
            activeClaims = plan?.activeOriginalHttpClaims().orEmpty(),
            // Watch Party playback stays on the saved address.
            allowsLocalRoute = roomId.isNullOrBlank(),
        )
        // The same plan, remounted: its coming wait is a reload, not a stall.
        viewModel.bufferingQualityAdapter.markReload()
        backend.refresh(mediaSpec)
        viewModel.onSubtitleCuesMounted(state.subtitleCueRevisions)
    }

    TvPlayerCommandEffects(
        videoBackend = videoBackend,
        mediaController = mediaController,
        sessionId = state.sessionId,
        lifecycleOwner = lifecycleOwner,
        viewModel = viewModel,
        watchParty = watchParty,
        isPaused = state.isPaused,
        playWhenReadyReconciliationGate = playWhenReadyReconciliationGate,
        playbackSpeed = playbackSpeed,
    )

    // Apply user subtitle styling whenever the PlayerView mounts or the
    // appearance flow emits a new value. Mirrors the phone PlayerScreen.
    // forced styling from the ACTIVE track's codec, so an ASS<->SRT switch
    // must re-evaluate (else SRT keeps ass-override=no, or force clobbers
    // authored ASS).
    LaunchedEffect(
        playerViewRef,
        subtitleAppearance,
        sessionPlayer,
        state.videoFillMode,
        state.subtitleTracks.firstOrNull { it.isSelected }?.index,
        state.playbackPlan?.source?.letterboxTopFraction,
        state.playbackPlan?.source?.letterboxBottomFraction,
    ) {
        val pv = playerViewRef ?: return@LaunchedEffect
        subtitleManager.letterbox = LetterboxInsets(
            topFraction = (state.playbackPlan?.source?.letterboxTopFraction ?: 0.0).toFloat(),
            bottomFraction = (state.playbackPlan?.source?.letterboxBottomFraction ?: 0.0).toFloat(),
        )
        subtitleManager.titleSafeFraction = 0.05f
        subtitleManager.applyAppearance(pv, subtitleAppearance)
    }

    // While the controls are up the cue rises above them (they reach ~207dp
    // up the screen) instead of landing on the title and scrubber; while the
    // options panel is open the cue is hidden, so nothing reads through it.
    val subtitleDensity = androidx.compose.ui.platform.LocalDensity.current
    val controlsCoverCues = state.showControls && !state.hudOpen && !state.showNextUp
    val cueReachPx = if (controlsCoverCues) with(subtitleDensity) { 216.dp.roundToPx() } else 0
    val latestCueReachPx by rememberUpdatedState(cueReachPx)
    LaunchedEffect(playerViewRef, cueReachPx, state.hudOpen) {
        val subtitleView = playerViewRef?.subtitleView ?: return@LaunchedEffect
        subtitleView.visibility = if (state.hudOpen) android.view.View.INVISIBLE else android.view.View.VISIBLE
        liftSubtitlesClearOfControls(subtitleView, cueReachPx)
    }
    // The subtitle manager resizes and moves the canvas on its own (video
    // size, aspect, letterbox), so re-lift after each layout too.
    DisposableEffect(playerViewRef) {
        val subtitleView = playerViewRef?.subtitleView ?: return@DisposableEffect onDispose { }
        val listener = android.view.View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            view.post { liftSubtitlesClearOfControls(view, latestCueReachPx) }
        }
        subtitleView.addOnLayoutChangeListener(listener)
        onDispose { subtitleView.removeOnLayoutChangeListener(listener) }
    }

    // The video branch of the player's `when` below — the only state in which
    // the PlayerView is mounted and video-scoped overlays should draw.
    val videoActive = state.streamUrl != null && state.error == null

    LaunchedEffect(
        context,
        mediaController,
        state.streamUrl,
        state.isLoading,
        state.error,
        state.isPlaying,
        state.isPaused,
        pictureInPictureVideoWidth,
        pictureInPictureVideoHeight,
        pictureInPictureSourceRect,
    ) {
        pictureInPictureCoordinator.updatePlaybackState(
            activity = context as? Activity,
            surface = SiloPictureInPictureSurface.Tv,
            state = SiloPictureInPicturePlaybackState(
                enabled = false,
                videoActive = videoActive,
                isPlaying = state.isPlaying && !state.isPaused,
                videoWidth = pictureInPictureVideoWidth,
                videoHeight = pictureInPictureVideoHeight,
                sourceRectHint = pictureInPictureSourceRect,
            ),
        )
    }

    DisposableEffect(context) {
        onDispose {
            pictureInPictureCoordinator.clearPlaybackState(context as? Activity, SiloPictureInPictureSurface.Tv)
        }
    }

    // Ensure the outer Box owns focus when the overlay is hidden so the first
    // remote key press can reach onPreviewKeyEvent.
    LaunchedEffect(state.showControls) {
        if (!state.showControls) {
            // The outer Box must own focus while the overlay is hidden or the
            // first remote press never reaches onPreviewKeyEvent — the viewer
            // presses once, nothing happens, and presses again.
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = rootFocus::requestFocus,
                isFocused = { playerRootHasFocus },
            )
        }
    }
    // Auto-hide the Compose overlay after CONTROLS_AUTO_HIDE_MS.
    LaunchedEffect(
        state.showControls,
        state.controlsVisibilityNonce,
        state.isPaused,
        state.hudOpen,
        state.isScrubbing,
        state.showNextUp,
        state.awaitingFirstFrame,
    ) {
        // Never auto-hide mid-scrub: hiding the scrubber would tear down the
        // in-flight preview under the user. The timer re-arms once the scrub
        // commits or cancels (isScrubbing flips back to false).
        //
        // Up Next counts down for longer than this timer, and it is a
        // focus-owning surface: letting the timer fire under it hides the
        // controls and pulls focus to the root, off the primary action.
        //
        // The controls first appear with the item's first frame, so the timer
        // starts there; a slow first load would otherwise use it up unseen.
        if (state.showControls && !state.isPaused && !state.hudOpen &&
            !state.isScrubbing && !state.showNextUp && !state.awaitingFirstFrame
        ) {
            delay(CONTROLS_AUTO_HIDE_MS)
            viewModel.setControlsVisible(false)
        }
    }

    // True Black Bars (silo-android#475): once the picture is up, clear the
    // player to transparent instead of painting it black, so anything not drawn
    // over (the bars, Up Next, an error) shows the output's own black. Clearing,
    // not just skipping the plate, also wipes the window's theme background and
    // stale pixels nothing else repaints, such as the HUD after it hides. The
    // plate stays until the first frame, and while Navigation fades the
    // screen: the fade draws it into a layer, where clearing would let the
    // other screen show through.
    val clearBars = trueBlackBars && pictureShown && navigationSettled

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (clearBars) {
                    Modifier.drawBehind { drawRect(Color.Transparent, blendMode = BlendMode.Clear) }
                } else {
                    Modifier.background(Color.Black)
                },
            )
            .onGloballyPositioned { playerRootBounds = it.videoViewportBounds() }
            .focusRequester(rootFocus)
            .onFocusChanged { playerRootHasFocus = it.isFocused }
            .focusable()
            .onPreviewKeyEvent { event ->
                // Hidden Left/Right is classified from the complete Android
                // press lifecycle by TvPlayerRemoteKeyBridge above. Handling it
                // again here would turn the initial Down into an eager skip and
                // make a 300ms hold impossible to distinguish from a tap.
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    event.nativeKeyEvent.keyCode != KeyEvent.KEYCODE_BACK &&
                    event.nativeKeyEvent.keyCode != KeyEvent.KEYCODE_DPAD_LEFT &&
                    event.nativeKeyEvent.keyCode != KeyEvent.KEYCODE_DPAD_RIGHT &&
                    !state.showControls
                ) {
                    viewModel.setControlsVisible(true)
                }
                false
            },
    ) {
        when {
            state.error != null -> TvErrorScreen(
                message = tvPlayerErrorText(state.error!!, state.errorRes),
                // Server-unreachable: Retry re-probes then reloads, and Try Anyway
                // bypasses the gate (issue #33). Other errors keep the plain retry.
                onRetry = {
                    if (state.serverUnreachable) viewModel.retryServerReachability()
                    else viewModel.retry()
                },
                secondaryActionLabel = stringResource(CommonR.string.player_tryAnyway).takeIf { state.serverUnreachable },
                onSecondaryAction = { viewModel.playIgnoringServerReachability() }
                    .takeIf { state.serverUnreachable },
            )
            state.streamUrl != null -> {
                val controller = mediaController
                if (controller != null) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .videoPlayerViewport(
                                nextUpVideoBounds.takeIf { state.showNextUp && !isInPictureInPictureMode },
                                playerRootBounds,
                            )
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInWindow()
                                val next = Rect(
                                    bounds.left.roundToInt(),
                                    bounds.top.roundToInt(),
                                    bounds.right.roundToInt(),
                                    bounds.bottom.roundToInt(),
                                )
                                if (pictureInPictureSourceRect != next) {
                                    pictureInPictureSourceRect = next
                                }
                            },
                        factory = { ctx ->
                            val parent = FrameLayout(ctx)
                            (LayoutInflater.from(ctx).inflate(
                                R.layout.tv_player_view,
                                parent,
                                false,
                            ) as PlayerView).apply {
                                useController = false
                                // Cover Media3's item reset with the outgoing
                                // frame until the in-place successor renders.
                                setKeepContentOnPlayerReset(true)
                                isFocusable = false
                                isFocusableInTouchMode = false
                                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                                // Buffering is surfaced by our own "Buffering"
                                // capsule, not PlayerView's centered spinner.
                                // Enabling both draws two indicators at once.
                                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                                // Capture the inflated view so the subtitle
                                // appearance LaunchedEffect can target it.
                                playerViewRef = this
                            }
                        },
                        update = { view ->
                            // Bind the surface to the real session player (re-binds
                            // when sessionPlayer changes on engine swap); transport
                            // still flows through the MediaController.
                            view.player = sessionPlayer
                            applyPlayerViewVideoFillMode(view, if (state.showNextUp) VideoFillMode.Fit else state.videoFillMode)
                            subtitleManager.syncSubtitleVideoBounds(view)
                        },
                    )
                }

                // The first load shows only the spinner; the controls arrive
                // with the item's first frame.
                if (!isInPictureInPictureMode && state.showControls && cleanSeekRate == 0 &&
                    !state.hudOpen && !state.showNextUp && !state.awaitingFirstFrame
                ) {
                    // In a room, transport authority gates what the local
                    // member may drive: a guest who can't seek gets a disabled
                    // scrubber + skip; play/pause only under guest_play_pause.
                    // (canSeekInRoom / canPlayPauseInRoom are computed above.)
                    val bufferedAheadSec = (
                        (mediaController?.bufferedPosition ?: 0L) -
                            (mediaController?.currentPosition ?: 0L)
                    ).coerceAtLeast(0L) / 1000.0
                    TvPlayerClockScope(viewModel, roomPendingSeekSeconds) { clock ->
                    val delayStepsMs = remember { listOf(0, 100, 250, 500, -500, -250, -100) }
                    fun formatDelayValue(ms: Int): String = when {
                        ms == 0 -> "0ms"
                        ms > 0 -> "+${ms}ms"
                        else -> "${ms}ms"
                    }
                    val subtitleDelayEnabled =
                        state.committedSubtitleIdentity !is SubtitleIdentity.ServerBurnIn
                    val dockSubtitleOptions = remember(
                        subtitlePresentation,
                        subtitleDelayMs,
                        subtitleDelayEnabled,
                        hudSubtitleSync,
                        state.mediaFileId,
                        subtitleSearch.providerAvailable,
                        aiTranslate.status.enabled,
                        aiTranslate.status.transcribeEnabled,
                    ) {
                        buildList {
                            subtitlePresentation.rows
                                .filter { !it.unplayable }
                                .forEach { row ->
                                    val parts = tvSubtitleRowParts(row.label)
                                    add(
                                        TvCinemaDockOption(
                                            id = row.stableId,
                                            label = parts.title,
                                            isActive = row.checked,
                                            onClick = {
                                                subtitlePresentation.onSelect(row.identity)
                                                viewModel.setControlsVisible(true)
                                            },
                                        ),
                                    )
                                }
                            if (subtitleDelayEnabled) {
                                add(
                                    TvCinemaDockOption(
                                        id = "sub_delay",
                                        label = "Delay",
                                        value = formatDelayValue(subtitleDelayMs),
                                        isCycle = true,
                                        onClick = {
                                            val curIdx = delayStepsMs.indexOf(subtitleDelayMs)
                                            val next = if (curIdx >= 0) delayStepsMs[(curIdx + 1) % delayStepsMs.size] else 100
                                            viewModel.onSubtitleDelayChanged(next)
                                            viewModel.setControlsVisible(true)
                                        },
                                    ),
                                )
                            }
                            hudSubtitleSync.timing?.let { timing ->
                                if (!timing.forbidden && timing.actionsEnabled && timing.canSync) {
                                    add(
                                        TvCinemaDockOption(
                                            id = "sub_sync",
                                            label = if (timing.busy) "Syncing…" else "Auto-Sync",
                                            value = if (timing.canReset) "Reset" else null,
                                            isCycle = true,
                                            onClick = {
                                                viewModel.requestSubtitleSync(timing.key)
                                                viewModel.setControlsVisible(true)
                                            },
                                        ),
                                    )
                                }
                            }
                            if (state.mediaFileId != null && subtitleSearch.providerAvailable == true) {
                                add(
                                    TvCinemaDockOption(
                                        id = "sub_search",
                                        label = "Search",
                                        onClick = {
                                            viewModel.openSubtitleSearchDialog()
                                        },
                                    ),
                                )
                            }
                            if (state.mediaFileId != null &&
                                (aiTranslate.status.enabled || aiTranslate.status.transcribeEnabled)
                            ) {
                                add(
                                    TvCinemaDockOption(
                                        id = "sub_ai_translate",
                                        label = "AI Translate",
                                        onClick = {
                                            viewModel.openAiTranslateDialog()
                                        },
                                    ),
                                )
                            }
                        }
                    }
                    val audioDelayEnabled = audioOutputPath.allowsAudioDelay(
                        planClaimsPassthrough = state.playbackPlan?.claims?.audio?.passthrough,
                    )
                    val dockAudioOptions = remember(state.audioTracks, audioDelayMs, audioDelayEnabled) {
                        buildList {
                            state.audioTracks.forEach { track ->
                                add(
                                    TvCinemaDockOption(
                                        id = "aud_${track.index}",
                                        label = track.displayLabel.ifBlank { track.label },
                                        isActive = track.isSelected,
                                        onClick = {
                                            viewModel.selectAudioOption(track.index)
                                            viewModel.setControlsVisible(true)
                                        },
                                    ),
                                )
                            }
                            if (audioDelayEnabled) {
                                add(
                                    TvCinemaDockOption(
                                        id = "aud_delay",
                                        label = "Delay",
                                        value = formatDelayValue(audioDelayMs),
                                        isCycle = true,
                                        onClick = {
                                            val curIdx = delayStepsMs.indexOf(audioDelayMs)
                                            val next = if (curIdx >= 0) delayStepsMs[(curIdx + 1) % delayStepsMs.size] else 100
                                            viewModel.onAudioDelayChanged(next)
                                            viewModel.setControlsVisible(true)
                                        },
                                    ),
                                )
                            }
                        }
                    }
                    val activeAudioValue = remember(state.audioTracks) {
                        val sel = state.audioTracks.firstOrNull { it.isSelected }
                        sel?.language?.takeIf { it.isNotBlank() } ?: sel?.label?.take(8)
                    }
                    val dockChapterOptions = remember(state.chapters, clock.position) {
                        state.chapters.mapIndexed { idx, ch ->
                            val nextStart = state.chapters.getOrNull(idx + 1)?.startSeconds ?: Double.MAX_VALUE
                            val active = clock.position >= ch.startSeconds && clock.position < nextStart
                            TvCinemaDockOption(
                                id = "ch_$idx",
                                label = ch.title.ifBlank { "Ch ${idx + 1}" },
                                isActive = active,
                                onClick = {
                                    viewModel.onSeekToChapter(idx)?.let { sec ->
                                        if (watchParty != null) {
                                            watchParty.seek(sec)
                                        } else {
                                            viewModel.seekImmediate(sec)
                                        }
                                        viewModel.setControlsVisible(true)
                                    }
                                },
                            )
                        }
                    }
                    val activeQualityOption = state.videoQualities.firstOrNull { it.isSelected }
                    val dockQualityOptions = remember(state.videoQualities, watchParty) {
                        state.videoQualities.map { opt ->
                            TvCinemaDockOption(
                                id = "qual_${opt.id}",
                                label = opt.label,
                                isActive = opt.isSelected,
                                onClick = {
                                    switchTvPlaybackQuality(viewModel, watchParty, opt.id)
                                    viewModel.setControlsVisible(true)
                                },
                            )
                        }
                    }
                    val dockAspectOptions = remember(state.videoFillMode) {
                        VideoFillMode.entries.map { mode ->
                            TvCinemaDockOption(
                                id = "aspect_${mode.name}",
                                label = mode.name,
                                isActive = mode == state.videoFillMode,
                                onClick = {
                                    viewModel.onVideoFillModeChanged(mode)
                                    viewModel.setControlsVisible(true)
                                },
                            )
                        }
                    }
                    val speedSteps = remember { listOf(1.0, 1.25, 1.5, 2.0, 0.75) }
                    val effectiveSpeed = if (watchParty != null) 1.0 else playbackSpeed
                    val speedText = remember(effectiveSpeed) {
                        if (effectiveSpeed == effectiveSpeed.toInt().toDouble()) {
                            "${effectiveSpeed.toInt()}.0×"
                        } else {
                            "${effectiveSpeed}×"
                        }
                    }
                    val dockQuickOptions = buildList {
                        if (watchParty == null) {
                            add(
                                TvCinemaDockOption(
                                    id = "opt_speed",
                                    label = "Speed",
                                    value = speedText,
                                    isCycle = true,
                                    onClick = {
                                        val curIdx = speedSteps.indexOfFirst { kotlin.math.abs(it - effectiveSpeed) < 0.05 }.coerceAtLeast(0)
                                        val next = speedSteps[(curIdx + 1) % speedSteps.size]
                                        viewModel.onSetPlaybackSpeed(next)
                                        viewModel.setControlsVisible(true)
                                    },
                                ),
                            )
                        }
                        if (state.fileVersions.size > 1 && watchParty == null) {
                            val activeVerId = state.selectedFileId ?: state.mediaFileId
                            val curVerIdx = state.fileVersions.indexOfFirst { it.fileId == activeVerId }.coerceAtLeast(0)
                            val curVer = state.fileVersions[curVerIdx]
                            val verLabel = curVer.resolution?.takeIf { it.isNotBlank() } ?: "#${curVerIdx + 1}"
                            add(
                                TvCinemaDockOption(
                                    id = "opt_version",
                                    label = "Source",
                                    value = verLabel,
                                    isCycle = true,
                                    onClick = {
                                        val nextVer = state.fileVersions[(curVerIdx + 1) % state.fileVersions.size]
                                        viewModel.onSelectFileVersion(nextVer.fileId)
                                        viewModel.setControlsVisible(true)
                                    },
                                ),
                            )
                        }
                        if (state.intro != null) {
                            val introLabel = when (introSkipMode) {
                                org.siloserver.silo.domain.player.IntroSkipMode.ALWAYS -> "AUTO"
                                org.siloserver.silo.domain.player.IntroSkipMode.ASK -> "ASK"
                                org.siloserver.silo.domain.player.IntroSkipMode.NEVER -> "OFF"
                            }
                            add(
                                TvCinemaDockOption(
                                    id = "opt_intros",
                                    label = "Intros",
                                    value = introLabel,
                                    isCycle = true,
                                    onClick = {
                                        val order = org.siloserver.silo.domain.player.IntroSkipMode.entries
                                        val next = order[(order.indexOf(introSkipMode) + 1) % order.size]
                                        viewModel.onSetIntroSkipMode(next)
                                        viewModel.setControlsVisible(true)
                                    },
                                ),
                            )
                        }
                        if (watchParty == null && state.seriesId != null) {
                            add(
                                TvCinemaDockOption(
                                    id = "opt_autonext",
                                    label = "Auto-Next",
                                    value = if (autoPlayNextEnabled) "ON" else "OFF",
                                    isCycle = true,
                                    onClick = {
                                        viewModel.onSetAutoPlayNext(!autoPlayNextEnabled)
                                        viewModel.setControlsVisible(true)
                                    },
                                ),
                            )
                        }
                        add(
                            TvCinemaDockOption(
                                id = "opt_hdr",
                                label = "HDR",
                                value = if (hdrEnabled) "ON" else "OFF",
                                isCycle = true,
                                onClick = {
                                    viewModel.onSetHdrEnabled(!hdrEnabled)
                                    viewModel.setControlsVisible(true)
                                },
                            ),
                        )
                        add(
                            TvCinemaDockOption(
                                id = "opt_dv",
                                label = "DV",
                                value = if (dolbyVisionEnabled) "ON" else "OFF",
                                isCycle = true,
                                onClick = {
                                    viewModel.onSetDolbyVisionEnabled(!dolbyVisionEnabled)
                                    viewModel.setControlsVisible(true)
                                },
                            ),
                        )
                        val sleepMinutesPresets = listOf(0, 15, 30, 45, 60)
                        val activeSleepMin = (sleepTimerState as? org.siloserver.silo.common.player.SleepTimerState.Active)
                            ?.let { ((it.remainingSeconds + 59) / 60).coerceAtLeast(1) }
                        add(
                            TvCinemaDockOption(
                                id = "opt_sleep",
                                label = "Sleep",
                                value = activeSleepMin?.let { "${it}m" } ?: "OFF",
                                isCycle = true,
                                onClick = {
                                    val nextMin = when {
                                        activeSleepMin == null -> 15
                                        activeSleepMin < 30 -> 30
                                        activeSleepMin < 45 -> 45
                                        activeSleepMin < 60 -> 60
                                        else -> 0
                                    }
                                    if (nextMin == 0) viewModel.onCancelSleepTimer() else viewModel.onStartSleepTimer(nextMin)
                                    viewModel.setControlsVisible(true)
                                },
                            ),
                        )
                        add(
                            TvCinemaDockOption(
                                id = "opt_stats",
                                label = "Stats",
                                value = state.stats.backendRoute?.uppercase(),
                                isCycle = true,
                                returnToRootOnSelect = false,
                                onClick = {
                                    requestLowerMenuSection(TvCinemaDockSection.Stats)
                                    viewModel.setControlsVisible(true)
                                },
                            ),
                        )
                    }
                    val dockStatsOptions = buildList {
                        val s = state.stats
                        fun statChip(id: String, label: String, value: String?) {
                            value?.takeIf { it.isNotBlank() }?.let { v ->
                                add(
                                    TvCinemaDockOption(
                                        id = id,
                                        label = label,
                                        value = v,
                                        isCycle = true,
                                        returnToRootOnSelect = false,
                                        onClick = {},
                                    ),
                                )
                            }
                        }
                        statChip("st_route", "Route", s.backendRoute)
                        statChip("st_res", "Res", s.resolution ?: state.selectedFileResolution)
                        statChip("st_vcodec", "Video", s.videoCodec?.substringBefore('.'))
                        s.frameRate?.let {
                            statChip("st_fps", "FPS", String.format(java.util.Locale.ROOT, "%.2f", it))
                        }
                        statChip("st_hdr", "HDR", s.hdrMode)
                        s.bitrateBps?.let { bps ->
                            val fmt = if (bps >= 1_000_000) {
                                String.format(java.util.Locale.ROOT, "%.1fM", bps / 1_000_000.0)
                            } else {
                                "${bps / 1_000}K"
                            }
                            statChip("st_bw", "Net", fmt)
                        }
                        statChip("st_vdec", "Dec", s.videoDecoderName?.substringAfterLast('.'))
                        if (s.droppedFrames > 0) statChip("st_drop", "Dropped", s.droppedFrames.toString())
                        if (isEmpty()) {
                            statChip("st_idle", "Stream", "READY")
                        }
                    }
                    val pauseMetadataBadges = remember(
                        state.selectedFileResolution,
                        state.stats.videoCodec,
                        activeAudioValue,
                        state.year,
                    ) {
                        formatPauseMetadataBadges(
                            resolution = state.selectedFileResolution,
                            videoCodec = state.stats.videoCodec,
                            audioSummary = activeAudioValue,
                            year = state.year,
                        )
                    }
                    TvPlayerIdleOverlay(
                        title = state.title,
                        seriesTitle = state.seriesTitle,
                        eyebrow = tvPlayerEyebrow(state),
                        clearLogoUrl = state.clearLogoUrl,
                        overview = state.overview,
                        metadataBadges = pauseMetadataBadges,
                        metadataLine = null,
                        subtitlesValue = subtitlePresentation.rows
                            .firstOrNull { row -> row.checked }
                            ?.let { row -> tvSubtitleRowParts(row.label).title }
                            ?: stringResource(CommonR.string.player_tracks_subtitlesOff),
                        audioValue = activeAudioValue,
                        qualityValue = activeQualityOption?.label ?: "Auto",
                        aspectValue = state.videoFillMode.name,
                        optionsValue = if (kotlin.math.abs(effectiveSpeed - 1.0) > 0.05) speedText else null,
                        subtitleOptions = dockSubtitleOptions,
                        audioOptions = dockAudioOptions,
                        qualityOptions = dockQualityOptions,
                        aspectOptions = dockAspectOptions,
                        chapterOptions = dockChapterOptions,
                        quickOptions = dockQuickOptions,
                        statsOptions = dockStatsOptions,
                        requestedSection = requestedDockSection,
                        positionSec = clock.position,
                        durationSec = clock.duration,
                        isPaused = state.isPaused,
                        isScrubbing = state.isScrubbing,
                        scrubPreviewSec = state.scrubPreviewSec,
                        scrubThumbnail = trickplayThumbnail,
                        bufferedAheadSec = bufferedAheadSec,
                        chapters = state.chapters,
                        markers = state.markerTimeline,
                        // In a room, skip/scrub/seek are routed through the
                        // controller (transport_request → server → broadcast
                        // command → engine applies the seek locally). Solo
                        // playback seeks the MediaController directly.
                        transportEnabled = canSeekInRoom,
                        // A local hold (audio focus, sleep timer) is the
                        // viewer's own to clear, whatever the room policy.
                        playPauseEnabled = canPlayPauseInRoom || viewModel.isRoomHeld,
                        skipBackSeconds = seekIntervals.backSeconds,
                        skipForwardSeconds = seekIntervals.forwardSeconds,
                        canToggleAfterCommit = watchParty == null,
                        playbackSpeed = if (watchParty != null) 1.0 else playbackSpeed,
                        onSkipBack = { overlaySkip(-1) },
                        onSkipForward = { overlaySkip(1) },
                        onBeginScrub = {
                            // In a room the scrub starts from a pending seek's
                            // target, where the overlay already shows the playhead.
                            viewModel.beginScrub(
                                watchParty?.playback?.relativeSeekOrigin(viewModel.uiState.value.position),
                            )
                        },
                        onUpdateScrub = { sec -> viewModel.updateScrubPreview(sec) },
                        onCommitScrub = {
                            val targetSec = viewModel.commitScrub()
                            if (!canSeekInRoom) return@TvPlayerIdleOverlay
                            if (watchParty != null) {
                                watchParty.seek(targetSec)
                            } else {
                                // seekImmediate pre-writes position so a scrub
                                // committed into the credits region isn't mistaken
                                // for natural playback crossing the Up Next point.
                                viewModel.seekImmediate(targetSec)
                            }
                            viewModel.setControlsVisible(true)
                        },
                        onCancelScrub = { viewModel.cancelScrub() },
                        focusRequest = idleOverlayFocusRequest,
                        onPlayPause = {
                            // In a room every press goes to the room, which
                            // applies it or refuses with a notice, like the
                            // remote's play/pause key.
                            if (watchParty != null) {
                                watchParty.togglePlayPause()
                            } else {
                                viewModel.onPlayPause()
                            }
                            viewModel.setControlsVisible(true)
                        },
                        // The Tune cog drills straight into Options inside the lower bar.
                        onOpenHUD = {
                            requestLowerMenuSection(TvCinemaDockSection.Options)
                            viewModel.setControlsVisible(true)
                        },
                        onOpenQuickSubtitles = {
                            showQuickSubtitlePicker = true
                            viewModel.setControlsVisible(true)
                        },
                        // Only offered when there is something to advance to;
                        // the view model owns that predicate so the manual
                        // control and the automatic trigger cannot disagree.
                        onUpNext = if (viewModel.canShowNextUpNow()) {
                            { viewModel.onUserRequestedNextUp() }
                        } else {
                            null
                        },
                        onClose = {
                            if (watchParty != null) showPartyPanel = true else stopPlaybackAndExit()
                        },
                    )
                    }
                }

                // Settings, Tracks, Options & Stats live directly inside the unified
                // lower menu bar (`TvPlayerTransportCluster`), keeping the video unobstructed.

                if (!isInPictureInPictureMode && cleanSeekRate != 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 80.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        TvPlayerClockScope(viewModel, roomPendingSeekSeconds) { clock ->
                            TvHoldSeekIndicator(
                                isVisible = true,
                                rate = cleanSeekRate,
                                previewTimeSec = cleanSeekPreviewSec,
                                durationSec = clock.duration,
                                thumbnail = trickplayThumbnail,
                            )
                        }
                    }
                }

                // Transient skip feedback, for both the hidden-controls D-pad
                // skip and the transport/remote skip that reveals the overlay.
                // Suppressed while the HUD or Up Next own the screen (they
                // provide their own position feedback) and in PiP.
                //
                // ONE render site across both cases on purpose: a reveal-path
                // skip sets the chip and flips showControls in the same handler,
                // and splitting these would tear down one AnimatedVisibility and
                // fade in another mid-transition.
                if (!isInPictureInPictureMode && cleanSeekRate == 0 &&
                    !state.hudOpen && !state.showNextUp
                ) {
                    // Controls hidden: align the transient line with the REAL
                    // scrubber track inside the idle overlay, which stacks
                    // (bottom-up): 26dp inset + 44dp transport + 16dp gap +
                    // 18dp clock row + 8dp gap = 112dp to the 28dp bar box, whose
                    // track is centred in it — ~126dp — less half the chip's own
                    // 4dp track.
                    //
                    // Controls visible: the live scrubber already reports
                    // position, so the chip drops its own track and rises above
                    // the title block (~207dp). Centred, so it clears the
                    // left-aligned title at any title width.
                    // Horizontal 48dp matches the track width in both cases.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = TvPlayerChrome.SideInset,
                                end = TvPlayerChrome.SideInset,
                                bottom = if (state.showControls) 226.dp else 124.dp,
                            ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        TvSkipSeekIndicator(
                            feedback = skipSeekFeedback,
                            showTrack = !state.showControls,
                        )
                    }
                }

                if (!isInPictureInPictureMode && showQuickSubtitlePicker) {
                    TvQuickSubtitlePicker(
                        presentation = subtitlePresentation,
                        onSelect = subtitlePresentation.onSelect,
                        onSelectionComplete = {
                            applyQuickSubtitlePickerExit(TvQuickSubtitlePickerExit.Selection)
                        },
                        onDismiss = {
                            applyQuickSubtitlePickerExit(TvQuickSubtitlePickerExit.Back)
                        },
                    )
                }

                if (!isInPictureInPictureMode && state.showSubtitleSearchDialog) {
                    TvSubtitleSearchDialog(
                        state = subtitleSearch,
                        onLanguageChanged = viewModel::setSubtitleSearchLanguage,
                        onSearch = viewModel::searchSubtitles,
                        onDownload = viewModel::downloadSubtitle,
                        onDismiss = viewModel::closeSubtitleSearchDialog,
                    )
                }

                if (!isInPictureInPictureMode && state.showAiTranslateDialog) {
                    // Translate sources = the session's sidecar subtitle list,
                    // filtered with mobile/web parity (isTranslatableSource):
                    // embedded → any non-bitmap codec (ffmpeg-extractable);
                    // external/downloaded → only server-parseable text formats
                    // (external ASS is rejected by the server). source_index for
                    // the server is PlayerSubtitleInfo.index (the session's
                    // combined subtitle index).
                    val translatableSubtitleSources = remember(state.subtitleUrls) {
                        state.subtitleUrls.filter { isTranslatableSource(it) }
                    }
                    TvAiTranslateDialog(
                        aiState = aiTranslate,
                        subtitleSources = translatableSubtitleSources,
                        audioSources = state.audioTracks,
                        defaultTargetLanguage = state.preferredTextLanguage
                            ?.takeIf { it.isNotBlank() } ?: "en",
                        onSubmit = viewModel::submitAiTranslate,
                        onCancelJob = viewModel::cancelAiTranslateJob,
                        onClearError = viewModel::clearAiTranslateError,
                        onDismiss = viewModel::closeAiTranslateDialog,
                    )
                }
            }
            // Black until the first buffer; TvPlayerOverlays draws the spinner.
            state.isLoading -> Unit
        }

        val bufferingPlayerNotice = when (bufferingNoticeKind) {
            BufferingQualityNotice.LOWERED ->
                PlayerNotice(stringResource(CommonR.string.bufferingQuality_lowered), NoticeTone.Info)
            BufferingQualityNotice.CANT_LOWER ->
                PlayerNotice(stringResource(CommonR.string.bufferingQuality_cantLower), NoticeTone.Info)
            null -> null
        }
        TvPlayerOverlays(
            isInPictureInPictureMode = isInPictureInPictureMode,
            // Lifecycle notices (an outage, say) win over buffering ones.
            notice = notice ?: bufferingPlayerNotice,
            bufferingPill = bufferingPill,
            bufferingCountdownRun = bufferingCountdownRun,
            bufferingTimerRunning = bufferingTimerRunning,
            onBufferingLower = viewModel::onBufferingLower,
            onBufferingKeep = viewModel::onBufferingKeep,
            onBufferingRestore = viewModel::onBufferingRestore,
            onBufferingPillFocusChanged = onBufferingPillFocusChanged,
            subtitleSyncNotice = viewModel.subtitleSyncNotice,
            remoteMessage = remoteMessage,
            roomSnapshot = roomSnapshot,
            roomActive = watchParty != null,
            showControls = state.showControls,
            hudOpen = state.hudOpen,
            showNextUp = state.showNextUp,
            nextEpisode = state.nextEpisode,
            clearLogoUrl = state.clearLogoUrl,
            shuffle = state.shuffle,
            nextUpVideoEnded = state.nextUpVideoEnded,
            nextUpCountdownSeconds = state.nextUpCountdownSeconds,
            nextUpCountdownTotalSeconds = state.nextUpCountdownTotalSeconds,
            autoPlayNextEnabled = autoPlayNextEnabled,
            introSkipState = visibleIntroSkipState,
            manualSkipTarget = manualSkipTarget,
            onManualMarkerSelect = { handleManualMarkerSelect() },
            onSkipPillSeek = { direction, hold -> handleSkipPillSeek(direction, hold) },
            onIntroPillFocusChanged = onIntroPillFocusChanged,
            onMarkerPillFocusChanged = onMarkerPillFocusChanged,
            introSkipCountdownRun = introSkipCountdownRun,
            introSkipTimerRunning = introSkipTimerRunning,
            introSkipTotalSeconds = viewModel.introSkipTotalSeconds,
            // The scrubber commits its seek on focus loss, so the prompt must
            // not take focus out from under an active scrub.
            introBannerMayTakeFocus = !state.isScrubbing && cleanSeekRate == 0,
            videoActive = videoActive,
            // The session request, the player's own buffering, and an outage
            // the player can't see all wait the same way. An error screen
            // owns the surface, and `fail()` leaves `isBuffering` set.
            loading = state.error == null &&
                (state.isLoading || state.isBuffering || sessionState is SessionState.Reconnecting),
            sleepTimerState = sleepTimerState,
            onPlayNextNow = viewModel::playNextEpisodeNow,
            onKeepWatching = viewModel::dismissNextUp,
            onPickAnother = viewModel::pickAnotherShuffle,
            onStopShuffling = {
                // Stop shuffling leaves the player, back to where the shuffle started.
                viewModel.stopShuffling()
                stopPlaybackAndExit()
            },
            onToggleAutoPlayNext = { viewModel.onSetAutoPlayNext(!autoPlayNextEnabled) },
            onExitPlayback = { stopPlaybackAndExit() },
            onNextUpVideoBoundsChanged = { nextUpVideoBounds = it },
            onIntroPromptSelect = { handleIntroPromptSelect() },
            onDeckItems = state.onDeckItems,
            onPlayOnDeckItem = { item ->
                // Leave like Back (the session finishes and saves its
                // position), then open the pick in a fresh player.
                viewModel.onOnDeckItemChosen()
                exitPlayer(true) { latestOnPlayOnDeckItem(item.contentId, item.type) }
            },
            qualityOfferLabel = lowerQuality?.label?.takeIf { qualityOfferVisible },
        )
        if (watchParty != null) {
            TvWatchPartyPlayerOverlays(
                watchParty = watchParty,
                panelOpen = showPartyPanel,
                isInPictureInPictureMode = isInPictureInPictureMode,
                playerFocus = rootFocus,
                playerFocused = playerRootHasFocus,
                onPanelOpenChange = { showPartyPanel = it },
                exit = stopPlaybackAndExit,
            )
        }
    }
}

/**
 * The position poll and the ViewModel's requests to the player: local audio
 * switches, subtitle mounts, the pause mirror, seeks, and the playback speed.
 *
 * Split out of [TvPlayerScreen] to keep that composable's generated method
 * within ART's JIT limit (see [TvPlayerOverlays]).
 */
@Composable
private fun TvPlayerCommandEffects(
    videoBackend: VideoPlaybackBackend?,
    mediaController: MediaController?,
    sessionId: String?,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    viewModel: TvPlayerViewModel,
    watchParty: TvWatchPartyScreenController?,
    isPaused: Boolean,
    playWhenReadyReconciliationGate: PlayWhenReadyReconciliationGate,
    playbackSpeed: Double,
) {
    // Position polling — lifecycle-bounded so it doesn't outlive the screen.
    // Reads the player the backend mounts on, not the MediaController: a mount
    // on the session's ExoPlayer reaches the controller one main-looper hop
    // later, and a tick in that gap reported the previous item's position
    // (issue #715: Up Next replanned the next episode at the old one's credits).
    LaunchedEffect(videoBackend, sessionId, lifecycleOwner) {
        val player = videoBackend?.player ?: return@LaunchedEffect
        val timelineWindow = Timeline.Window()
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive && sessionId != null) {
                viewModel.onPositionChanged(
                    player.currentPosition,
                    player.duration.coerceAtLeast(0L),
                )
                // Mounted-transport extent for the VM's native-first seek
                // decision (see TvPlayerViewModel.mountedSeekableSourceRange).
                // A seekable window with a known length can serve any target
                // it spans without a server reanchor.
                if (!player.currentTimeline.isEmpty) {
                    player.currentTimeline.getWindow(
                        player.currentMediaItemIndex,
                        timelineWindow,
                    )
                    viewModel.onPlayerWindowChanged(
                        isSeekable = timelineWindow.isSeekable,
                        windowEndPlayerMs = if (timelineWindow.durationUs != C.TIME_UNSET) {
                            timelineWindow.durationUs / 1000
                        } else {
                            -1L
                        },
                    )
                }
                delay(500)
            }
        }
    }

    // Applies a local audio switch: the track is already in the mounted stream,
    // so it only needs selecting on the player. The ViewModel does not commit
    // on the strength of this call -- AudioTrackManager returns Unit and does
    // nothing silently if the group is gone -- it waits for onTracksChanged to
    // show the target selected.
    LaunchedEffect(videoBackend) {
        val backend = videoBackend ?: return@LaunchedEffect
        viewModel.pendingLocalAudioSelection.collect { request ->
            request ?: return@collect
            backend.selectAudioTrack(
                VideoPlayerTrackEntry(
                    index = request.targetOrdinal,
                    label = "",
                    language = null,
                    isSelected = true,
                ),
            )
        }
    }

    // The single path from the subtitle transaction adapter to the player.
    // Every request carries the owner that armed it, so the acknowledgement can
    // never be dropped for want of one. Mirrors the seekRequests idiom.
    LaunchedEffect(videoBackend) {
        val backend = videoBackend ?: return@LaunchedEffect
        viewModel.subtitleMountRequests.collect { request ->
            if (!viewModel.canApplySubtitleMount(request)) return@collect
            if (request.trackIndex == -1) {
                if (backend.selectSubtitle(null)) {
                    viewModel.onSubtitleSelectionApplied(request)
                } else {
                    viewModel.onSubtitleSelectionFailed(request)
                }
                return@collect
            }
            val selectedTrack = viewModel.uiState.value.subtitleTracks
                .firstOrNull { it.index == request.trackIndex }
                ?.toVideoTrackEntry()
            if (selectedTrack != null && backend.selectSubtitle(selectedTrack)) {
                viewModel.onSubtitleSelectionApplied(request)
            } else {
                viewModel.onSubtitleSelectionFailed(request)
            }
        }
    }

    // Remote set_audio_track / set_subtitle_track are latched and resolved in
    // the ViewModel after stable track identities exist. Only the transaction
    // adapter may emit a backend subtitle mount request.

    // Mirror user-intent pause state into the player. Kept separate from the
    // onPlayingChanged listener so a transient buffering stall can't flip the
    // pause icon or cancel the auto-hide timer.
    LaunchedEffect(mediaController, isPaused, playWhenReadyReconciliationGate) {
        val controller = mediaController ?: return@LaunchedEffect
        val desired = !isPaused
        if (controller.playWhenReady != desired) {
            if (playWhenReadyReconciliationGate.requestProgrammaticChange(desired)) {
                controller.playWhenReady = desired
            }
        }
    }

    // Seeks go to the same player the position poll reads. Through the
    // controller, the session player kept its pre-seek position for a looper
    // hop, and a poll in that gap could publish it.
    LaunchedEffect(videoBackend) {
        val player = videoBackend?.player ?: return@LaunchedEffect
        viewModel.seekRequests.collect { targetSec ->
            val targetMs = (targetSec * 1000).toLong()
            watchParty?.recordIssuedSeek(targetMs)
            player.seekTo(targetMs)
        }
    }

    // Apply per-profile playback speed to the MediaController (a Watch Party
    // runs at 1x or the room's correction rate instead).
    TvPlaybackSpeedEffect(mediaController, watchParty != null, viewModel, playbackSpeed)
}

/**
 * Registers this player with the SiloCast receiver for the screen's lifetime.
 *
 * Split out of [TvPlayerScreen] to keep that composable's generated method
 * within ART's JIT limit (see [TvPlayerOverlays]).
 */
@Composable
private fun TvSiloCastPlayerRegistration(
    siloCastReceiver: TvSiloCastReceiver,
    viewModel: TvPlayerViewModel,
    contentId: String,
    castLaunchId: String?,
    onStaleCastLaunch: () -> Unit,
    watchParty: TvWatchPartyScreenController?,
    mediaController: MediaController?,
    playbackSpeed: Double,
    subtitleDelayMs: Int,
    hdrEnabled: Boolean,
    subtitleAppearance: SubtitleAppearance,
) {
    val latestSiloCastPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val latestSiloCastSubtitleDelayMs by rememberUpdatedState(subtitleDelayMs)
    val latestSiloCastHdrEnabled by rememberUpdatedState(hdrEnabled)
    val latestSiloCastSubtitleAppearance by rememberUpdatedState(subtitleAppearance)
    val latestSiloCastMediaController by rememberUpdatedState(mediaController)
    DisposableEffect(siloCastReceiver, viewModel, contentId) {
        // In a Watch Party a phone's transport is one more input: the TV
        // membership's permissions decide, so a host's phone controls the
        // room and a guest's is refused with a notice. Stop ends only this
        // device's engagement. Solo casting is unchanged.
        val adapter = TvSiloCastPlayerAdapter(
            play = {
                if (watchParty != null) {
                    watchParty.setPlaying(play = true)
                } else {
                    viewModel.setPausedByViewer(false)
                    latestSiloCastMediaController?.play()
                }
            },
            pause = {
                if (watchParty != null) {
                    watchParty.setPlaying(play = false)
                } else {
                    viewModel.setPausedByViewer(true)
                    latestSiloCastMediaController?.pause()
                }
            },
            playPause = {
                if (watchParty != null) watchParty.togglePlayPause() else viewModel.onPlayPause()
            },
            seek = { seconds ->
                if (watchParty != null) watchParty.seek(seconds) else viewModel.seekImmediate(seconds)
            },
            stop = {
                watchParty?.leave()
                viewModel.remoteStop()
            },
            selectAudio = { index -> viewModel.remoteSelectAudio(index.toInt()) },
            selectSubtitle = { index -> viewModel.remoteSelectSubtitle(index?.toInt() ?: -1) },
            setPlaybackSpeed = { speed ->
                // Refused in a Watch Party, and never written to the preference.
                tvSiloCastPlaybackSpeed(inWatchParty = watchParty != null, requested = speed)?.let { applied ->
                    viewModel.onSetPlaybackSpeed(applied)
                    latestSiloCastMediaController?.playbackParameters = PlaybackParameters(applied.toFloat())
                }
            },
            // The phone offers the same server quality ladder as the HUD, so its pick
            // is applied the same way: the server re-plans the stream at that rung.
            setQuality = { qualityId ->
                switchTvPlaybackQuality(
                    viewModel,
                    watchParty,
                    qualityId.takeUnless { it == VIDEO_QUALITY_AUTO_ID } ?: PlaybackQuality.Auto.wireValue,
                )
            },
            setVideoGravity = { value ->
                viewModel.onVideoFillModeChanged(value.toSiloCastVideoFillMode())
            },
            setSubtitleSyncMs = viewModel::onSubtitleDelayChanged,
            setSubtitlePosition = { value ->
                viewModel.onSetSubtitleAppearance(
                    latestSiloCastSubtitleAppearance.copy(position = value.toSiloCastSubtitlePosition()),
                )
            },
            setVolume = { volume ->
                latestSiloCastMediaController?.let { controller ->
                    val next = volume.toFloat().coerceIn(0f, 1f)
                    siloCastReceiver.recordPlayerVolume(next.toDouble())
                    controller.volume = next
                }
            },
            setMuted = { muted ->
                latestSiloCastMediaController?.let { controller ->
                    siloCastReceiver.recordPlayerMuted(muted, controller.volume.toDouble())
                    controller.volume = if (muted) 0f else siloCastReceiver.retainedPlayerVolume().toFloat()
                }
            },
            playNext = viewModel::playNextEpisodeNow,
            // A phone's launch never silently replaces the party player.
            launchRefusal = { watchParty?.refuseLaunch() },
        )
        val registration = siloCastReceiver.registerPlayer(
            adapter = adapter,
            launchId = castLaunchId,
            onStaleLaunch = onStaleCastLaunch,
        ) {
            val volumeState = siloCastReceiver.resolvePlayerVolume(
                currentVolume = latestSiloCastMediaController?.volume?.toDouble(),
            )
            viewModel.uiState.value.toSiloCastPlaybackState(
                // A Watch Party plays at 1x; its correction rate is never shown.
                playbackSpeed = if (watchParty != null) 1.0 else latestSiloCastPlaybackSpeed,
                hdrEnabled = latestSiloCastHdrEnabled,
                subtitleDelayMs = latestSiloCastSubtitleDelayMs,
                subtitleAppearance = latestSiloCastSubtitleAppearance,
                volumeState = volumeState,
            )
        }
        onDispose { registration.close() }
    }
}

/**
 * Idle controls overlay — bottom-anchored gradient scrim with title + time +
 * progress bar above the transport cluster. Mirrors the tvOS idle overlay
 * pattern (spec §4.1) without yet wiring the full interactive scrubber, which
 * needs an ExoPlayer-backed scrub state machine that's a separate concern.
 */
@Composable
private fun TvPlayerIdleOverlay(
    title: String,
    seriesTitle: String? = null,
    // "MOVIE · 2026" or "SEVERANCE · S2:E4" above the title.
    eyebrow: String?,
    clearLogoUrl: String? = null,
    overview: String? = null,
    metadataBadges: List<String> = emptyList(),
    metadataLine: String? = null,
    // What the Subtitles button says ("English", "Off").
    subtitlesValue: String?,
    audioValue: String? = null,
    qualityValue: String? = null,
    aspectValue: String? = null,
    optionsValue: String? = null,
    subtitleOptions: List<TvCinemaDockOption> = emptyList(),
    audioOptions: List<TvCinemaDockOption> = emptyList(),
    qualityOptions: List<TvCinemaDockOption> = emptyList(),
    aspectOptions: List<TvCinemaDockOption> = emptyList(),
    chapterOptions: List<TvCinemaDockOption> = emptyList(),
    quickOptions: List<TvCinemaDockOption> = emptyList(),
    statsOptions: List<TvCinemaDockOption> = emptyList(),
    requestedSection: TvCinemaDockSectionRequest? = null,
    positionSec: Double,
    durationSec: Double,
    isPaused: Boolean,
    isScrubbing: Boolean,
    scrubPreviewSec: Double,
    scrubThumbnail: androidx.compose.ui.graphics.ImageBitmap?,
    bufferedAheadSec: Double,
    chapters: List<org.siloserver.silo.model.catalog.VersionChapter>,
    markers: org.siloserver.silo.domain.player.MarkerTimeline,
    onPlayPause: () -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onBeginScrub: () -> Unit,
    onUpdateScrub: (Double) -> Unit,
    onCommitScrub: () -> Unit,
    onCancelScrub: () -> Unit,
    focusRequest: TvIdleOverlayFocusRequest,
    onOpenHUD: () -> Unit,
    onOpenQuickSubtitles: () -> Unit,
    /** Non-null only while a next episode is resolved and not already shown. */
    onUpNext: (() -> Unit)? = null,
    onClose: () -> Unit,
    // Watch Together transport authority. Solo playback leaves both true.
    // A guest who can't seek gets a no-op scrubber/skip; a guest who can't
    // play/pause (host_only policy) gets a no-op play/pause.
    transportEnabled: Boolean = true,
    playPauseEnabled: Boolean = true,
    /** Resolved video intervals behind [onSkipBack]/[onSkipForward]. */
    skipBackSeconds: Int = LEGACY_TV_VIDEO_SEEK_INTERVALS.backSeconds,
    skipForwardSeconds: Int = LEGACY_TV_VIDEO_SEEK_INTERVALS.forwardSeconds,
    /**
     * Whether Center may toggle playback after committing a scrub.
     *
     * False in a Watch Together room. There, the commit and the play/pause are
     * two independently launched room requests, and the play/pause carries the
     * live position rather than the committed one — so it can land after the
     * seek and pull every participant back to where the scrub started. Solo
     * playback applies both locally and in order, so it keeps the behaviour.
     */
    canToggleAfterCommit: Boolean = true,
    playbackSpeed: Double = 1.0,
) {
    val scrubberFocus = remember { FocusRequester() }
    val playPauseFocus = remember { FocusRequester() }
    var idleOverlayHasFocus by remember { mutableStateOf(false) }
    // Observed per ROW, not for the overlay as a whole. `idleOverlayHasFocus` is
    // hasFocus on the overlay's root, so it is already true whenever ANY control
    // holds focus — including the scrubber. Using it as the arrival test made
    // every request from inside the overlay a no-op: D-pad Down on the scrub bar
    // asks for the transport, the retry loop sees "already focused" and never
    // requests, and focus stays on the bar. That is why reaching the controls
    // needed a Back (which hides the overlay, clearing the flag) before Down.
    var scrubberHasFocus by remember { mutableStateOf(false) }
    var transportHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(focusRequest.nonce) {
        val overlayTarget = when (focusRequest.target) {
            TvIdleOverlayFocusTarget.Scrubber -> scrubberFocus
            TvIdleOverlayFocusTarget.Transport -> playPauseFocus
        }
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = overlayTarget::requestFocus,
            isFocused = {
                when (focusRequest.target) {
                    TvIdleOverlayFocusTarget.Scrubber -> scrubberHasFocus
                    TvIdleOverlayFocusTarget.Transport -> transportHasFocus
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .onFocusChanged { idleOverlayHasFocus = it.hasFocus }
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                when (
                    tvPlayerIdleOverlayRemoteKeyAction(
                        keyCode = event.nativeKeyEvent.keyCode,
                        action = event.nativeKeyEvent.action,
                        repeatCount = event.nativeKeyEvent.repeatCount,
                        metaState = event.nativeKeyEvent.metaState,
                    )
                ) {
                    TvPlayerRemoteKeyAction.PlayPause -> {
                        onPlayPause()
                        true
                    }
                    TvPlayerRemoteKeyAction.FocusTransport -> {
                        playPauseFocus.claimFocusOrReport(
                            target = "player_transport",
                            action = "remote_focus_transport",
                        )
                        true
                    }
                    TvPlayerRemoteKeyAction.SkipBack -> {
                        onSkipBack()
                        true
                    }
                    TvPlayerRemoteKeyAction.SkipForward -> {
                        onSkipForward()
                        true
                    }
                    // OpenPlaybackHud can't originate here — this surface leaves
                    // dpadDownOpensHud off, because with the overlay up Down is
                    // how focus reaches the transport row. Handled so the branch
                    // stays exhaustive if that ever changes.
                    TvPlayerRemoteKeyAction.OpenSettingsHud,
                    TvPlayerRemoteKeyAction.OpenPlaybackHud,
                    -> {
                        onOpenHUD()
                        true
                    }
                    // The activity-level remote key bridge acts on Stop before
                    // Compose sees it; consume any copy that gets here.
                    TvPlayerRemoteKeyAction.Stop,
                    TvPlayerRemoteKeyAction.ConsumeOnly,
                    -> true
                    null -> false
                }
            },
    ) {
        val editorialScrimAlpha by animateFloatAsState(
            targetValue = if (isPaused && !isScrubbing) 1f else 0f,
            animationSpec = tween(260),
            label = "editorialPauseScrim",
        )
        val headerAlpha by animateFloatAsState(
            targetValue = if (isScrubbing) 0.14f else 1f,
            animationSpec = tween(160),
            label = "pauseHeaderScrubDim",
        )
        val obsidian = org.siloserver.silo.tv.ui.theme.DarkBackground

        // Warm obsidian top scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.00f to obsidian.copy(alpha = if (isPaused) 0.56f else 0.76f),
                        0.55f to obsidian.copy(alpha = if (isPaused) 0.18f else 0.34f),
                        1.00f to Color.Transparent,
                    ),
                ),
        )

        // Style 3: Warm left-side editorial gradient when paused (fades out on scrub or play)
        if (editorialScrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = editorialScrimAlpha }
                    .background(
                        Brush.horizontalGradient(
                            0.00f to obsidian.copy(alpha = 0.90f),
                            0.42f to obsidian.copy(alpha = 0.58f),
                            0.74f to obsidian.copy(alpha = 0.08f),
                            1.00f to Color.Transparent,
                        ),
                    ),
            )
        }

        // Bottom warm obsidian scrim anchoring the scrubber & floating silk capsules
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.42f to obsidian.copy(alpha = 0.62f),
                        1.00f to obsidian.copy(alpha = 0.94f),
                    ),
                ),
        )

        val currentLabelSec = playerScrubberLabelPosition(positionSec, scrubPreviewSec, isScrubbing)
        val topRemainingSec = (durationSec - currentLabelSec).coerceAtLeast(0.0)
        val topEndTimeLabel = org.siloserver.silo.common.player.rememberPlayerEndTimeLabel(topRemainingSec, playbackSpeed)
        val activeChapterIdx = remember(chapters, currentLabelSec) {
            chapters.indexOfLast { currentLabelSec >= it.startSeconds }
        }
        val activeChapter = chapters.getOrNull(activeChapterIdx)

        // Clean borderless Top-Right Wall Clock + Finish Time (ZERO corner-notched box!)
        if (!topEndTimeLabel.isNullOrBlank()) {
            val nowTimeLabel = remember(topEndTimeLabel) {
                java.time.LocalTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        end = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                        top = org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset,
                    )
                    .graphicsLayer { alpha = headerAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                androidx.tv.material3.Text(
                    text = nowTimeLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TvPlayerChrome.Paper,
                    maxLines = 1,
                )
                androidx.tv.material3.Text(
                    text = "·",
                    fontSize = 14.sp,
                    color = TvPlayerChrome.Paper.copy(alpha = 0.34f),
                    maxLines = 1,
                )
                androidx.tv.material3.Text(
                    text = topEndTimeLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TvPlayerChrome.Accent,
                    maxLines = 1,
                )
            }
        }

        // Plain typographic spec readout (no boxed monospace chips!)
        val plainSpecLine = remember(metadataBadges, metadataLine) {
            when {
                metadataBadges.isNotEmpty() -> metadataBadges.joinToString("  ·  ")
                !metadataLine.isNullOrBlank() -> metadataLine
                else -> null
            }
        }

        val resolvedLogoUrl = titleLogoUrl(clearLogoUrl)
        var logoFailed by remember(resolvedLogoUrl) { mutableStateOf(false) }
        val hasClearLogo = !resolvedLogoUrl.isNullOrBlank() && !logoFailed
        val showEpisodeOrFallbackTitle = when {
            !hasClearLogo -> title.isNotBlank()
            !seriesTitle.isNullOrBlank() && title.isNotBlank() && !title.equals(seriesTitle, ignoreCase = true) -> true
            else -> false
        }

        val crumbText = buildString {
            append(if (isPaused) "PAUSED" else "PLAYING")
            eyebrow?.takeIf { it.isNotBlank() }?.let {
                append("  ·  ")
                append(it.uppercase())
            }
        }

        // STYLE 3: Editorial Pause Stage (lower-left above scrubber when paused; compact top-left when playing)
        Column(
            modifier = Modifier
                .align(if (isPaused) Alignment.BottomStart else Alignment.TopStart)
                .padding(
                    start = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                    end = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                    top = if (isPaused) 0.dp else org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset,
                    bottom = if (isPaused) 146.dp else 0.dp,
                )
                .widthIn(max = 560.dp)
                .graphicsLayer { alpha = headerAlpha },
            verticalArrangement = Arrangement.spacedBy(if (isPaused) 9.dp else 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPaused) SiloPeach else Color(0xFF4ADE80)),
                )
                TvPageBreadcrumb(text = crumbText)
            }

            if (hasClearLogo) {
                val logoContext = LocalContext.current
                val logoRequest = remember(resolvedLogoUrl) {
                    ImageRequest.Builder(logoContext)
                        .data(resolvedLogoUrl)
                        .crossfade(false)
                        .trimTransparentLogo()
                        .build()
                }
                AsyncImage(
                    model = logoRequest,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { logoFailed = true },
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .heightIn(max = if (isPaused) 58.dp else 44.dp),
                )
            }

            if (showEpisodeOrFallbackTitle) {
                androidx.tv.material3.Text(
                    text = title,
                    style = if (hasClearLogo) {
                        TvPlayerType.Title.copy(fontSize = 19.sp, lineHeight = 24.sp)
                    } else {
                        TvPlayerType.Title.copy(fontSize = if (isPaused) 28.sp else 23.sp)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            plainSpecLine?.let { specs ->
                androidx.tv.material3.Text(
                    text = specs,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TvPlayerChrome.Paper.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isPaused) {
                overview?.trim()?.takeIf { it.isNotBlank() }?.let { synopsis ->
                    androidx.tv.material3.Text(
                        text = synopsis,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = TvPlayerChrome.Paper.copy(alpha = 0.76f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 520.dp),
                    )
                }

                if (activeChapter != null) {
                    val chapterPillShape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(chapterPillShape)
                            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.74f))
                            .border(1.dp, org.siloserver.silo.tv.ui.theme.OpsBorderSubtle, chapterPillShape)
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.tv.material3.Text(
                            text = "CH ${activeChapterIdx + 1}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp,
                            color = TvPlayerChrome.Accent,
                            maxLines = 1,
                        )
                        activeChapter.title.takeIf { it.isNotBlank() }?.let { chTitle ->
                            androidx.tv.material3.Text(
                                text = chTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TvPlayerChrome.Paper.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        androidx.tv.material3.Text(
                            text = "·  ${formatScrubberTime(activeChapter.startSeconds)}",
                            fontSize = 11.5.sp,
                            color = TvPlayerChrome.Graphite,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // BOTTOM CONSOLE (Obsidian Silk Chapter Scrubber + Floating Split Silk Capsules)
        val dockAlpha by animateFloatAsState(
            targetValue = if (isScrubbing) 0.22f else 1f,
            animationSpec = tween(160),
            label = "cinemaDockScrubDim",
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(
                    start = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                    end = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                    top = 16.dp,
                    bottom = TvPlayerChrome.BottomInset,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top of Console: Chapter-Segmented Silk Scrubber (NO clip so trickplay preview floats cleanly above!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(6f),
            ) {
                TvPlayerScrubber(
                    modifier = Modifier.onFocusChanged { scrubberHasFocus = it.hasFocus },
                    positionSec = positionSec,
                    durationSec = durationSec,
                    bufferedAheadSec = bufferedAheadSec,
                    isScrubbing = isScrubbing,
                    scrubPreviewSec = scrubPreviewSec,
                    previewThumbnail = scrubThumbnail,
                    chapters = chapters.map {
                        ChapterInfo(
                            timeSec = it.startSeconds,
                            title = it.title.ifBlank { null },
                        )
                    },
                    markers = markers,
                    cancelOnBlur = false,
                    skipBackSeconds = skipBackSeconds,
                    skipForwardSeconds = skipForwardSeconds,
                    onSkipBack = onSkipBack,
                    onSkipForward = onSkipForward,
                    onBeginScrub = onBeginScrub,
                    onUpdateScrub = onUpdateScrub,
                    onCommitScrub = onCommitScrub,
                    onCancelScrub = onCancelScrub,
                    onRequestFocus = scrubberFocus,
                    onPlayPause = onPlayPause,
                    canToggleAfterCommit = canToggleAfterCommit,
                    playbackSpeed = playbackSpeed,
                    onMoveDownToTransport = {
                        playPauseFocus.claimFocusOrReport(
                            target = "player_transport",
                            action = "scrubber_move_down",
                        )
                    },
                    onMoveUpToTransport = null,
                    onExitWhenIdle = onClose,
                )
            }

            // Bottom of Console: Split Floating Obsidian Silk Pill Capsules
            TvPlayerTransportCluster(
                modifier = Modifier
                    .zIndex(2f)
                    .graphicsLayer { alpha = dockAlpha }
                    .onFocusChanged { transportHasFocus = it.hasFocus },
                subtitlesValue = subtitlesValue,
                audioValue = audioValue,
                qualityValue = qualityValue,
                aspectValue = aspectValue,
                optionsValue = optionsValue,
                subtitleOptions = subtitleOptions,
                audioOptions = audioOptions,
                qualityOptions = qualityOptions,
                aspectOptions = aspectOptions,
                chapterOptions = chapterOptions,
                quickOptions = quickOptions,
                statsOptions = statsOptions,
                requestedSection = requestedSection,
                isPlaying = !isPaused,
                skipBackSeconds = skipBackSeconds,
                skipForwardSeconds = skipForwardSeconds,
                onSkipBack = onSkipBack,
                onPlayPause = onPlayPause,
                onSkipForward = onSkipForward,
                onOpenQuickSubtitles = onOpenQuickSubtitles,
                onUpNext = onUpNext,
                onOpenHUD = onOpenHUD,
                onClose = onClose,
                playPauseFocus = playPauseFocus,
                onMoveUpToScrubber = {
                    scrubberFocus.claimFocusOrReport(
                        target = "player_scrubber",
                        action = "transport_move_up",
                    )
                },
                onMoveDownToScrubber = null,
            )
        }

    }
}

/**
 * The small line above the player title: "SEVERANCE · S2:E4" for an episode
 * (whose title is the episode's own), "MOVIE · 2026" for a film.
 */
@Composable
internal fun tvPlayerEyebrow(state: TvPlayerViewModel.UiState): String? {
    val series = state.seriesTitle?.takeIf { it.isNotBlank() }
    if (series != null) {
        val code = state.seasonNumber?.let { season ->
            state.episodeNumber?.let {
                EpisodeLabel.text(season, it, state.episodeLabels, state.episodeAirDate, EpisodeCodeStyle.Colon).text()
            }
        }
        return listOfNotNull(series, code).joinToString(" · ")
    }
    val kind = stringResource(CommonR.string.player_eyebrow_movie).takeIf { state.contentType == "movie" }
    return listOfNotNull(kind, state.year?.let { LocaleFormat.integer(it, currentNumberLocale()) }).joinToString(" · ").ifBlank { null }
}

private fun formatPauseMetadataBadges(
    resolution: String?,
    videoCodec: String?,
    audioSummary: String?,
    year: Int?,
): List<String> = buildList {
    resolution?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        val upper = raw.uppercase()
        add(if (upper.contains("2160")) "4K" else upper)
    }
    videoCodec?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        val upper = raw.uppercase()
        val label = when {
            upper.startsWith("HVC") || upper.startsWith("HEVC") || upper.startsWith("H265") || upper.contains("HEVC") -> "HEVC"
            upper.startsWith("AVC") || upper.startsWith("H264") -> "H.264"
            upper.startsWith("AV01") || upper.contains("AV1") -> "AV1"
            upper.startsWith("VP09") || upper.contains("VP9") -> "VP9"
            upper.startsWith("DVH") || upper.startsWith("DOVI") -> "DV"
            else -> upper.substringBefore('.').take(8)
        }
        if (label.isNotBlank() && label !in this) add(label)
    }
    audioSummary?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        val upper = raw.uppercase()
        if (upper != "UND" && upper != "UNKNOWN") add(upper)
    }
    year?.let { add(it.toString()) }
}

@Composable
private fun formatSleepCountdown(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val m = s / 60
    val sec = LocaleFormat.integer(s % 60)
    return if (m > 0) {
        stringResource(CommonR.string.catalog_runtimeMinutesSeconds, LocaleFormat.integer(m), sec)
    } else {
        stringResource(CommonR.string.catalog_runtimeSeconds, sec)
    }
}

@Composable
private fun TvQuickSubtitlePicker(
    presentation: TvSubtitleHudPresentation,
    onSelect: (SubtitleIdentity) -> Unit,
    onSelectionComplete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val checkedRow = presentation.rows.firstOrNull { row -> row.checked }
    val focusedRow = presentation.rows.firstOrNull { row -> row.focused }
    val unsupportedFormat = stringResource(CommonR.string.subtitle_trackUnsupportedFormat)
    val applying = stringResource(CommonR.string.player_hud_applying)
    val options = presentation.rows.map { row ->
        HudPickerOption(
            id = row.stableId,
            label = if (row.applying) "${row.label} · $applying" else row.label,
            detail = unsupportedFormat.takeIf { row.unplayable },
            enabled = !row.unplayable,
        )
    }

    // Rendered as an in-window overlay, NOT a Dialog. A Dialog is a separate
    // window; laying a translucent window over the video SurfaceView forces
    // SurfaceFlinger off the hardware overlay onto GPU composition, which
    // stutters playback for a frame or two as the picker appears (visible on
    // Shield). Drawing in the player's own window leaves the video overlay
    // undisturbed. HudPickerDialog self-focuses and traps D-pad internally;
    // Back-to-dismiss is provided here since there's no Dialog to own it.
    BackHandler(enabled = true, onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        HudPickerDialog(
            presentation = HudPickerPresentation(
                title = stringResource(CommonR.string.player_hud_subtitles),
                options = options,
                selectedId = checkedRow?.stableId
                    ?: presentation.rows.firstOrNull()?.stableId.orEmpty(),
                focusedId = focusedRow?.stableId
                    ?: checkedRow?.stableId
                    ?: presentation.rows.firstOrNull()?.stableId.orEmpty(),
                closeOnSelect = false,
                onFocused = presentation.onFocused,
                onSelect = { stableId ->
                    dispatchTvQuickSubtitlePickerSelection(
                        presentation = presentation,
                        stableId = stableId,
                        onSelect = onSelect,
                        onSelectionComplete = onSelectionComplete,
                    )
                },
            ),
            onClose = onDismiss,
        )
    }
}

/**
 * Top-end Watch Party pill: the live member count, and the party code for a
 * member who can manage the room (host).
 */
@Composable
private fun TvRoomIndicator(
    memberCount: Int,
    joinCode: String?,
) {
    Column(
        modifier = Modifier
            .clip(SiloOpsCompactButtonShape)
            .background(OpsSurfaceTranslucent)
            .border(1.dp, OpsBorderIdle, SiloOpsCompactButtonShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        androidx.tv.material3.Text(
            text = pluralStringResource(CommonR.plurals.player_watchParty_watching, memberCount, memberCount),
            color = Color.White,
            style = androidx.tv.material3.MaterialTheme.typography.labelLarge,
        )
        if (joinCode != null) {
            androidx.tv.material3.Text(
                text = stringResource(CommonR.string.player_watchParty_partyCode, joinCode),
                color = Color.White.copy(alpha = 0.80f),
                style = androidx.tv.material3.MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/**
 * End-of-playback Up-Next overlay (mirrors tvOS `PlayerNextUpScreen`). A 16:9
 * mini-player pane on the left containing the mounted player, beside a
 * next-episode panel on the right: an "Up Next" / "Playing Next" eyebrow,
 * series and episode metadata, a Play Now
 * primary button, a Keep Watching dismiss button, a Back button, an auto-play
 * countdown ring (a card raised at the end counts a wall clock to zero and then
 * plays the next episode; one raised at the credits marker mirrors the
 * remaining playback time and waits for the stream to actually end), and
 * finished / loading states when no next episode is available.
 *
 * Replaces the old "Still watching?" dialog as the sole end-of-playback
 * surface; the pass-out gate now manifests as the overlay appearing WITHOUT a
 * countdown ring (the user must explicitly choose).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
private fun TvPlayerNextUpOverlay(
    nextEpisode: NextEpisodeState?,
    seriesClearLogoUrl: String? = null,
    videoEnded: Boolean,
    countdownSeconds: Int?,
    countdownTotalSeconds: Int,
    autoPlayEnabled: Boolean,
    onPlayNow: () -> Unit,
    onKeepWatching: () -> Unit,
    onToggleAutoPlay: () -> Unit,
    onBack: () -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    spinnerVisible: Boolean = false,
    shuffle: TvShuffleUiState? = null,
    onPickAnother: () -> Unit = {},
    onStopShuffling: () -> Unit = {},
    onDeckItems: List<TvOnDeckItem> = emptyList(),
    onPlayOnDeckItem: (TvOnDeckItem) -> Unit = {},
) {
    val primaryFocus = remember { FocusRequester() }
    var upNextHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(nextEpisode?.contentId, videoEnded) {
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = primaryFocus::requestFocus,
            isFocused = { upNextHasFocus },
        )
    }

    var overlayCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var paneCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var paneBoundsInRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val obsidian = org.siloserver.silo.tv.ui.theme.DarkBackground

    BoxWithConstraints(
        modifier = Modifier
            .onFocusChanged { upNextHasFocus = it.hasFocus }
            .onGloballyPositioned { overlayCoordinates = it }
            .fillMaxSize(),
    ) {
        val horizontalInset = 52.dp
        val cardSpacing = 14.dp
        val onDeckCardWidth = (maxWidth - horizontalInset * 2 - cardSpacing * 4) / 5
        val spoilers = org.siloserver.silo.common.cards.LocalEpisodeSpoilerPrefs.current
        val backdrop = nextEpisode
            ?.takeUnless { it.isEpisode && spoilers.hidesImage(it.isUnwatched, it.stillIsEpisodeStill) }
            ?.stillUrl?.takeIf { it.isNotBlank() }?.let { it to null }
            ?: onDeckItems.firstNotNullOfOrNull { item ->
                when {
                    item.seriesBackdropUrl != null -> item.seriesBackdropUrl to item.seriesBackdropThumbhash
                    spoilers.hidesImage(item.unwatchedEpisode, item.artIsEpisodeStill) -> null
                    else -> item.artUrl to item.artThumbhash
                }
            }

        // Full-bleed upcoming episode backdrop with rounded cutout hole for live credits PiP.
        TvNextUpBackdrop(
            url = backdrop?.first,
            thumbhash = backdrop?.second,
            hole = {
                paneBoundsInRoot
                val overlay = overlayCoordinates
                val pane = paneCoordinates
                if (overlay != null && pane != null && overlay.isAttached && pane.isAttached) {
                    overlay.localBoundingBoxOf(pane)
                } else {
                    null
                }
            },
        )

        // Warm Obsidian Silk left + bottom cinema scrims (zero cool blue slate).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to obsidian.copy(alpha = 0.95f),
                        0.46f to obsidian.copy(alpha = 0.72f),
                        0.76f to obsidian.copy(alpha = 0.18f),
                        1.0f to obsidian.copy(alpha = 0.34f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to obsidian.copy(alpha = 0.56f),
                        0.36f to Color.Transparent,
                        0.72f to obsidian.copy(alpha = 0.86f),
                        1.0f to obsidian,
                    ),
                ),
        )

        CompositionLocalProvider(LocalBringIntoViewSpec provides TvSmoothBringIntoViewSpec) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ---- Top Row: Left Countdown Strip | Right Live Credits PiP ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = horizontalInset, end = horizontalInset, top = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val countdownLabel = when {
                            nextEpisode == null -> if (videoEnded) {
                                stringResource(CommonR.string.upNext_headingFinished).displayUppercase()
                            } else {
                                stringResource(CommonR.string.upNext_headingNothing).displayUppercase()
                            }
                            countdownSeconds != null -> "UP NEXT IN ${countdownSeconds}S"
                            videoEnded -> stringResource(CommonR.string.upNext_headingEnded).displayUppercase()
                            else -> stringResource(CommonR.string.upNext_heading).displayUppercase()
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.5.dp)
                                    .clip(CircleShape)
                                    .background(SiloPeach),
                            )
                            androidx.tv.material3.Text(
                                text = countdownLabel,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = SiloPeach,
                            )
                            if (countdownSeconds != null && countdownTotalSeconds > 0) {
                                val fraction = (countdownSeconds.toFloat() / countdownTotalSeconds.toFloat())
                                    .coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .width(168.dp)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((1f - fraction + 0.04f).coerceIn(0.04f, 1f))
                                            .height(3.5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(SiloPeach, TvPlayerChrome.Paper),
                                                ),
                                            ),
                                    )
                                }
                            }
                        }
                        shuffle?.scopeLabel?.let { scope ->
                            val chipShape = RoundedCornerShape(999.dp)
                            Row(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.84f))
                                    .border(1.dp, org.siloserver.silo.tv.ui.theme.OpsBorderSubtle, chipShape)
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                androidx.tv.material3.Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = null,
                                    tint = SiloPeach,
                                    modifier = Modifier.size(13.dp),
                                )
                                androidx.tv.material3.Text(
                                    text = stringResourceWithNames(CommonR.string.upNext_shuffling, scope),
                                    color = TvPlayerChrome.Paper.copy(alpha = 0.84f),
                                    style = androidx.tv.material3.MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Top-Right Framed 16:9 Live Credits PiP
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val pipShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .width((this@BoxWithConstraints.maxWidth * 0.24f).coerceIn(220.dp, 296.dp))
                                .aspectRatio(16f / 9f)
                                .onGloballyPositioned {
                                    paneCoordinates = it
                                    paneBoundsInRoot = it.boundsInRoot()
                                    onVideoBoundsChanged(it.videoViewportBounds())
                                }
                                .clip(pipShape)
                                .border(
                                    width = 1.5.dp,
                                    color = Color.White.copy(alpha = 0.24f),
                                    shape = pipShape,
                                )
                                .clickable { if (!videoEnded) onKeepWatching() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (spinnerVisible) TvPlayerLoadingSpinner()
                        }
                        androidx.tv.material3.Text(
                            text = if (videoEnded) "PLAYBACK ENDED" else "LIVE CREDITS · SELECT TO EXPAND",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.1.sp,
                            color = TvPlayerChrome.Paper.copy(alpha = 0.50f),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // ---- Mid-Left Obsidian Silk Editorial Stage ----
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset)
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (nextEpisode != null) {
                        val nextEndLabel = if (nextEpisode.runtimeMinutes > 0) {
                            org.siloserver.silo.common.player.rememberPlayerEndTimeLabel(
                                nextEpisode.runtimeMinutes * 60.0,
                                1.0,
                            )
                        } else null

                        val resolvedLogoUrl = if (nextEpisode.isEpisode) titleLogoUrl(seriesClearLogoUrl) else null
                        var logoFailed by remember(resolvedLogoUrl) { mutableStateOf(false) }
                        val showLogo = !resolvedLogoUrl.isNullOrBlank() && !logoFailed
                        if (showLogo) {
                            val logoContext = LocalContext.current
                            val logoReq = remember(resolvedLogoUrl) {
                                ImageRequest.Builder(logoContext)
                                    .data(resolvedLogoUrl)
                                    .crossfade(false)
                                    .trimTransparentLogo()
                                    .build()
                            }
                            AsyncImage(
                                model = logoReq,
                                contentDescription = nextEpisode.seriesTitle ?: nextEpisode.title,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                onError = { logoFailed = true },
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .heightIn(max = 50.dp),
                            )
                        } else {
                            nextEpisode.seriesTitle?.takeIf { it.isNotBlank() }?.let { seriesName ->
                                androidx.tv.material3.Text(
                                    text = seriesName.displayUppercase(),
                                    color = SiloPeach,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                    maxLines = 1,
                                )
                            }
                        }

                        val primaryTitle = if (nextEpisode.isEpisode) {
                            val code = EpisodeLabel.text(
                                nextEpisode.seasonNumber,
                                nextEpisode.episodeNumber,
                                nextEpisode.episodeLabels,
                                nextEpisode.airDate,
                                EpisodeCodeStyle.Colon,
                            ).text()
                            val epTitle = nextEpisode.title ?: stringResource(CommonR.string.upNext_nextEpisode)
                            if (code.isNotBlank()) "$code · $epTitle" else epTitle
                        } else {
                            nextEpisode.title ?: stringResource(CommonR.string.upNext_nextEpisode)
                        }
                        androidx.tv.material3.Text(
                            text = primaryTitle,
                            color = TvPlayerChrome.Paper,
                            style = androidx.tv.material3.MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 31.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        // Clean dot-separated metadata + champagne finish time
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val leadingParts = buildList {
                                if (nextEpisode.isEpisode && nextEpisode.seasonNumber > 0) {
                                    add("Season ${nextEpisode.seasonNumber}")
                                }
                                if (nextEpisode.isEpisode && nextEpisode.episodeNumber > 0) {
                                    add("Episode ${nextEpisode.episodeNumber}")
                                }
                                if (nextEpisode.runtimeMinutes > 0) {
                                    add("${nextEpisode.runtimeMinutes}m")
                                }
                            }
                            if (leadingParts.isNotEmpty()) {
                                androidx.tv.material3.Text(
                                    text = leadingParts.joinToString("  ·  "),
                                    fontSize = 13.sp,
                                    color = TvPlayerChrome.Paper.copy(alpha = 0.78f),
                                    maxLines = 1,
                                )
                            }
                            if (nextEndLabel != null) {
                                if (leadingParts.isNotEmpty()) {
                                    androidx.tv.material3.Text(
                                        text = "·",
                                        fontSize = 13.sp,
                                        color = SiloPeach.copy(alpha = 0.45f),
                                    )
                                }
                                androidx.tv.material3.Text(
                                    text = nextEndLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SiloPeach,
                                    maxLines = 1,
                                )
                            }
                        }

                        val hidesOverview = org.siloserver.silo.common.cards.LocalEpisodeSpoilerPrefs.current
                            .hidesOverview(nextEpisode.isUnwatched)
                        nextEpisode.overview?.takeIf { it.isNotBlank() && !hidesOverview }?.let { overview ->
                            androidx.tv.material3.Text(
                                text = overview,
                                color = TvPlayerChrome.Paper.copy(alpha = 0.78f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 580.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Obsidian Silk Action Pills (no redundant Back button — remote Back exits)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TvUpNextSilkPill(
                                label = stringResource(CommonR.string.upNext_playNow),
                                primary = true,
                                icon = Icons.Filled.PlayArrow,
                                onClick = onPlayNow,
                                modifier = Modifier.focusRequester(primaryFocus),
                            )
                            if (!videoEnded) {
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.upNext_keepWatching),
                                    primary = false,
                                    onClick = onKeepWatching,
                                )
                            }
                            TvUpNextSilkPill(
                                label = stringResource(
                                    if (autoPlayEnabled) CommonR.string.upNext_autoPlayOn else CommonR.string.upNext_autoPlayOff,
                                ),
                                primary = false,
                                subtle = true,
                                statusDotColor = if (autoPlayEnabled) SiloPeach else TvPlayerChrome.Paper.copy(alpha = 0.35f),
                                onClick = onToggleAutoPlay,
                            )
                            if (shuffle != null) {
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.upNext_pickAnother),
                                    primary = false,
                                    enabled = !shuffle.pickingAnother,
                                    onClick = onPickAnother,
                                )
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.upNext_stopShuffling),
                                    primary = false,
                                    subtle = true,
                                    onClick = onStopShuffling,
                                )
                            }
                        }

                        shuffle?.message?.let { message ->
                            androidx.tv.material3.Text(
                                text = tvPlayerMessageText(message),
                                color = Color(0xFFFCA5A5),
                                style = androidx.tv.material3.MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        androidx.tv.material3.Text(
                            text = stringResource(
                                if (videoEnded) CommonR.string.upNext_endOfPlayback else CommonR.string.upNext_almostFinished,
                            ),
                            color = TvPlayerChrome.Paper,
                            style = androidx.tv.material3.MaterialTheme.typography.headlineLarge,
                        )
                        androidx.tv.material3.Text(
                            text = stringResource(
                                if (shuffle != null) CommonR.string.upNext_shuffleDone else CommonR.string.upNext_noNext,
                            ),
                            color = TvPlayerChrome.Paper.copy(alpha = 0.70f),
                            style = androidx.tv.material3.MaterialTheme.typography.bodyLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!videoEnded) {
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.upNext_keepWatching),
                                    primary = true,
                                    onClick = onKeepWatching,
                                    modifier = Modifier.focusRequester(primaryFocus),
                                )
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.common_back),
                                    primary = false,
                                    onClick = onBack,
                                )
                            } else {
                                TvUpNextSilkPill(
                                    label = stringResource(CommonR.string.common_back),
                                    primary = true,
                                    onClick = onBack,
                                    modifier = Modifier.focusRequester(primaryFocus),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (onDeckItems.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalInset)
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.08f)),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TvNextUpOnDeckRow(
                        items = onDeckItems,
                        cardWidth = onDeckCardWidth,
                        cardSpacing = cardSpacing,
                        horizontalInset = horizontalInset,
                        onPlay = onPlayOnDeckItem,
                    )
                } else {
                    Spacer(modifier = Modifier.height(26.dp))
                }
            }
        }
    }
}

@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
private fun TvUpNextSilkPill(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtle: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    statusDotColor: Color? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(999.dp)
    val idleBg = when {
        primary -> org.siloserver.silo.tv.ui.theme.FocusedContainer
        subtle -> Color.White.copy(alpha = 0.05f)
        else -> org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.78f)
    }
    val idleFg = when {
        primary -> org.siloserver.silo.tv.ui.theme.FocusedContent
        subtle -> SiloPeach
        else -> TvPlayerChrome.Paper
    }
    val idleBorder = when {
        primary -> org.siloserver.silo.tv.ui.theme.FocusedContainer
        subtle -> SiloPeach.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.18f)
    }
    androidx.tv.material3.Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(shape = shape),
        colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(
            containerColor = idleBg,
            contentColor = idleFg,
            focusedContainerColor = org.siloserver.silo.tv.ui.theme.FocusedContainer,
            focusedContentColor = org.siloserver.silo.tv.ui.theme.FocusedContent,
            pressedContainerColor = org.siloserver.silo.tv.ui.theme.FocusedContainer,
            pressedContentColor = org.siloserver.silo.tv.ui.theme.FocusedContent,
            disabledContainerColor = org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.45f),
            disabledContentColor = TvPlayerChrome.Paper.copy(alpha = 0.40f),
        ),
        border = androidx.tv.material3.ClickableSurfaceDefaults.border(
            border = androidx.tv.material3.Border(BorderStroke(1.dp, idleBorder), shape = shape),
            focusedBorder = androidx.tv.material3.Border(
                BorderStroke(1.5.dp, if (primary) SiloPeach else org.siloserver.silo.tv.ui.theme.FocusedContainer),
                shape = shape,
            ),
        ),
        scale = androidx.tv.material3.ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        modifier = modifier.onFocusChanged { focused = it.hasFocus },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (subtle) 14.dp else if (primary) 20.dp else 17.dp,
                vertical = if (subtle) 7.dp else 9.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (icon != null) {
                androidx.tv.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (focused) org.siloserver.silo.tv.ui.theme.FocusedContent else idleFg,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (focused) org.siloserver.silo.tv.ui.theme.FocusedContent else statusDotColor),
                )
            }
            androidx.tv.material3.Text(
                text = label,
                fontSize = if (subtle) 12.sp else 13.sp,
                fontWeight = if (primary || focused) FontWeight.Bold else FontWeight.SemiBold,
                color = if (focused) org.siloserver.silo.tv.ui.theme.FocusedContent else idleFg,
                maxLines = 1,
            )
        }
    }
}

/**
 * Full-screen theatrical backdrop behind the Up Next transition with the live
 * PiP credits window cut out via [hole].
 */
@Composable
private fun TvNextUpBackdrop(url: String?, thumbhash: String?, hole: () -> androidx.compose.ui.geometry.Rect?) {
    if (url.isNullOrBlank() && thumbhash.isNullOrBlank()) return
    val holeRadius = with(androidx.compose.ui.platform.LocalDensity.current) { 14.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                hole()?.let { rect ->
                    drawRoundRect(
                        color = Color.Black,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(holeRadius),
                        blendMode = androidx.compose.ui.graphics.BlendMode.Clear,
                    )
                }
            },
    ) {
        ThumbhashImage(
            url = url,
            thumbhash = thumbhash,
            contentDescription = null,
            decodeSizePx = 1280,
            cacheKey = url?.let { "next-up-backdrop-hd:$it" },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.03f
                    scaleY = 1.03f
                },
        )
    }
}

/** The Up Next overlay's On Deck row: other items in progress (tvOS parity). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TvNextUpOnDeckRow(
    items: List<TvOnDeckItem>,
    cardWidth: androidx.compose.ui.unit.Dp,
    cardSpacing: androidx.compose.ui.unit.Dp,
    horizontalInset: androidx.compose.ui.unit.Dp = 52.dp,
    onPlay: (TvOnDeckItem) -> Unit,
) {
    val spoilers = org.siloserver.silo.common.cards.LocalEpisodeSpoilerPrefs.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        androidx.tv.material3.Text(
            text = stringResource(CommonR.string.upNext_onDeck).displayUppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = SiloPeach,
            modifier = Modifier.padding(horizontal = horizontalInset),
        )
        CompositionLocalProvider(LocalBringIntoViewSpec provides TvSmoothBringIntoViewSpec) {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalInset),
                horizontalArrangement = Arrangement.spacedBy(cardSpacing),
            ) {
                items(items.size, key = { items[it].contentId }) { index ->
                    val item = items[index]
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TvMediaCard(
                            title = item.title,
                            hideArtwork = spoilers.hidesImage(item.unwatchedEpisode, item.artIsEpisodeStill),
                            posterUrl = item.artUrl,
                            posterThumbhash = item.artThumbhash,
                            onClick = { onPlay(item) },
                            progress = item.progressFraction,
                            artworkAspectRatio = 16f / 9f,
                            width = cardWidth,
                        )
                        tvOnDeckSubtitle(item)?.let { subtitle ->
                            androidx.tv.material3.Text(
                                text = subtitle,
                                color = TvPlayerChrome.Paper.copy(alpha = 0.50f),
                                style = androidx.tv.material3.MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                modifier = Modifier.width(cardWidth),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Auto-play countdown ring (tvOS CountdownRing). A circular track with a white
 * progress arc draining as the countdown runs, the remaining seconds centered.
 */
@Composable
private fun TvCountdownRing(seconds: Int, totalSeconds: Int) {
    val progress = if (totalSeconds > 0) {
        (seconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Box(
        modifier = Modifier.size(58.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 3.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                style = stroke,
            )
            drawArc(
                color = TvPlayerChrome.Accent,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.tv.material3.Text(
                text = LocaleFormat.integer(seconds, currentNumberLocale()),
                color = Color.White,
                style = androidx.tv.material3.MaterialTheme.typography.titleMedium,
            )
            androidx.tv.material3.Text(
                text = "SEC",
                color = TvPlayerChrome.Accent,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = androidx.compose.ui.unit.TextUnit(7f, androidx.compose.ui.unit.TextUnitType.Sp),
                lineHeight = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp),
                letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
    }
}

private fun PlayerTrackEntry.toVideoTrackEntry(): VideoPlayerTrackEntry =
    VideoPlayerTrackEntry(
        index = index,
        label = label,
        language = language,
        isSelected = isSelected,
    )

private fun PlaybackExecutionPlan?.validatedPassthroughCodecs(): List<String> {
    val plan = this ?: return emptyList()
    return plan.source.audioCodec
        ?.takeIf { plan.claims.audio.passthrough }
        ?.let { listOf(it) }
        .orEmpty()
}

private const val TAG = "TvPlayerScreen"

/**
 * How long a capability change waits before track-selection presets are
 * re-applied, so an audio sink that is being rebuilt is not asked to reselect
 * mid-rebuild. Long enough to cover a KVM input switch settling; short enough
 * that a genuine capability change (AVR powered on, headphones paired) still
 * takes effect while the viewer is watching.
 */
private const val TrackSelectionSettleMs = 1_500L

/**
 * Flatten an ExoPlayer [Tracks] object into TV-facing entries. Audio/video
 * keep the legacy group-level mapping. Text tracks flatten every format inside
 * each Media3 group because sidecar subtitles can share one group; their
 * `index` is the flat text-track ordinal expected by [SubtitleManager].
 */
internal fun extractTrackEntries(tracks: Tracks, type: Int): List<PlayerTrackEntry> {
    val result = mutableListOf<PlayerTrackEntry>()
    var groupIndex = 0
    var flatTextIndex = 0
    for (group in tracks.groups) {
        if (group.type != type) continue
        val mediaGroup = group.mediaTrackGroup
        if (type == C.TRACK_TYPE_TEXT) {
            for (trackIndex in 0 until group.length) {
                val format = group.getTrackFormat(trackIndex)
                val media3FlatTextIndex = flatTextIndex
                flatTextIndex++
                val label = format.label.orEmpty().ifBlank { format.language?.uppercase() ?: "" }
                val codecOrMime = format.subtitleCodecOrMime()
                val forced = format.selectionFlags and C.SELECTION_FLAG_FORCED != 0
                val hearingImpaired =
                    format.roleFlags and
                        (C.ROLE_FLAG_CAPTION or C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND) != 0 ||
                        subtitleLabelIndicatesHearingImpaired(label)
                result.add(
                    PlayerTrackEntry(
                        index = media3FlatTextIndex,
                        trackId = format.id,
                        label = label,
                        language = format.language,
                        isSelected = group.isTrackSelected(trackIndex),
                        codecOrMime = codecOrMime,
                        isForced = forced,
                        isHearingImpaired = hearingImpaired,
                        displayLabel = formatSubtitleTrackDisplayLabel(
                            rawLabel = label,
                            language = format.language,
                            codecOrMime = codecOrMime,
                            isForced = forced,
                            index = flatTextIndex,
                        ),
                    ),
                )
            }
            continue
        }
        val format = if (mediaGroup.length > 0) mediaGroup.getFormat(0) else null
        val label = format?.label.orEmpty().ifBlank { format?.language?.uppercase() ?: "" }
        val language = format?.language
        val selected = group.isSelected
        result.add(
            PlayerTrackEntry(
                index = groupIndex,
                label = label,
                language = language,
                isSelected = selected,
                codecOrMime = format?.sampleMimeType ?: format?.codecs,
                channelCount = format?.channelCount?.coerceAtLeast(0) ?: 0,
                displayLabel = label,
            ),
        )
        groupIndex++
    }
    return result
}

private fun Format.subtitleCodecOrMime(): String? =
    if (sampleMimeType == "application/x-media3-cues") {
        codecs ?: sampleMimeType
    } else {
        sampleMimeType ?: codecs
    }

/**
 * A row of the HUD Quality picker, built from the plan's quality menu by
 * [authoritativePlaybackQualityOptions]. [id] is the `quality_preference` a
 * pick sends: a server entry's label, or `auto`.
 */
data class VideoQualityOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val resolution: String? = null,
    val bitrateLabel: String? = null,
)

/**
 * Silo Cast's Auto id from before the menu carried its own `auto` row: still
 * accepted from remotes, never reported.
 */
internal const val VIDEO_QUALITY_AUTO_ID = "-1"

/**
 * The quality id Silo Cast reports: the selected row's, or empty when none is.
 * No row is selected when a fixed preference plays something no row names,
 * such as the source unchanged, so the remote must check nothing rather than
 * Auto. The wire field is a non-optional string, hence empty over null.
 */
internal fun siloCastActiveQualityId(videoQualities: List<VideoQualityOption>): String =
    videoQualities.firstOrNull { it.isSelected }?.id.orEmpty()

internal fun resizeModeForVideoFillMode(mode: VideoFillMode): Int = when (mode) {
    VideoFillMode.Fit -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    VideoFillMode.Zoom -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    VideoFillMode.Stretch -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}

private const val FitSurfaceScale = 1.0f

internal fun applyPlayerViewVideoFillMode(view: PlayerView, mode: VideoFillMode) {
    view.resizeMode = resizeModeForVideoFillMode(mode)
    val surface = view.getVideoSurfaceView()
    surface?.let { videoSurface ->
        fun applyScale() {
            videoSurface.pivotX = videoSurface.width / 2f
            videoSurface.pivotY = videoSurface.height / 2f
            videoSurface.scaleX = FitSurfaceScale
            videoSurface.scaleY = FitSurfaceScale
        }
        applyScale()
        if (videoSurface.width == 0 || videoSurface.height == 0) {
            videoSurface.post { applyScale() }
        }
    }
    Log.i(
        TAG,
        "TV aspect mode=$mode resize=${view.resizeMode} surfaceScale=$FitSurfaceScale " +
            "surface=${surface?.javaClass?.simpleName ?: "none"}",
    )
}

private fun TvPlayerViewModel.UiState.toSiloCastPlaybackState(
    playbackSpeed: Double,
    hdrEnabled: Boolean,
    subtitleDelayMs: Int,
    subtitleAppearance: SubtitleAppearance,
    volumeState: SiloCastVolumeState,
): SiloCastPlaybackState {
    // tvOS shape: "Series · S1 · E2", so remotes read the same for either TV.
    // A date-labeled series (sports) sends the air date for both numbers.
    val code = if (seasonNumber != null && episodeNumber != null) {
        listOf(EpisodeLabel.englishText(seasonNumber, episodeNumber, episodeLabels, episodeAirDate, EpisodeCodeStyle.Spaced))
    } else {
        listOfNotNull(seasonNumber?.let { "S$it" }, episodeNumber?.let { "E$it" })
    }
    return SiloCastPlaybackState(
        contentId = contentId,
        sessionId = sessionId,
        title = title,
        subtitle = (listOfNotNull(seriesTitle?.takeIf { it.isNotBlank() }) + code).joinToString(" · ").ifBlank { null },
        isPlaying = isPlaying && !isPaused,
        isLoading = isLoading,
        isBuffering = isBuffering,
        currentTime = position,
        duration = duration,
        audioTracks = audioTracks.map { it.toSiloCastTrack(kind = "audio") },
        subtitleTracks = subtitleTracks.map { it.toSiloCastTrack(kind = "subtitle") },
        selectedAudioTrackId = audioTracks.firstOrNull { it.isSelected }?.index?.toLong(),
        selectedSubtitleTrackId = subtitleTracks.firstOrNull { it.isSelected }?.index?.toLong(),
        qualityOptions = videoQualities.map { it.toSiloCastQualityOption() },
        activeQualityId = siloCastActiveQualityId(videoQualities),
        isQualitySwitching = false,
        playbackSpeed = playbackSpeed,
        // Wire values are tvOS VideoGravity raw values: fit, fill, stretch.
        videoGravity = when (videoFillMode) {
            VideoFillMode.Fit -> "fit"
            VideoFillMode.Zoom -> "fill"
            VideoFillMode.Stretch -> "stretch"
        },
        hdrEnabled = hdrEnabled,
        supportsVideoGravity = true,
        // Remotes no longer offer the toggle (Apple dropped it too); the key
        // stays on the wire because older remotes require it.
        supportsHDRToggle = false,
        subtitleSyncMs = subtitleDelayMs,
        subtitlePosition = subtitleAppearance.position.toSiloCastPositionValue(),
        supportsSubtitleDelay = true,
        supportsSubtitlePosition = true,
        volume = volumeState.volume,
        isMuted = volumeState.isMuted,
        // A shuffle replaces the series order: the remote offers no sequential next.
        hasNextEpisode = nextEpisode != null && shuffle == null,
        nextEpisodeTitle = nextEpisode?.title?.takeIf { shuffle == null },
        error = error,
    )
}

private fun PlayerTrackEntry.toSiloCastTrack(kind: String): SiloCastTrack =
    SiloCastTrack(
        kind = kind,
        trackId = index.toLong(),
        title = displayLabel.ifBlank { label },
        detail = language,
    )

private fun VideoQualityOption.toSiloCastQualityOption(): SiloCastQualityOption =
    SiloCastQualityOption(
        id = id,
        label = label,
        detail = resolution,
    )

// Apple SubtitlePositionPreset raw values: "bottom", "lower-third", "top".
private fun SubtitlePositionPreset.toSiloCastPositionValue(): String = when (this) {
    SubtitlePositionPreset.Top -> "top"
    SubtitlePositionPreset.LowerThird -> "lower-third"
    SubtitlePositionPreset.Bottom -> "bottom"
}

private fun String.toSiloCastVideoFillMode(): VideoFillMode =
    when (trim().lowercase()) {
        "zoom", "crop", "fill" -> VideoFillMode.Zoom
        "stretch" -> VideoFillMode.Stretch
        else -> VideoFillMode.Fit
    }

private fun String.toSiloCastSubtitlePosition(): SubtitlePositionPreset {
    when (trim().lowercase()) {
        "top" -> return SubtitlePositionPreset.Top
        "lower-third", "lower_third", "lowerthird" -> return SubtitlePositionPreset.LowerThird
        "bottom" -> return SubtitlePositionPreset.Bottom
    }
    val numeric = toDoubleOrNull() ?: return SubtitlePositionPreset.Bottom
    return if (numeric <= 1.0) {
        when {
            numeric <= 0.33 -> SubtitlePositionPreset.Top
            numeric <= 0.75 -> SubtitlePositionPreset.LowerThird
            else -> SubtitlePositionPreset.Bottom
        }
    } else {
        when {
            numeric <= 33.0 -> SubtitlePositionPreset.Top
            numeric <= 80.0 -> SubtitlePositionPreset.LowerThird
            else -> SubtitlePositionPreset.Bottom
        }
    }
}

/** The playback clock, holding on [pendingSeekSec] (an unanswered room seek) while it is set. */
@Composable
private fun TvPlayerClockScope(
    viewModel: TvPlayerViewModel,
    pendingSeekSec: Double? = null,
    content: @Composable (PlaybackClock) -> Unit,
) {
    val clock by viewModel.playbackClock.collectAsState()
    content(pendingSeekSec?.let { clock.copy(position = it) } ?: clock)
}

/**
 * Remembers whether a pill held focus and, when it hides while holding it,
 * calls [refocus]: the focus leaves with the pill. Returns the pill's focus
 * callback (true while it, or something in it, has focus).
 */
@Composable
private fun rememberRefocusWhenPillHides(
    visible: Boolean,
    refocus: suspend () -> Unit,
): (Boolean) -> Unit {
    val latestVisible by rememberUpdatedState(visible)
    val latestRefocus by rememberUpdatedState(refocus)
    var heldFocus by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible || !heldFocus) return@LaunchedEffect
        heldFocus = false
        latestRefocus()
    }
    return remember {
        { focused ->
            if (focused) {
                heldFocus = true
            } else if (latestVisible) {
                // Focus moved off a pill that stays up (or a menu covered it).
                heldFocus = false
            }
        }
    }
}

/**
 * The overlay layer stacked above the player surface: lifecycle notice, remote
 * message toast, Watch Party indicator, the Up Next
 * surface, the intro auto-skip banner, and the loading spinner.
 *
 * Split out of [TvPlayerScreen] to keep that composable's generated method
 * within ART's JIT limit. Past it the method is never compiled, so the whole
 * player screen runs interpreted and the runtime logs "Method exceeds compiler
 * instruction limit" on every recomposition — roughly once a second during
 * playback.
 */
@Composable
private fun TvPlayerOverlays(
    isInPictureInPictureMode: Boolean,
    notice: PlayerNotice?,
    subtitleSyncNotice: StateFlow<SubtitleSyncNotice?>,
    remoteMessage: RemoteMessage?,
    roomSnapshot: RoomSnapshot?,
    roomActive: Boolean,
    showControls: Boolean,
    hudOpen: Boolean,
    showNextUp: Boolean,
    nextEpisode: NextEpisodeState?,
    clearLogoUrl: String? = null,
    nextUpVideoEnded: Boolean,
    nextUpCountdownSeconds: Int?,
    nextUpCountdownTotalSeconds: Int,
    shuffle: TvShuffleUiState?,
    autoPlayNextEnabled: Boolean,
    introSkipState: IntroAutoSkipState,
    manualSkipTarget: MarkerSkipTarget?,
    onManualMarkerSelect: () -> Unit,
    /** Left/Right on a focused skip pill; see [TvIntroAutoSkipBanner]'s onSeek. */
    onSkipPillSeek: (direction: Int, hold: Boolean) -> Unit,
    /** Whether each skip pill holds focus, so focus can be placed when it hides. */
    onIntroPillFocusChanged: (Boolean) -> Unit,
    onMarkerPillFocusChanged: (Boolean) -> Unit,
    /** Bumps when the pill's timer (re)starts, so its fill re-anchors. */
    introSkipCountdownRun: Int,
    /** False while the pill is up but its timer is frozen by a pause. */
    introSkipTimerRunning: Boolean,
    introSkipTotalSeconds: Int,
    /** False while a scrub owns focus — see TvIntroAutoSkipBanner.mayTakeFocus. */
    introBannerMayTakeFocus: Boolean,
    /** True only while the video branch is composed — not loading, not errored. */
    videoActive: Boolean,
    /** Playback is waiting on a load, a rebuffer or a reconnect. */
    loading: Boolean,
    sleepTimerState: SleepTimerState,
    onPlayNextNow: () -> Unit,
    onKeepWatching: () -> Unit,
    onPickAnother: () -> Unit,
    onStopShuffling: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onExitPlayback: () -> Unit,
    onNextUpVideoBoundsChanged: (Rect) -> Unit,
    onIntroPromptSelect: () -> Unit,
    onDeckItems: List<TvOnDeckItem> = emptyList(),
    onPlayOnDeckItem: (TvOnDeckItem) -> Unit = {},
    /** Watch Party: the lower rung offered after repeated stalls, or null. */
    qualityOfferLabel: String? = null,
    bufferingPill: BufferingQualityPill = BufferingQualityPill.Hidden,
    bufferingCountdownRun: Int = 0,
    bufferingTimerRunning: Boolean = false,
    onBufferingLower: () -> Unit = {},
    onBufferingKeep: () -> Unit = {},
    onBufferingRestore: () -> Unit = {},
    onBufferingPillFocusChanged: (TvBufferingPillAction?) -> Unit = {},
) {
        val spinnerVisible = rememberPlayerSpinnerVisible(loading && !isInPictureInPictureMode)

        // Lifecycle-driven notice toast (top-start). Slides in for outage
        // recovery, fades out when the lifecycle clears the notice. The
        // buffering-quality pill sits under it in the same anchor, and like
        // the intro pill is not composed while a menu (the HUD, Up Next) is up.
        if (!isInPictureInPictureMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp, start = 32.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                TvPlayerNoticeOverlay(
                    notice = notice,
                    bufferingPill = if (hudOpen || showNextUp) BufferingQualityPill.Hidden else bufferingPill,
                    bufferingCountdownRun = bufferingCountdownRun,
                    bufferingTimerRunning = bufferingTimerRunning,
                    // The same rule as the intro pill: the scrubber commits
                    // its seek on focus loss.
                    bufferingPillMayTakeFocus = introBannerMayTakeFocus,
                    onBufferingLower = onBufferingLower,
                    onBufferingKeep = onBufferingKeep,
                    onBufferingRestore = onBufferingRestore,
                    onBufferingPillFocusChanged = onBufferingPillFocusChanged,
                )
            }
        }

        // Subtitle sync card (top-end): follows a sync this viewer started.
        // Never focusable. The HUD's Timing row shows the same state and its
        // tabs sit where the card would, so the card waits for the HUD to close.
        if (!isInPictureInPictureMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp, end = 32.dp)
                    .zIndex(9f),
                contentAlignment = Alignment.TopEnd,
            ) {
                val syncNotice by subtitleSyncNotice.collectAsState()
                TvSubtitleSyncCard(notice = syncNotice.takeUnless { hudOpen })
            }
        }

        // Remote-control "display_message" toast (top-center), shown a few
        // seconds regardless of controls visibility.
        if (!isInPictureInPictureMode) remoteMessage?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp)
                    .zIndex(10f),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .clip(SiloOpsPanelShape)
                        .background(OpsSurfaceTranslucent)
                        .border(1.dp, OpsBorderIdle, SiloOpsPanelShape)
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = message.textRes?.let { stringResource(it) } ?: tvPlayerMessageText(message.text),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }

        // Watch Party indicator (top-end so it doesn't collide with the
        // top-start lifecycle notice): member count and, for the host, the
        // party code. Only shown while the idle overlay is up. Waiting and
        // catching-up status is the party status overlay's job.
        val snapshot = roomSnapshot
        if (!isInPictureInPictureMode && roomActive && snapshot != null && showControls && !hudOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp, end = 32.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                TvRoomIndicator(
                    memberCount = snapshot.memberCount,
                    joinCode = snapshot.code.takeIf { snapshot.selfCanManageRoom && it.isNotBlank() },
                )
            }
        }

        // Top-right sleep-timer countdown chip, mirroring tvOS statusColumn.
        // The sleep countdown is ambient rather than urgent, so it yields the
        // corner to the HUD and Up Next instead of competing with them.
        val sleepRemaining = (sleepTimerState as? SleepTimerState.Active)?.remainingSeconds
        if (!isInPictureInPictureMode && videoActive && sleepRemaining != null && !hudOpen && !showNextUp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, end = 80.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                Row(
                    modifier = Modifier
                        .clip(SiloOpsCompactButtonShape)
                        .background(OpsSurfaceTranslucent)
                        .border(1.dp, OpsBorderIdle, SiloOpsCompactButtonShape)
                        .siloOpsCornerNotch(visible = true, color = SiloPeach.copy(alpha = 0.45f), notchSize = 6.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.tv.material3.Icon(
                        imageVector = Icons.Filled.Bedtime,
                        contentDescription = null,
                        tint = SiloPeach,
                        modifier = Modifier.size(16.dp),
                    )
                    androidx.tv.material3.Text(
                        text = formatSleepCountdown(sleepRemaining),
                        color = Color.White.copy(alpha = 0.85f),
                        style = androidx.tv.material3.MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // F2 / Up-Next end-of-playback surface. Replaces the old "Still
        // watching?" dialog: a 16:9 mini-player (the still-playing video,
        // visible behind a bordered frame) beside a next-episode panel with
        // Play Now / Keep Watching / Back and an auto-play countdown ring.
        if (!isInPictureInPictureMode) {
            if (showNextUp) {
                TvPlayerNextUpOverlay(
                    nextEpisode = nextEpisode,
                    seriesClearLogoUrl = clearLogoUrl,
                    videoEnded = nextUpVideoEnded,
                    countdownSeconds = nextUpCountdownSeconds,
                    countdownTotalSeconds = nextUpCountdownTotalSeconds,
                    autoPlayEnabled = autoPlayNextEnabled,
                    onPlayNow = onPlayNextNow,
                    onKeepWatching = onKeepWatching,
                    onToggleAutoPlay = onToggleAutoPlayNext,
                    onBack = onExitPlayback,
                    onVideoBoundsChanged = onNextUpVideoBoundsChanged,
                    spinnerVisible = spinnerVisible,
                    shuffle = shuffle,
                    onPickAnother = onPickAnother,
                    onStopShuffling = onStopShuffling,
                    onDeckItems = onDeckItems,
                    onPlayOnDeckItem = onPlayOnDeckItem,
                )
            }
        }

        // Intro skip pill (bottom-end, above the transport cluster).
        // It must remain visible even when transport controls auto-hide; D-pad
        // Center routes straight to the pill's Select while it is showing, so
        // the viewer does not need a first click just to reveal UI.
        // Bottom inset (200dp) clears the transport cluster + scrubber column.
        if (!isInPictureInPictureMode) {
            if (!hudOpen && !showNextUp) {
                // Sits above the transport cluster while controls are up and
                // drops toward the corner when they hide.
                val introSkipBottomInset by animateDpAsState(
                    targetValue = if (showControls) 200.dp else 56.dp,
                    animationSpec = tween(durationMillis = 220),
                    label = "introSkipBottomInset",
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = introSkipBottomInset, end = 32.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    if (manualSkipTarget != null) {
                        TvMarkerSkipPill(
                            modifier = Modifier.onFocusChanged { onMarkerPillFocusChanged(it.hasFocus) },
                            label = stringResource(if (manualSkipTarget.kind == ManualMarkerKind.Recap) CommonR.string.marker_skipRecap else CommonR.string.marker_skipCredits),
                            onSelect = onManualMarkerSelect,
                            onSeek = onSkipPillSeek,
                        )
                    }
                    TvIntroAutoSkipBanner(
                        modifier = Modifier.onFocusChanged { onIntroPillFocusChanged(it.hasFocus) },
                        state = introSkipState,
                        onSelect = onIntroPromptSelect,
                        onSeek = onSkipPillSeek,
                        totalSeconds = introSkipTotalSeconds,
                        countdownRun = introSkipCountdownRun,
                        timerRunning = introSkipTimerRunning,
                        // Not while the viewer is working the timeline: the
                        // scrubber commits its seek on focus loss, so taking
                        // focus here would land a seek they never confirmed.
                        mayTakeFocus = introBannerMayTakeFocus,
                    )
                }
            }
        }

        // Watch Party quality offer (bottom-start, clear of the intro pill).
        // OK takes it and Back dismisses it, both through the remote bridge.
        if (!isInPictureInPictureMode && qualityOfferLabel != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 56.dp, start = 32.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Box(
                    modifier = Modifier
                        .clip(SiloOpsButtonShape)
                        .background(OpsSurfaceTranslucent)
                        .border(1.dp, SiloPeach.copy(alpha = 0.65f), SiloOpsButtonShape)
                        .siloOpsCornerNotch(visible = true, color = SiloPeach, notchSize = 7.dp)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = stringResource(CommonR.string.buffering_watchPartyOffer, qualityOfferLabel),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // The loading spinner, centered on the picture whether the controls
        // show or not; the transport sits at the bottom, clear of it. It stays
        // up through the HUD, where a quality or version pick reloads with the
        // HUD still open. The HUD is a top-center card (top 56dp, up to 360dp
        // tall), so the spinner centers in the band below it instead of under
        // the card. Up Next draws it in its own video frame.
        if (spinnerVisible && !showNextUp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (hudOpen) 416.dp else 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                TvPlayerLoadingSpinner()
            }
        }
}

/** The player's one loading indicator: a plain spinner with no label. Screen readers hear "Loading". */
@Composable
private fun TvPlayerLoadingSpinner() {
    val loading = stringResource(CommonR.string.common_loading)
    CircularProgressIndicator(
        color = TvPlayerChrome.Paper,
        strokeWidth = 4.dp,
        modifier = Modifier
            .size(64.dp)
            .semantics { contentDescription = loading },
    )
}

/**
 * A player error or notice in the interface language when the player wrote it
 * ([TvPlayerErrors]); text from the server or the shared module as it is.
 */
@Composable
internal fun tvPlayerMessageText(message: String): String {
    return LocalResources.current.tvPlayerMessage(message)
}

/** [tvPlayerMessageText] outside composition, for a toast. */
internal fun android.content.res.Resources.tvPlayerMessage(message: String): String {
    TvPlayerErrors.res(message)?.let { return getString(it) }
    TvSubtitleFailure.messageFor(message)?.let { return getString(it) }
    val (id, detail) = TvPlayerErrors.prefixed(message) ?: return message
    return getString(id, TvPlayerErrors.res(detail)?.let { getString(it) } ?: detail)
}

/**
 * The error screen's text: the catalog string a shared producer named for
 * exactly this [error] ([errorRes]), else [tvPlayerMessageText].
 */
@Composable
private fun tvPlayerErrorText(error: String, errorRes: TvPlayerErrorRes?): String =
    if (errorRes != null && errorRes.message == error) stringResource(errorRes.res) else tvPlayerMessageText(error)

/** An On Deck card's second line: "S2·E5 — Title" for an episode, else the year. */
@Composable
private fun tvOnDeckSubtitle(item: TvOnDeckItem): String? {
    val season = item.seasonNumber
    val episode = item.episodeNumber
    if (season == null || episode == null) return item.year?.let { LocaleFormat.integer(it, currentNumberLocale()) } ?: item.subtitle
    val code = EpisodeLabel.text(season, episode, item.episodeLabels, item.airDate, EpisodeCodeStyle.Dotted).text()
    return code + (item.subtitle?.let { " — ${bidiIsolated(it, isRightToLeftText())}" } ?: "")
}

/**
 * Pads the cue canvas's bottom so cues sit at least [reachPx] above the
 * bottom of the screen, clear of the controls; 0 clears the lift.
 */
private fun liftSubtitlesClearOfControls(subtitleView: android.view.View, reachPx: Int) {
    val liftPx = if (reachPx > 0) {
        val location = IntArray(2)
        subtitleView.getLocationInWindow(location)
        val belowView = subtitleView.rootView.height - (location[1] + subtitleView.height)
        (reachPx - belowView).coerceIn(0, subtitleView.height / 2)
    } else {
        0
    }
    if (subtitleView.paddingBottom != liftPx) {
        subtitleView.setPadding(subtitleView.paddingLeft, subtitleView.paddingTop, subtitleView.paddingRight, liftPx)
    }
}
