package org.siloserver.silo.common.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DirectPlaySettingsState(
    val preferDirectPlay: Boolean = true,
    val softwareVideoDecoders: Boolean = true,
    val extendedContainers: Boolean = true,
    val forceFfmpegPcmAudio: Boolean = false,
)

/**
 * Local device preferences for Moonfin-style Direct Play maximization.
 *
 * Read synchronously by [PlaybackCapabilityDetector], [MediaCodecCapabilitiesProbe],
 * and [SiloPlayerFactory] so playback start/replan immediately honors changes without
 * breaking existing store contracts.
 */
object DirectPlayPreferences {
    private const val PREFS_NAME = "silo_tv_direct_play_prefs"
    private const val KEY_PREFER_DIRECT_PLAY = "prefer_direct_play"
    private const val KEY_SOFTWARE_VIDEO = "software_video_decoders"
    private const val KEY_EXTENDED_CONTAINERS = "extended_containers"
    private const val KEY_FORCE_FFMPEG_PCM = "force_ffmpeg_pcm_audio"

    private val _state = MutableStateFlow(DirectPlaySettingsState())
    val state: StateFlow<DirectPlaySettingsState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): DirectPlaySettingsState {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val snapshot = DirectPlaySettingsState(
            preferDirectPlay = sp.getBoolean(KEY_PREFER_DIRECT_PLAY, true),
            softwareVideoDecoders = sp.getBoolean(KEY_SOFTWARE_VIDEO, true),
            extendedContainers = sp.getBoolean(KEY_EXTENDED_CONTAINERS, true),
            forceFfmpegPcmAudio = sp.getBoolean(KEY_FORCE_FFMPEG_PCM, false),
        )
        _state.value = snapshot
        loaded = true
        return snapshot
    }

    private fun current(context: Context): DirectPlaySettingsState =
        if (loaded) _state.value else load(context)

    fun isPreferDirectPlayEnabled(context: Context): Boolean = current(context).preferDirectPlay

    fun isSoftwareVideoDecodersEnabled(context: Context): Boolean {
        val s = current(context)
        return s.preferDirectPlay && s.softwareVideoDecoders
    }

    fun isExtendedContainersEnabled(context: Context): Boolean {
        val s = current(context)
        return s.preferDirectPlay && s.extendedContainers
    }

    fun isForceFfmpegPcmAudioEnabled(context: Context): Boolean = current(context).forceFfmpegPcmAudio

    fun setPreferDirectPlay(context: Context, enabled: Boolean) {
        update(context) { it.copy(preferDirectPlay = enabled) }
    }

    fun setSoftwareVideoDecoders(context: Context, enabled: Boolean) {
        update(context) { it.copy(softwareVideoDecoders = enabled) }
    }

    fun setExtendedContainers(context: Context, enabled: Boolean) {
        update(context) { it.copy(extendedContainers = enabled) }
    }

    fun setForceFfmpegPcmAudio(context: Context, enabled: Boolean) {
        update(context) { it.copy(forceFfmpegPcmAudio = enabled) }
    }

    private fun update(
        context: Context,
        transform: (DirectPlaySettingsState) -> DirectPlaySettingsState,
    ) {
        val next = transform(current(context))
        _state.value = next
        loaded = true
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_PREFER_DIRECT_PLAY, next.preferDirectPlay)
            .putBoolean(KEY_SOFTWARE_VIDEO, next.softwareVideoDecoders)
            .putBoolean(KEY_EXTENDED_CONTAINERS, next.extendedContainers)
            .putBoolean(KEY_FORCE_FFMPEG_PCM, next.forceFfmpegPcmAudio)
            .apply()
    }
}
