package me.dizzykitty3.androidtoolkitty.ui.home

import me.dizzykitty3.androidtoolkitty.utils.StringUtils.dropSpaces
import me.dizzykitty3.androidtoolkitty.utils.StringUtils.isInvalidUsername
import me.dizzykitty3.androidtoolkitty.utils.URLUtils

/**
 * URL formatting and validation rules for the social profile search card.
 */
internal fun toProfileFullURL(platform: URLUtils.Platform, username: String): String =
    when (platform) {
        URLUtils.Platform.BLUESKY -> if (username.contains(".")) "${platform.prefix}$username"
        else if (username.isNotBlank()) "${platform.prefix}${username.dropSpaces()}.bsky.social"
        else platform.prefix

        URLUtils.Platform.FANBOX, URLUtils.Platform.BOOTH, URLUtils.Platform.TUMBLR, URLUtils.Platform.CARRD -> "${username.dropSpaces()}${platform.prefix}"

        URLUtils.Platform.BILIBILI_AV -> if (username.lowercase().startsWith("av")) {
            "${platform.prefix}${username.dropSpaces()}"
        } else {
            "${platform.prefix}av${username.dropSpaces()}"
        }

        URLUtils.Platform.BILIBILI_BV -> if (username.lowercase().startsWith("bv")) {
            "${platform.prefix}${username.dropSpaces()}"
        } else {
            "${platform.prefix}BV${username.dropSpaces()}"
        }

        URLUtils.Platform.YOUTUBE_SEARCH, URLUtils.Platform.STEAM_SEARCH_STORE -> "${platform.prefix}${username.trim()}"

        else -> "${platform.prefix}${username.dropSpaces()}"
    }

private val numbersOnlyPlatforms = setOf(
    URLUtils.Platform.BILIBILI_UUID,
    URLUtils.Platform.BILIBILI_AV,
    URLUtils.Platform.PIXIV_ARTWORK,
    URLUtils.Platform.PIXIV_UUID,
    URLUtils.Platform.STEAM_UUID,
    URLUtils.Platform.WEIBO_UUID,
    URLUtils.Platform.GOOGLE_ISSUE_TRACKER,
)

internal fun numbersOnlyPlatform(platform: URLUtils.Platform): Boolean =
    platform in numbersOnlyPlatforms

internal fun isInvalidNotNumbersOnly(platform: URLUtils.Platform, username: String): Boolean =
    numbersOnlyPlatform(platform) && username.isNotBlank() && !username.dropSpaces()
        .all(Char::isDigit)

private val commonRulePlatforms = setOf(URLUtils.Platform.X)

private fun usesCommonRule(platform: URLUtils.Platform): Boolean = platform in commonRulePlatforms

internal fun isInvalidCommonRule(platform: URLUtils.Platform, username: String): Boolean =
    usesCommonRule(platform) && username.isNotBlank() && username.dropSpaces().isInvalidUsername()

internal fun isValid(platform: URLUtils.Platform, username: String): Boolean =
    !isInvalidCommonRule(platform, username) && !isInvalidNotNumbersOnly(platform, username)

internal fun isCaseSensitive(platform: URLUtils.Platform): Boolean =
    platform == URLUtils.Platform.LIT_LINK

internal val sitePlatforms = URLUtils.Platform.entries.filterNot {
    it == URLUtils.Platform.YOUTUBE_SEARCH || it == URLUtils.Platform.BILIBILI_SEARCH
}

internal fun selectedSite(index: Int): URLUtils.Platform =
    URLUtils.Platform.entries[normalizedPlatformIndex(index)].takeIf { it in sitePlatforms }
        ?: sitePlatforms.first()

internal fun normalizedPlatformIndex(index: Int): Int =
    index.coerceIn(0, URLUtils.Platform.entries.lastIndex)
