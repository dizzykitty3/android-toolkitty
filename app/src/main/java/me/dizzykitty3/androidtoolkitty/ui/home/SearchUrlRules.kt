package me.dizzykitty3.androidtoolkitty.ui.home

import me.dizzykitty3.androidtoolkitty.HTTPS
import me.dizzykitty3.androidtoolkitty.utils.StringUtils.removeTrailingPeriod
import me.dizzykitty3.androidtoolkitty.utils.URLUtils.getSuffix

private const val FULL_WIDTH_PERIOD = "。"
private const val HALF_WIDTH_PERIOD = "."
private const val FULL_WIDTH_SPACE = "　"
private const val HALF_WIDTH_SPACE = " "

internal const val HTTP = "http://"

internal fun normalizeUrlInput(input: String): String =
    input.replace(FULL_WIDTH_PERIOD, HALF_WIDTH_PERIOD)
        .replace(HALF_WIDTH_SPACE, HALF_WIDTH_PERIOD)
        .replace(FULL_WIDTH_SPACE, HALF_WIDTH_PERIOD)

internal fun completeWebpageUrl(url: String, scheme: String = HTTPS): String {
    if (url.startsWith(HTTPS, true) || url.startsWith(HTTP, true)) return url
    val host = url.takeWhile { it !in "/?#" }
    val domain = host.removeTrailingPeriod()
    val suffix = if (':' in domain || domain == "localhost") "" else domain.getSuffix()
    return scheme + domain + suffix + url.drop(host.length)
}

internal fun displayedUrlSuffix(url: String): String = when {
    url.any { it in "/?#" } -> ""
    url.isEmpty() || url == "localhost" || ':' in url -> ""
    url.endsWith(".") -> url.removeTrailingPeriod().getSuffix().removePrefix(".")
    else -> url.removeTrailingPeriod().getSuffix()
}
