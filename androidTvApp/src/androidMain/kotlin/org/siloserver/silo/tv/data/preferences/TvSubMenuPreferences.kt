package org.siloserver.silo.tv.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class TvModernCustomizationState(
    val showPremieresSubMenu: Boolean = true,
    val showTopRatedSubMenu: Boolean = true,
    val pinnedSmartCollectionIds: List<String> = emptyList(),
)

/**
 * Device-local customization state for Silo Modern's left navigation sub-menus
 * (e.g. Premieres, Top Rated) and server-created smart collections pinned to Home.
 */
object TvSubMenuPreferences {
    private const val PREFS_NAME = "silo_tv_modern_customization"
    private const val KEY_PREMIERES = "show_premieres_submenu"
    private const val KEY_TOP_RATED = "show_top_rated_submenu"
    private const val KEY_PINNED_SMART_IDS = "pinned_smart_collection_ids"

    private val _state = MutableStateFlow(TvModernCustomizationState())
    val state: StateFlow<TvModernCustomizationState> = _state.asStateFlow()

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawPinned = sp.getString(KEY_PINNED_SMART_IDS, "").orEmpty()
        val pinned = rawPinned
            .split('|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        _state.value = TvModernCustomizationState(
            showPremieresSubMenu = sp.getBoolean(KEY_PREMIERES, true),
            showTopRatedSubMenu = sp.getBoolean(KEY_TOP_RATED, true),
            pinnedSmartCollectionIds = pinned,
        )
    }

    fun setPremieresEnabled(context: Context, enabled: Boolean) {
        init(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_PREMIERES, enabled).apply()
        _state.value = _state.value.copy(showPremieresSubMenu = enabled)
    }

    fun setTopRatedEnabled(context: Context, enabled: Boolean) {
        init(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_TOP_RATED, enabled).apply()
        _state.value = _state.value.copy(showTopRatedSubMenu = enabled)
    }

    fun setSmartCollectionPinned(context: Context, collectionId: String, pinned: Boolean) {
        init(context)
        val cleanId = collectionId.trim()
        if (cleanId.isEmpty()) return
        val next = _state.value.pinnedSmartCollectionIds.toMutableList().apply {
            if (pinned) {
                if (cleanId !in this) add(cleanId)
            } else {
                removeAll { it == cleanId }
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_PINNED_SMART_IDS, next.joinToString("|")).apply()
        _state.value = _state.value.copy(pinnedSmartCollectionIds = next)
    }
}
