package com.nuvio.tv.ui.screens.settings

internal enum class SettingsRailGroup {
    YOU,
    LOOK,
    WATCH,
    SERVICES,
    SYSTEM
}

internal enum class SettingsCategory(val group: SettingsRailGroup) {
    ACCOUNT(SettingsRailGroup.YOU),
    PROFILES(SettingsRailGroup.YOU),
    WATCH_PARTY(SettingsRailGroup.YOU),
    APPEARANCE(SettingsRailGroup.LOOK),
    LAYOUT(SettingsRailGroup.LOOK),
    SIDE_MENU(SettingsRailGroup.LOOK), // Live TV fork
    CONTENT_DISCOVERY(SettingsRailGroup.WATCH),
    PLAYBACK(SettingsRailGroup.WATCH),
    LIVE_TV(SettingsRailGroup.WATCH), // Live TV fork
    ON_DEMAND(SettingsRailGroup.WATCH), // Live TV fork
    SPORTS(SettingsRailGroup.WATCH), // Live TV fork
    YOUTUBE(SettingsRailGroup.WATCH), // YouTube fork
    CALENDAR(SettingsRailGroup.WATCH), // Live TV fork
    VPN(SettingsRailGroup.WATCH),
    INTEGRATION(SettingsRailGroup.SERVICES),
    TRACKING(SettingsRailGroup.SERVICES),
    ADVANCED(SettingsRailGroup.SYSTEM),
    ABOUT(SettingsRailGroup.SYSTEM),
    DEBUG(SettingsRailGroup.SYSTEM),
    EXPERIENCE(SettingsRailGroup.SYSTEM)
}

internal fun visibleSettingsCategories(
    isPrimaryProfile: Boolean,
    isEssentialMode: Boolean,
    isDebugBuild: Boolean,
    isWatchPartyAvailable: Boolean = false
): List<SettingsCategory> = SettingsCategory.entries.filter { category ->
    when (category) {
        // Mosaic: no Nuvio account, no extra profiles, no Watch Party, no Trakt/Simkl (see LiveTvBranding).
        SettingsCategory.ACCOUNT,
        SettingsCategory.PROFILES,
        SettingsCategory.WATCH_PARTY,
        SettingsCategory.TRACKING -> com.nuvio.tv.livetv.branding.LiveTvBranding.ACCOUNT_FEATURES && when (category) {
            SettingsCategory.WATCH_PARTY -> isWatchPartyAvailable
            SettingsCategory.TRACKING -> true
            else -> isPrimaryProfile
        }
        SettingsCategory.DEBUG -> isDebugBuild && !isEssentialMode
        SettingsCategory.EXPERIENCE -> false
        else -> true
    }
}

internal fun List<SettingsCategory>.startsNewGroup(index: Int): Boolean =
    index > 0 && this[index - 1].group != this[index].group
