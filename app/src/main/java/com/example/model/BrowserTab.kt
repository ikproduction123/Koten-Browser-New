package com.example.model

import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Tab Baru",
    val url: String = "about:home",
    val displayUrl: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isIncognito: Boolean = false,
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val isWebDarkMode: Boolean = true, // Default to true as user requested dark mode comfort!
    val isDesktopMode: Boolean = false,
    val isReaderMode: Boolean = false,
    val isSecure: Boolean = false,
    val lastAccessed: Long = System.currentTimeMillis()
) {
    val isHome: Boolean
        get() = url.isBlank() || url == "about:home" || url == "about:blank"
}
