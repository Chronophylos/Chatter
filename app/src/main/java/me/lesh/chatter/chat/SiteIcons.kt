package me.lesh.chatter.chat

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * A service that has the icons of sites. Asked in the order the user put them in; the next only
 * for a site the one before answers 404 for, which DuckDuckGo does even for large sites such as
 * instagram.com.
 */
enum class SiteIconSource(val host: String) {
    DuckDuckGo("icons.duckduckgo.com") {
        override fun iconUrl(site: String) = "https://$host/ip3/$site.ico"
    },

    /**
     * The host google.com/s2/favicons redirects to, asked directly: pictures follow no redirect to
     * another host ([me.lesh.chatter.net.ImageRedirects]).
     */
    Google("t1.gstatic.com") {
        override fun iconUrl(site: String) =
            "https://$host/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=https://$site&size=$GOOGLE_SIZE"
    };

    abstract fun iconUrl(site: String): String

    companion object {
        /** All services in [order], each once; one missing from it, such as a new one, goes last. */
        fun ordered(order: List<SiteIconSource>): List<SiteIconSource> = (order + entries).distinct()

        /** [order] with [source] moved by [by] places, no further than either end. */
        fun move(order: List<SiteIconSource>, source: SiteIconSource, by: Int): List<SiteIconSource> {
            val moved = order.toMutableList()
            val to = (moved.indexOf(source) + by).coerceIn(0, moved.lastIndex)
            moved.remove(source)
            moved.add(to, source)
            return moved
        }
    }
}

/** Google scales the icon to this, in pixels; about the size it is drawn at. */
private const val GOOGLE_SIZE = 64

/**
 * The small icon of the site a link goes to, drawn in front of the link.
 *
 * Asked from an icon service ([SiteIconSource]), never from the site: every request tells a site
 * the phone's IP address, and IP loggers are linked in chats to collect them. The service learns
 * only the site's name, and answers 404 for a site without an icon.
 */
object SiteIcons {
    /**
     * Where the icon of the site [url] goes to is asked for, in order, or null for a link that is
     * not http(s) to a named site, such as an IP address, or with no [sources]. [sources] are asked
     * in their order. The host is the one OkHttp reads, the same one the link opens.
     */
    fun iconUrls(url: String, sources: List<SiteIconSource> = SiteIconSource.entries): List<String>? {
        if (sources.isEmpty()) return null
        val parsed = url.toHttpUrlOrNull() ?: return null
        val host = parsed.host.removeSuffix(".").removePrefix("www.")
        if (!ImageLinks.isPlainHost(host)) return null
        // No top-level domain is all digits, so this is an IPv4 address.
        if (host.substringAfterLast('.').all { it.isDigit() }) return null
        return sources.map { it.iconUrl(host) }
    }
}
