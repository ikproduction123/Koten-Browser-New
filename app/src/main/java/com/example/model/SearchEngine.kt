package com.example.model

enum class SearchEngine(val displayName: String, val searchUrl: String, val iconText: String) {
    DUCKDUCKGO("DuckDuckGo (Privasi)", "https://duckduckgo.com/?q=", "🦆"),
    GOOGLE("Google Search", "https://www.google.com/search?q=", "🔍"),
    BING("Microsoft Bing", "https://www.bing.com/search?q=", "🌐"),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=", "🌳")
}

data class QuickShortcut(
    val title: String,
    val url: String,
    val iconEmoji: String,
    val isRustBadge: Boolean = false
)
