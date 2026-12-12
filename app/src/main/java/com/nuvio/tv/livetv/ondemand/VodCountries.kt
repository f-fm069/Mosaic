package com.nuvio.tv.livetv.ondemand

import com.nuvio.tv.livetv.model.LiveUserState

/** The countries chosen for the Movies page or the Series page. */
internal fun LiveUserState.countriesFor(kind: VodKind): Set<String> =
    if (kind == VodKind.SERIES) seriesCountries else movieCountries

/** One matcher per page: a group is hidden by the countries chosen for its own kind. */
internal class VodCountryMatchers(user: LiveUserState) {
    private val movies = com.nuvio.tv.livetv.model.LiveTvGroupTags.CountryMatcher(user.movieCountries, vod = true)
    private val series = com.nuvio.tv.livetv.model.LiveTvGroupTags.CountryMatcher(user.seriesCountries, vod = true)

    fun hides(kind: VodKind, groupName: String): Boolean =
        (if (kind == VodKind.SERIES) series else movies).hides(groupName)
}
