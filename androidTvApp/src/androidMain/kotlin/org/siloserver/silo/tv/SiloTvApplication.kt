package org.siloserver.silo.tv

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import org.siloserver.silo.common.di.playerInfraModule
import org.siloserver.silo.common.ui.marquee.marqueeModule
import org.siloserver.silo.common.di.watchPartyModule
import org.siloserver.silo.common.di.playerModule
import org.siloserver.silo.common.diagnostics.DiagnosticsCoordinator
import org.siloserver.silo.common.diagnostics.DiagnosticsStartup
import org.siloserver.silo.common.diagnostics.diagnosticsModule
import org.siloserver.silo.di.sharedModules
import org.siloserver.silo.tv.di.androidTvModule
import org.siloserver.silo.tv.watchnext.TvWorkerFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.siloserver.silo.common.images.buildSiloImageLoader

/**
 * Implements `Configuration.Provider` rather than installing Koin's
 * `workManagerFactory()` inside `startKoin { … }`. The Koin path loses the
 * race against WorkManager's androidx.startup auto-init (which runs before
 * `Application.onCreate` on many devices), silently leaving WorkManager on
 * its reflection-based factory — which cannot construct
 * [org.siloserver.silo.tv.watchnext.WatchNextSyncWorker]'s injected
 * constructor. Mirrors the phone app's SiloApplication +
 * AppWorkerFactory recipe (see that file for the full history).
 */
class SiloTvApplication : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        DiagnosticsStartup.installCrashCapture(this)
        org.siloserver.silo.tv.ui.theme.TvPerformanceProfile.init(this)
        org.siloserver.silo.tv.data.preferences.TvThemePreferences(this).load()
        // Before any request: v2 problem details show in the app's language.
        org.siloserver.silo.common.i18n.ServerText.install(this)
        org.siloserver.silo.common.i18n.LocaleFormat.refresh(this)
        org.siloserver.silo.common.i18n.EnglishText.install(this)
        val koinApp = startKoin {
            androidContext(this@SiloTvApplication)
            modules(sharedModules() + playerModule + playerInfraModule + marqueeModule + watchPartyModule + androidTvModule + diagnosticsModule)
        }
        // Account-scoped preferences and local state: adopt pre-account values
        // into the migrated account (synchronously, before any store reads
        // them), purge signed-out accounts, and remember the last tile.
        runCatching {
            org.siloserver.silo.common.store.AccountLocalData(
                context = this@SiloTvApplication,
                registry = koinApp.koin.get(),
                launchPreferences = koinApp.koin.get(),
            ).start()
        }.onFailure {
            android.util.Log.w("SiloTvApplication", "Account local data init failed: ${it::class.simpleName}")
        }

        // Offload all non-blocking startup subsystems onto Dispatchers.IO so
        // Application.onCreate() never stalls first Activity frame on low-power TVs.
        val appScope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.IO)
        appScope.launch {
            DiagnosticsStartup.startCoordinator { koinApp.koin.get<DiagnosticsCoordinator>() }
            koinApp.koin.get<org.siloserver.silo.repository.ImageCapabilitiesSession>().start(appScope)
            runCatching {
                koinApp.koin.get<org.siloserver.silo.repository.ProfileVerificationRecovery>()
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Profile verification recovery init failed: ${it::class.simpleName}")
            }
            runCatching {
                val starter = org.siloserver.silo.tv.home.HomeRealtimeForegroundStarter(
                    coordinator = koinApp.koin.get(),
                    profileRepository = koinApp.koin.get(),
                    accessCheck = koinApp.koin.getOrNull(),
                )
                withContext(Dispatchers.Main.immediate) { starter.register() }
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Home realtime starter init failed", it)
            }
            runCatching {
                WorkManager.initialize(this@SiloTvApplication, workManagerConfiguration)
                android.util.Log.i("SiloTvApplication", "WorkManager.initialize called with TvWorkerFactory")
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "WorkManager.initialize failed (already initialised?)", it)
            }

            // Defer background probes, sync workers, and purges past first-frame draw.
            delay(2_500L)
            runCatching {
                val localRoute = org.siloserver.silo.common.network.LocalRouteStarter.create(
                    context = this@SiloTvApplication,
                    registry = koinApp.koin.get(),
                    tokenManager = koinApp.koin.get(),
                )
                withContext(Dispatchers.Main.immediate) {
                    localRoute.start(androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle)
                }
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Local route starter init failed", it)
            }
            runCatching {
                val probe = koinApp.koin.get<org.siloserver.silo.common.player.probe.BandwidthProbeScheduler>()
                withContext(Dispatchers.Main.immediate) {
                    probe.start(androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle)
                }
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Bandwidth probe scheduler init failed: ${it::class.simpleName}")
            }
            runCatching {
                org.siloserver.silo.common.player.RouteEventReplayStarter(
                    registry = koinApp.koin.get(),
                    playback = koinApp.koin.get(),
                ).start()
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Route event replay starter init failed: ${it::class.simpleName}")
            }
            runCatching {
                org.siloserver.silo.common.data.sync.OutboxSyncStarter(
                    context = this@SiloTvApplication,
                    registry = koinApp.koin.get(),
                ).start()
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Outbox sync starter init failed", it)
            }
            runCatching {
                org.siloserver.silo.common.downloads.installOrphanedServerDataPurge(
                    context = this@SiloTvApplication,
                    registry = koinApp.koin.get(),
                    database = koinApp.koin.get(),
                    storage = koinApp.koin.get(),
                    legacyImporter = koinApp.koin.getOrNull(),
                )
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Orphaned server purge init failed", it)
            }
            runCatching<Unit> {
                koinApp.koin.get<org.siloserver.silo.watchtogether.RoomSession>()
                koinApp.koin.get<org.siloserver.silo.watchtogether.WatchPartyRecentsRecorder>()
            }
            delay(2_500L)
            runCatching {
                val importer = koinApp.koin.get<org.siloserver.silo.common.downloads.LegacyDownloadImporter>()
                runCatching { importer.awaitImport(System.currentTimeMillis()) }
                    .onFailure { android.util.Log.w("SiloTvApplication", "Legacy download import failed", it) }
            }.onFailure {
                android.util.Log.w("SiloTvApplication", "Legacy download importer init failed", it)
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() {
            android.util.Log.i("SiloTvApplication", "workManagerConfiguration accessed; installing TvWorkerFactory")
            return Configuration.Builder()
                .setWorkerFactory(TvWorkerFactory())
                .build()
        }

    /** Coil setup is shared with the phone app — see [buildSiloImageLoader]. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        buildSiloImageLoader(context, cacheDir)
}
