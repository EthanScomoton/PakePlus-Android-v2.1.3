package com.app.pakeplus

import android.webkit.WebView
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {
    @Test fun loadPackagedConfigAndRecreate() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val settings = activity.assets.open("app.json").bufferedReader().use { JSONObject(it.readText()) }
        val view = activity.findViewById<WebView>(R.id.webview)
        val start = settings.getString("webUrl")
        assertEquals(start, shadowOf(view).lastLoadedUrl)
        assertTrue(view.settings.javaScriptEnabled)
        assertFalse(view.settings.allowFileAccess)
        assertFalse(view.settings.allowContentAccess)
        assertTrue(view.settings.mediaPlaybackRequiresUserGesture)
        val agent = settings.optString("userAgent")
        if (agent.isNotEmpty()) assertEquals(agent, view.settings.userAgentString)
        controller.recreate()
        assertNotNull(controller.get().findViewById<WebView>(R.id.webview))
        controller.pause().stop().destroy()
        assertNull(view.parent)
    }
}
