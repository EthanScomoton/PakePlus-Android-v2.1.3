package com.app.pakeplus

import java.net.URI

/** Decisions that can be exercised without an emulator. */
internal object WebPolicy {
    enum class Route { WEB, EXTERNAL, INTENT, BLOCK }

    private fun parse(text: String): URI? = try {
        URI(text)
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: java.net.URISyntaxException) {
        null
    }

    private fun network(uri: URI): Boolean =
        (uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
            uri.host != null && uri.rawUserInfo == null && uri.port in -1..65535

    private fun asset(uri: URI): Boolean {
        val path = uri.path ?: return false
        return uri.scheme == "file" && uri.rawAuthority == null &&
            path.startsWith("/android_asset/") && path.split('/').none { it == "." || it == ".." } &&
            !path.contains('\\') && !path.contains('\u0000')
    }

    fun validStart(value: String): Boolean {
        val uri = parse(value) ?: return false
        return network(uri) || asset(uri)
    }

    private fun port(uri: URI) = when {
        uri.port != -1 -> uri.port
        uri.scheme.equals("https", true) -> 443
        else -> 80
    }

    fun sameOrigin(start: String, value: String): Boolean {
        val first = parse(start) ?: return false
        val next = parse(value) ?: return false
        if (asset(first)) {
            if (!asset(next)) return false
            val folder = first.path.substringBeforeLast('/') + "/"
            return next.path.startsWith(folder)
        }
        return network(first) && network(next) && first.scheme.equals(next.scheme, true) &&
            first.host.equals(next.host, true) && port(first) == port(next)
    }

    fun route(start: String, value: String, mainFrame: Boolean, gesture: Boolean): Route {
        val uri = parse(value) ?: return Route.BLOCK
        if (network(uri)) return Route.WEB
        if (asset(uri) && sameOrigin(start, value)) return Route.WEB
        if (!mainFrame || !gesture) return Route.BLOCK
        return when (uri.scheme?.lowercase()) {
            "intent" -> Route.INTENT
            "tel", "mailto", "sms", "geo", "market", "weixin", "alipays",
            "taobao", "mqq", "whatsapp", "baidumap", "androidamap" -> Route.EXTERNAL
            else -> Route.BLOCK
        }
    }

    fun padding(area: String, left: Int, top: Int, right: Int, bottom: Int): IntArray {
        val all = area !in setOf("top", "bottom", "left", "right", "horizontal", "vertical", "none", "fullscreen")
        return intArrayOf(
            if (all || area == "left" || area == "horizontal") left else 0,
            if (all || area == "top" || area == "vertical") top else 0,
            if (all || area == "right" || area == "horizontal") right else 0,
            if (all || area == "bottom" || area == "vertical") bottom else 0,
        )
    }
}
