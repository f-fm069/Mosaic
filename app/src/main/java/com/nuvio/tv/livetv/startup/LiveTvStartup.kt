package com.nuvio.tv.livetv.startup

import android.content.Context
import com.nuvio.tv.livetv.data.LiveTvPreferences
import com.nuvio.tv.ui.navigation.Screen
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LiveTvStartupEntryPoint {
    fun liveTvPreferences(): LiveTvPreferences
    fun onDemandRepository(): com.nuvio.tv.livetv.ondemand.OnDemandRepository
    fun liveTvRepository(): com.nuvio.tv.livetv.data.LiveTvRepository
    fun profileManager(): com.nuvio.tv.core.profile.ProfileManager
    fun epgDatabase(): com.nuvio.tv.livetv.data.EpgDatabase
    fun channelStore(): com.nuvio.tv.livetv.data.LiveTvChannelStore
    fun liveTvRecorder(): com.nuvio.tv.livetv.record.LiveTvRecorder
    fun profileMatchMirror(): com.nuvio.tv.livetv.profile.ProfileMatchMirror
}

/**
 * Gets Live TV ready in the background shortly after the app starts (when it's in use), so
 * the guide is already there when you open it instead of loading only then.
 */
object LiveTvPreload {
    @Volatile private var started = false

    suspend fun start(context: android.content.Context) {
        if (started) return
        started = true
        clearOldBuffers(context.applicationContext, System.currentTimeMillis())
        val entry = dagger.hilt.android.EntryPointAccessors.fromApplication(
            context.applicationContext, LiveTvStartupEntryPoint::class.java
        )
        // Matched profiles keep Nuvio's own settings the same (whether or not Live TV is used).
        runCatching { entry.profileMatchMirror().start() }
        // Mosaic: "Listen verwalten" upkeep (one-time move, and new lists hidden when asked).
        startListUpkeep(entry)
        // Opening straight on Live TV: nothing to wait for. Otherwise Home (the first screen) draws
        // first, and the saved channel list and guide load after it, not during its loading: on a
        // slow box that load took the CPU and memory Home needed (the app felt janky at start-up).
        val startRoute = runCatching { StartPage.cachedRoute(context.applicationContext) }.getOrNull()
        if (startRoute == com.nuvio.tv.ui.navigation.Screen.LiveTv.route) {
            kotlinx.coroutines.delay(300)
        } else {
            // Shortly after Home draws, not long after: the load itself runs on the
            // quiet threads and pauses for playback (see BackgroundWork), so there is
            // no need to hold it back 10s — that only moved the jank into the first
            // tab switch or first playback instead.
            AppSettled.awaitDrawn(maxWaitMs = 30_000)
            kotlinx.coroutines.delay(2_000)
        }
        val prefs = entry.liveTvPreferences()
        // Where you'd got to in recordings follows you between TVs and phones (account sync).
        runCatching {
            com.nuvio.tv.livetv.record.RecordingResume.startSync(
                context.applicationContext, prefs.recordingWatched, prefs::editRecordingWatched
            )
        }
        val settings = prefs.settings.first()
        val playlists = prefs.playlists.first()
        if (!settings.showInSidebar || playlists.none { it.liveEnabled }) return
        entry.liveTvRepository().ensureLoaded(updateCheckDelayMs = 20_000)
    }
}

@OptIn(kotlinx.coroutines.FlowPreview::class)
private fun startListUpkeep(entry: LiveTvStartupEntryPoint) {
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    scope.launch {
        runCatching {
            val prefs = entry.liveTvPreferences()
            var migrated = prefs.migrateListsOnce(null)
            entry.liveTvRepository().channels
                .debounce(3_000L)
                .collect { channels ->
                    if (channels.isEmpty()) return@collect
                    if (!migrated) {
                        val tags = prefs.userState.first().groupTagFilters
                        val matcher = com.nuvio.tv.livetv.model.LiveTvGroupTags.Matcher(tags)
                        val ids = channels.filter { matcher.matches(it.group) }.mapTo(HashSet()) { it.groupId }
                        migrated = prefs.migrateListsOnce(ids)
                    }
                    prefs.applyNewListPolicy(LiveTvPreferences.ListArea.LIVE, channels.mapTo(HashSet()) { it.groupId })
                }
        }
    }
    scope.launch {
        runCatching {
            val prefs = entry.liveTvPreferences()
            val onDemand = entry.onDemandRepository()
            onDemand.status
                .map { it.loading }
                .distinctUntilChanged()
                .collect { loading ->
                    if (loading) return@collect
                    prefs.applyNewListPolicy(
                        LiveTvPreferences.ListArea.MOVIES,
                        onDemand.categories(com.nuvio.tv.livetv.ondemand.VodKind.MOVIE).mapTo(HashSet()) { it.uid }
                    )
                    prefs.applyNewListPolicy(
                        LiveTvPreferences.ListArea.SERIES,
                        onDemand.categories(com.nuvio.tv.livetv.ondemand.VodKind.SERIES).mapTo(HashSet()) { it.uid }
                    )
                }
        }
    }
}

