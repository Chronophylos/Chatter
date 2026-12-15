package me.lesh.chatter.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiteIconsTest {
    private fun askedSite(url: String) = SiteIcons.iconUrls(url)?.first()?.removePrefix("https://icons.duckduckgo.com/ip3/")?.removeSuffix(".ico")

    @Test
    fun googleIsAskedOnlyAfterDuckDuckGo() {
        assertEquals(
            listOf("https://icons.duckduckgo.com/ip3/instagram.com.ico", "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=https://instagram.com&size=64"),
            SiteIcons.iconUrls("https://www.instagram.com/p/x"),
        )
    }

    @Test
    fun theChosenServicesAreAskedInTheirOrder() {
        assertEquals(
            listOf(
                "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=https://instagram.com&size=64",
                "https://icons.duckduckgo.com/ip3/instagram.com.ico",
            ),
            SiteIcons.iconUrls("https://instagram.com", listOf(SiteIconSource.Google, SiteIconSource.DuckDuckGo)),
        )
        assertNull(SiteIcons.iconUrls("https://instagram.com", emptyList()))
    }

    @Test
    fun aMoveStopsAtEitherEnd() {
        val order = listOf(SiteIconSource.DuckDuckGo, SiteIconSource.Google)
        assertEquals(order.reversed(), SiteIconSource.move(order, SiteIconSource.Google, -5))
        assertEquals(order, SiteIconSource.move(order, SiteIconSource.Google, 3))
    }

    @Test
    fun aServiceMissingFromTheOrderGoesLast() {
        assertEquals(listOf(SiteIconSource.Google, SiteIconSource.DuckDuckGo), SiteIconSource.ordered(listOf(SiteIconSource.Google)))
        assertEquals(SiteIconSource.entries, SiteIconSource.ordered(emptyList()))
    }

    @Test
    fun aLinkGetsTheIconOfItsSite() {
        assertEquals("github.com", askedSite("https://github.com/derLesh/Chatter"))
        assertEquals("docs.github.com", askedSite("http://docs.github.com"))
    }

    @Test
    fun oneSiteAskedForOnce() {
        // OkHttp lowercases the host, and "www." is the same site.
        assertEquals("reddit.com", askedSite("https://www.Reddit.com/r/x?utm=1"))
        assertEquals("reddit.com", askedSite("https://reddit.com./r/x"))
    }

    @Test
    fun theIconIsOfTheSiteTheLinkOpens() {
        assertEquals("evil.example", askedSite("https://twitch.tv@evil.example/x"))
        assertEquals("evil.example", askedSite("https://evil.example\\@twitch.tv/x"))
        // A host in another script is asked for in punycode, as it is opened.
        assertEquals("xn--twtch-o2e.tv", askedSite("https://twіtch.tv"))
    }

    @Test
    fun anAddressWithoutANamedSiteGetsNone() {
        assertNull(SiteIcons.iconUrls("https://192.168.0.1/admin"))
        assertNull(SiteIcons.iconUrls("http://[::1]/"))
        assertNull(SiteIcons.iconUrls("https://localhost:8080"))
        assertNull(SiteIcons.iconUrls("ftp://files.example.com"))
        assertNull(SiteIcons.iconUrls("not a link"))
    }
}
