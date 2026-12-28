package com.app.pakeplus

import com.app.pakeplus.WebPolicy.Route
import org.junit.Assert.*
import org.junit.Test

class WebPolicyTest {
    private val start = "https://example.org/"
    private val local = "file:///android_asset/pp-web/index.html"

    @Test fun startsAndOrigins() {
        assertTrue(WebPolicy.validStart(local))
        assertTrue(WebPolicy.validStart(start))
        assertTrue(WebPolicy.sameOrigin(start, "https://EXAMPLE.org:443/a"))
        assertTrue(WebPolicy.sameOrigin(local, "file:///android_asset/pp-web/pages/page.html"))
        assertFalse(WebPolicy.sameOrigin(start, "http://example.org/"))
        assertFalse(WebPolicy.sameOrigin(start, "https://example.org:444/"))
        assertFalse(WebPolicy.sameOrigin(start, "https://example.org.invalid/"))
        assertFalse(WebPolicy.sameOrigin(local, "file:///android_asset/other/index.html"))
        for (url in listOf("file:///tmp/a", "file:///android_asset/../a", "file:///android_asset/%2e%2e/a",
            "javascript:void(0)", "data:text/plain,hello", "https://", "https://user@example.org/")) {
            assertFalse(url, WebPolicy.validStart(url))
        }
    }

    @Test fun externalNavigationRequiresMainFrameGesture() {
        for (url in listOf("mailto:test@example.org", "tel:123", "market://details?id=test")) {
            assertEquals(Route.EXTERNAL, WebPolicy.route(start, url, true, true))
            assertEquals(Route.BLOCK, WebPolicy.route(start, url, false, true))
            assertEquals(Route.BLOCK, WebPolicy.route(start, url, true, false))
        }
        assertEquals(Route.WEB, WebPolicy.route(start, "https://example.com/", false, false))
        assertEquals(Route.BLOCK, WebPolicy.route(start, local, true, true))
        assertEquals(Route.BLOCK, WebPolicy.route(start, "content://demo/path", true, true))
        assertEquals(Route.INTENT, WebPolicy.route(start, "intent://demo/#Intent;end", true, true))
        assertEquals(Route.BLOCK, WebPolicy.route(start, "intent://demo/#Intent;end", true, false))
    }

    @Test fun safeAreaModes() {
        val inputs = listOf("all","top","bottom","left","right","horizontal","vertical","none","fullscreen","unknown")
        val expected = listOf("1234","0200","0004","1000","0030","1030","0204","0000","0000","1234")
        for ((i, area) in inputs.withIndex()) {
            assertEquals(area, expected[i], WebPolicy.padding(area, 1, 2, 3, 4).joinToString(""))
        }
    }
}
