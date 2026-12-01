package org.siloserver.silo.tv.ui.screens.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class TvSettingsCategoryTest {
    @Test
    fun diagnosticsSitsBetweenSubtitlesAndServer() {
        // tvOS TVSettingsCategory order plus admin-only moderation at the end.
        assertEquals(
            listOf(
                TvSettingsCategory.General,
                TvSettingsCategory.Playback,
                TvSettingsCategory.Subtitles,
                TvSettingsCategory.Notifications,
                TvSettingsCategory.Diagnostics,
                TvSettingsCategory.Server,
                TvSettingsCategory.AdminRequests,
                TvSettingsCategory.ServerMaintenance,
            ),
            TvSettingsCategory.entries,
        )
    }

    @Test
    fun adminRequestsRequiresAdminRole() {
        assertEquals(
            listOf(
                TvSettingsCategory.General,
                TvSettingsCategory.Playback,
                TvSettingsCategory.Subtitles,
                TvSettingsCategory.Notifications,
                TvSettingsCategory.Diagnostics,
                TvSettingsCategory.Server,
                TvSettingsCategory.AdminRequests,
                TvSettingsCategory.ServerMaintenance,
            ),
            tvSettingsVisibleCategories(diagnosticsEligible = true, isAdmin = true),
        )
    }

    @Test
    fun anIneligibleProfileHidesTheCategoryEntirely() {
        assertEquals(
            listOf(
                TvSettingsCategory.General,
                TvSettingsCategory.Playback,
                TvSettingsCategory.Subtitles,
                TvSettingsCategory.Notifications,
                TvSettingsCategory.Server,
            ),
            tvSettingsVisibleCategories(diagnosticsEligible = false),
        )
    }

    @Test
    fun losingEligibilityWhileShownFallsBackToGeneral() {
        assertEquals(
            TvSettingsCategory.General,
            tvSettingsCategoryForEligibility(
                current = TvSettingsCategory.Diagnostics,
                diagnosticsEligible = false,
            ),
        )
    }

    @Test
    fun anUnrelatedCategoryIsNeverDisturbed() {
        assertEquals(
            TvSettingsCategory.Server,
            tvSettingsCategoryForEligibility(
                current = TvSettingsCategory.Server,
                diagnosticsEligible = false,
            ),
        )
        assertEquals(
            TvSettingsCategory.Diagnostics,
            tvSettingsCategoryForEligibility(
                current = TvSettingsCategory.Diagnostics,
                diagnosticsEligible = true,
            ),
        )
    }
}