/**
 * Pause and Rewind Anytime buffers left behind when the app was closed or crashed mid-buffer
 * (up to about 35 MB a minute, in the app's own storage). Normally they were only cleared hours
 * later, the next time a buffer stopped. Buffers started from now on are left alone.
 */
private fun clearOldBuffers(context: android.content.Context, before: Long) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        runCatching {
            val roots = listOf(java.io.File(context.cacheDir, "timeshift")) +
                com.nuvio.tv.livetv.record.RecordingStorage.choices(context).map { it.timeshiftDir }
            roots.distinct().forEach { root ->
                root.listFiles()?.forEach { f ->
                    val started = f.name.toLongOrNull() ?: 0L
                    if (started < before - 1_000L) runCatching { f.deleteRecursively() }
                }
            }
        }
    }
}

/**
 * "Open the App On" (Live TV settings → Integration): the page the app opens on.
 *
 * The app starts straight on that page: it's the first screen, in place of Home. (The old way
 * opened Home and then jumped, which raced Home's own loading: laggy, Home flashed, and on some
 * boxes it didn't jump at all.) The choice has to be known before the first screen is drawn,
 * so a copy is kept in a small file that reads instantly, refreshed whenever the setting changes.
 */
object StartPage {
    private const val PREFS = "livetv_start_page"
    private const val KEY = "route"

    private val ROUTES = setOf(
        Screen.LiveTv.route, Screen.OnDemand.route, Screen.OnDemandSeries.route, Screen.Sports.route,
        Screen.Calendar.route, Screen.Library.route, Screen.Search.route,
        Screen.YouTube.route, Screen.Music.route
    )

    /** The page to open on, or null for Home. */
    fun cachedRoute(context: Context): String? = runCatching {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
    }.getOrNull()?.takeIf { it in ROUTES }

    /** The page for a setting ([LiveTvSettings.openOn]); null for Home. Live TV only while it's in the menu. */
    fun routeFor(s: com.nuvio.tv.livetv.model.LiveTvSettings, sportsOn: Boolean = true): String? {
        val off = com.nuvio.tv.livetv.calendar.SideMenuPages.hidden(s.sideMenuHidden)
        // Only pages that are switched on (Settings → Menu & Features); otherwise Home.
        return when (s.openOn) {
            "YOUTUBE" -> Screen.YouTube.route.takeIf { com.nuvio.tv.livetv.calendar.SideMenuPages.YOUTUBE !in off }
            "MUSIC" -> Screen.Music.route.takeIf { com.nuvio.tv.livetv.calendar.SideMenuPages.MUSIC !in off }
            "LIVE_TV" -> Screen.LiveTv.route.takeIf { s.showInSidebar }
            "ON_DEMAND", "MOVIES" -> Screen.OnDemand.route.takeIf { s.onDemandEnabled && s.onDemandInSidebar && com.nuvio.tv.livetv.calendar.SideMenuPages.MOVIES !in off }
            "SERIES" -> Screen.OnDemandSeries.route.takeIf { s.onDemandEnabled && s.onDemandInSidebar && com.nuvio.tv.livetv.calendar.SideMenuPages.SERIES !in off }
            "SPORTS" -> Screen.Sports.route.takeIf { sportsOn }
            "CALENDAR" -> Screen.Calendar.route.takeIf { com.nuvio.tv.livetv.calendar.SideMenuPages.CALENDAR !in off }
            "LIBRARY" -> Screen.Library.route.takeIf { com.nuvio.tv.livetv.calendar.SideMenuPages.LIBRARY !in off }
            "SEARCH" -> Screen.Search.route.takeIf { com.nuvio.tv.livetv.calendar.SideMenuPages.SEARCH !in off }
            else -> null
        }
    }

    fun save(context: Context, route: String?) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getString(KEY, null) == route) return
            prefs.edit().apply { if (route == null) remove(KEY) else putString(KEY, route) }.apply()
        }
    }
}
