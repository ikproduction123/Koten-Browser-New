package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.KotenBrowserDatabase
import com.example.data.model.AdBlockStatEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.BrowserTabEntity
import com.example.data.model.HistoryEntity
import com.example.data.repository.BrowserRepository
import com.example.engine.KotenRustEngine
import com.example.model.BrowserTab
import com.example.model.QuickShortcut
import com.example.model.SearchEngine
import com.example.ui.theme.DarkThemeSetting
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed class WebCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebCommand()
    data class GoBack(val tabId: String) : WebCommand()
    data class GoForward(val tabId: String) : WebCommand()
    data class Reload(val tabId: String) : WebCommand()
    data class StopLoading(val tabId: String) : WebCommand()
    data class ToggleDarkMode(val tabId: String, val enable: Boolean) : WebCommand()
    data class ToggleDesktop(val tabId: String, val enable: Boolean) : WebCommand()
}

data class BlockLogItem(
    val domain: String,
    val category: KotenRustEngine.BlockCategory,
    val timestamp: Long = System.currentTimeMillis()
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BrowserRepository

    init {
        val database = KotenBrowserDatabase.getDatabase(application, viewModelScope)
        repository = BrowserRepository(database.browserDao())
    }

    // --- Tab Management ---
    private val initialTab = BrowserTab(
        id = UUID.randomUUID().toString(),
        title = "Beranda Koten",
        url = "about:home",
        isWebDarkMode = true
    )

    private val _tabs = MutableStateFlow<List<BrowserTab>>(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String>(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<BrowserTab?> = MutableStateFlow<BrowserTab?>(initialTab)

    // --- Webview Action Commands ---
    private val _webCommands = MutableSharedFlow<WebCommand>(extraBufferCapacity = 64)
    val webCommands: SharedFlow<WebCommand> = _webCommands.asSharedFlow()

    // --- UI Modals State ---
    val isTabOverviewOpen = MutableStateFlow(false)
    val isMenuOpen = MutableStateFlow(false)
    val isBookmarksOpen = MutableStateFlow(false)
    val isHistoryOpen = MutableStateFlow(false)
    val isShieldModalOpen = MutableStateFlow(false)
    val isSettingsOpen = MutableStateFlow(false)
    val isRustDiagnosticsOpen = MutableStateFlow(false)
    val isQuickSearchFocused = MutableStateFlow(false)

    // --- Preferences ---
    val darkThemeSetting = MutableStateFlow(DarkThemeSetting.DARK) // Default to Dark comfort
    val isShieldEnabled = MutableStateFlow(true)
    val isGlobalWebDarkMode = MutableStateFlow(true)
    val searchEngine = MutableStateFlow(SearchEngine.DUCKDUCKGO)

    // --- Repository Flows ---
    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHistory: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adBlockStats: StateFlow<AdBlockStatEntity?> = repository.adBlockStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val whitelistedDomains: StateFlow<List<String>> = repository.whitelistedDomains
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Real-time Block Log ---
    private val _recentBlocks = MutableStateFlow<List<BlockLogItem>>(emptyList())
    val recentBlocks: StateFlow<List<BlockLogItem>> = _recentBlocks.asStateFlow()

    // --- Starter Shortcuts ---
    val quickShortcuts = listOf(
        QuickShortcut("Rust Lang", "https://www.rust-lang.org", "🦀", isRustBadge = true),
        QuickShortcut("Rust Docs", "https://doc.rust-lang.org/book/", "📖", isRustBadge = true),
        QuickShortcut("DuckDuckGo", "https://duckduckgo.com", "🦆"),
        QuickShortcut("GitHub", "https://github.com", "🐙"),
        QuickShortcut("Wikipedia", "https://id.wikipedia.org", "🌐"),
        QuickShortcut("Detik News", "https://news.detik.com", "📰"),
        QuickShortcut("Kompas", "https://www.kompas.com", "🗞️"),
        QuickShortcut("Reddit", "https://www.reddit.com", "🤖")
    )

    init {
        // Observe tabs to keep activeTab synced
        viewModelScope.launch {
            _tabs.collect { tabList ->
                val currentId = _activeTabId.value
                val matched = tabList.find { it.id == currentId } ?: tabList.firstOrNull()
                (activeTab as MutableStateFlow).value = matched
                if (matched != null && matched.id != currentId) {
                    _activeTabId.value = matched.id
                }
            }
        }
    }

    // --- Tab Operations ---
    fun openNewTab(url: String = "about:home", isIncognito: Boolean = false) {
        val newTab = BrowserTab(
            id = UUID.randomUUID().toString(),
            title = if (url == "about:home") (if (isIncognito) "Tab Pribadi (Ghost)" else "Tab Baru") else "Memuat...",
            url = url,
            isIncognito = isIncognito,
            isWebDarkMode = isGlobalWebDarkMode.value
        )
        val currentList = _tabs.value.toMutableList()
        currentList.add(newTab)
        _tabs.value = currentList
        _activeTabId.value = newTab.id
        isTabOverviewOpen.value = false

        if (url != "about:home") {
            _webCommands.tryEmit(WebCommand.LoadUrl(newTab.id, url))
        }
    }

    fun switchTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            isTabOverviewOpen.value = false
        }
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == tabId }
        if (index != -1) {
            val wasActive = _activeTabId.value == tabId
            currentList.removeAt(index)

            if (currentList.isEmpty()) {
                val newTab = BrowserTab(
                    id = UUID.randomUUID().toString(),
                    title = "Beranda Koten",
                    url = "about:home",
                    isWebDarkMode = isGlobalWebDarkMode.value
                )
                currentList.add(newTab)
                _tabs.value = currentList
                _activeTabId.value = newTab.id
            } else {
                _tabs.value = currentList
                if (wasActive) {
                    val nextIndex = (index - 1).coerceAtLeast(0)
                    _activeTabId.value = currentList[nextIndex].id
                }
            }
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean = false) {
        if (incognitoOnly) {
            val nonIncognito = _tabs.value.filter { !it.isIncognito }
            if (nonIncognito.isNotEmpty()) {
                _tabs.value = nonIncognito
                _activeTabId.value = nonIncognito.first().id
            } else {
                val fresh = BrowserTab(
                    id = UUID.randomUUID().toString(),
                    title = "Beranda Koten",
                    url = "about:home",
                    isWebDarkMode = isGlobalWebDarkMode.value
                )
                _tabs.value = listOf(fresh)
                _activeTabId.value = fresh.id
            }
        } else {
            val fresh = BrowserTab(
                id = UUID.randomUUID().toString(),
                title = "Beranda Koten",
                url = "about:home",
                isWebDarkMode = isGlobalWebDarkMode.value
            )
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        }
        isTabOverviewOpen.value = false
    }

    // --- Navigation & Omnibox ---
    fun searchOrNavigate(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return

        val targetUrl = formatUrlOrSearch(trimmed)
        val currentTab = activeTab.value ?: return

        updateTabState(currentTab.id) {
            it.copy(
                url = targetUrl,
                title = "Memuat...",
                isLoading = true,
                progress = 10
            )
        }
        _webCommands.tryEmit(WebCommand.LoadUrl(currentTab.id, targetUrl))
    }

    private fun formatUrlOrSearch(query: String): String {
        val isDomainLike = (query.contains(".") && !query.contains(" ") && query.indexOf(".") > 0)
        return when {
            query.startsWith("http://") || query.startsWith("https://") -> query
            query.startsWith("about:") -> query
            isDomainLike -> "https://$query"
            else -> searchEngine.value.searchUrl + Uri.encode(query)
        }
    }

    fun goBack() {
        val tab = activeTab.value ?: return
        if (tab.canGoBack) {
            _webCommands.tryEmit(WebCommand.GoBack(tab.id))
        }
    }

    fun goForward() {
        val tab = activeTab.value ?: return
        if (tab.canGoForward) {
            _webCommands.tryEmit(WebCommand.GoForward(tab.id))
        }
    }

    fun reload() {
        val tab = activeTab.value ?: return
        _webCommands.tryEmit(WebCommand.Reload(tab.id))
    }

    fun stopLoading() {
        val tab = activeTab.value ?: return
        _webCommands.tryEmit(WebCommand.StopLoading(tab.id))
    }

    fun navigateToHome() {
        val tab = activeTab.value ?: return
        updateTabState(tab.id) {
            it.copy(
                url = "about:home",
                title = if (it.isIncognito) "Tab Pribadi (Ghost)" else "Beranda Koten",
                isLoading = false,
                progress = 0
            )
        }
    }

    // --- Webview Updates Callback ---
    fun onPageStarted(tabId: String, url: String) {
        updateTabState(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 15,
                isSecure = url.startsWith("https://")
            )
        }
    }

    fun onPageFinished(tabId: String, url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val pageTitle = title?.ifBlank { url } ?: url
        updateTabState(tabId) {
            it.copy(
                url = url,
                title = pageTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isSecure = url.startsWith("https://")
            )
        }

        val tab = _tabs.value.find { it.id == tabId }
        // Save to history if not incognito and not internal about:
        if (tab != null && !tab.isIncognito && url != "about:home" && url != "about:blank") {
            viewModelScope.launch {
                repository.recordHistory(pageTitle, url)
            }
        }
    }

    fun onProgressChanged(tabId: String, newProgress: Int) {
        updateTabState(tabId) {
            it.copy(
                progress = newProgress,
                isLoading = newProgress < 100
            )
        }
    }

    fun onAdOrTrackerBlocked(tabId: String, domain: String, category: KotenRustEngine.BlockCategory) {
        updateTabState(tabId) {
            if (category == KotenRustEngine.BlockCategory.TRACKER_TELEMETRY) {
                it.copy(trackersBlocked = it.trackersBlocked + 1)
            } else {
                it.copy(adsBlocked = it.adsBlocked + 1)
            }
        }

        // Add to recent log
        val logItem = BlockLogItem(domain = domain, category = category)
        val currentLogs = _recentBlocks.value.toMutableList()
        currentLogs.add(0, logItem)
        if (currentLogs.size > 50) currentLogs.removeAt(currentLogs.size - 1)
        _recentBlocks.value = currentLogs

        // Increment database stats
        viewModelScope.launch {
            val isTracker = (category == KotenRustEngine.BlockCategory.TRACKER_TELEMETRY)
            repository.incrementBlockedAds(
                ads = if (isTracker) 0 else 1,
                trackers = if (isTracker) 1 else 0,
                bytes = 48000L, // avg 48KB saved per ad asset dropped
                timeSavedMs = 65L // ~65ms network roundtrip saved
            )
        }
    }

    // --- Dark Mode & Feature Toggles ---
    fun toggleWebDarkMode() {
        val tab = activeTab.value ?: return
        val newState = !tab.isWebDarkMode
        updateTabState(tab.id) { it.copy(isWebDarkMode = newState) }
        _webCommands.tryEmit(WebCommand.ToggleDarkMode(tab.id, newState))
    }

    fun toggleDesktopMode() {
        val tab = activeTab.value ?: return
        val newState = !tab.isDesktopMode
        updateTabState(tab.id) { it.copy(isDesktopMode = newState) }
        _webCommands.tryEmit(WebCommand.ToggleDesktop(tab.id, newState))
        _webCommands.tryEmit(WebCommand.Reload(tab.id))
    }

    fun toggleShield() {
        isShieldEnabled.value = !isShieldEnabled.value
    }

    fun setDarkTheme(setting: DarkThemeSetting) {
        darkThemeSetting.value = setting
    }

    // --- Bookmarks & History ---
    fun toggleBookmarkCurrentTab() {
        val tab = activeTab.value ?: return
        if (tab.url.isNotBlank() && tab.url != "about:home") {
            viewModelScope.launch {
                repository.toggleBookmark(title = tab.title, url = tab.url)
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistory(id)
        }
    }

    fun clearBrowsingHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun toggleDomainWhitelist(domain: String) {
        viewModelScope.launch {
            if (whitelistedDomains.value.contains(domain)) {
                repository.removeFromWhitelist(domain)
            } else {
                repository.addToWhitelist(domain)
            }
        }
    }

    private fun updateTabState(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        val current = _tabs.value.map {
            if (it.id == tabId) transform(it) else it
        }
        _tabs.value = current
    }
}
