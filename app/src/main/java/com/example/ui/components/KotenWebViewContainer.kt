package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.KotenRustEngine
import com.example.model.BrowserTab
import com.example.viewmodel.BrowserViewModel
import com.example.viewmodel.WebCommand
import kotlinx.coroutines.flow.collectLatest

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KotenWebViewContainer(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsState()
    val isShieldEnabled by viewModel.isShieldEnabled.collectAsState()
    val whitelistedDomains by viewModel.whitelistedDomains.collectAsState()
    val context = LocalContext.current

    // Retain created WebViews per tabId for instant tab switching without reloads
    val webViewPool = remember { mutableStateMapOf<String, WebView>() }

    // Listen to ViewModel commands (Back, Forward, Reload, etc.)
    LaunchedEffect(viewModel) {
        viewModel.webCommands.collectLatest { command ->
            when (command) {
                is WebCommand.LoadUrl -> {
                    webViewPool[command.tabId]?.loadUrl(command.url)
                }
                is WebCommand.GoBack -> {
                    val wv = webViewPool[command.tabId]
                    if (wv?.canGoBack() == true) wv.goBack()
                }
                is WebCommand.GoForward -> {
                    val wv = webViewPool[command.tabId]
                    if (wv?.canGoForward() == true) wv.goForward()
                }
                is WebCommand.Reload -> {
                    webViewPool[command.tabId]?.reload()
                }
                is WebCommand.StopLoading -> {
                    webViewPool[command.tabId]?.stopLoading()
                }
                is WebCommand.ToggleDarkMode -> {
                    val script = KotenRustEngine.getWebDarkModeScript(command.enable)
                    webViewPool[command.tabId]?.evaluateJavascript(script, null)
                }
                is WebCommand.ToggleDesktop -> {
                    val wv = webViewPool[command.tabId] ?: return@collectLatest
                    if (command.enable) {
                        wv.settings.userAgentString = DESKTOP_USER_AGENT
                        wv.settings.useWideViewPort = true
                        wv.settings.loadWithOverviewMode = true
                    } else {
                        wv.settings.userAgentString = null
                    }
                }
            }
        }
    }

    val currentTab = activeTab
    if (currentTab != null && !currentTab.isHome) {
        Box(modifier = modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val webView = webViewPool.getOrPut(currentTab.id) {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setupWebSettings(this, currentTab)

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val requestUrl = request?.url?.toString() ?: return null
                                    val decision = KotenRustEngine.shouldBlockUrl(
                                        rawUrl = requestUrl,
                                        whitelistedDomains = whitelistedDomains.toSet(),
                                        shieldEnabled = isShieldEnabled
                                    )
                                    if (decision.isBlocked) {
                                        decision.category?.let { cat ->
                                            viewModel.onAdOrTrackerBlocked(currentTab.id, decision.domain, cat)
                                        }
                                        return KotenRustEngine.createEmptyResponse()
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    url?.let { viewModel.onPageStarted(currentTab.id, it) }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    val finalUrl = url ?: ""
                                    viewModel.onPageFinished(
                                        tabId = currentTab.id,
                                        url = finalUrl,
                                        title = view?.title,
                                        canGoBack = view?.canGoBack() ?: false,
                                        canGoForward = view?.canGoForward() ?: false
                                    )

                                    // Inject Koten Shield cosmetic ad-hider CSS
                                    if (isShieldEnabled) {
                                        view?.evaluateJavascript(KotenRustEngine.getCosmeticAdHiderScript(), null)
                                    }

                                    // Inject Web Dark Mode if active on this tab
                                    if (currentTab.isWebDarkMode) {
                                        view?.evaluateJavascript(KotenRustEngine.getWebDarkModeScript(true), null)
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    super.onProgressChanged(view, newProgress)
                                    viewModel.onProgressChanged(currentTab.id, newProgress)
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    super.onReceivedTitle(view, title)
                                    if (!title.isNullOrBlank()) {
                                        viewModel.onPageFinished(
                                            tabId = currentTab.id,
                                            url = view?.url ?: currentTab.url,
                                            title = title,
                                            canGoBack = view?.canGoBack() ?: false,
                                            canGoForward = view?.canGoForward() ?: false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Load initial URL if not yet loaded
                    if (webView.url.isNullOrBlank() && currentTab.url.isNotBlank() && currentTab.url != "about:home") {
                        webView.loadUrl(currentTab.url)
                    }
                    webView
                },
                update = { webView ->
                    // Handle dynamic updates like desktop mode toggle
                    if (currentTab.isDesktopMode && webView.settings.userAgentString != DESKTOP_USER_AGENT) {
                        webView.settings.userAgentString = DESKTOP_USER_AGENT
                    } else if (!currentTab.isDesktopMode && webView.settings.userAgentString != null) {
                        webView.settings.userAgentString = null
                    }
                }
            )
        }
    }

    // Clean up webview pool when tabs are closed
    val allTabs by viewModel.tabs.collectAsState()
    val tabIds = remember(allTabs) { allTabs.map { it.id }.toSet() }
    DisposableEffect(tabIds) {
        onDispose {
            val toRemove = webViewPool.keys.filter { !tabIds.contains(it) }
            for (id in toRemove) {
                webViewPool.remove(id)?.apply {
                    stopLoading()
                    destroy()
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun setupWebSettings(webView: WebView, tab: BrowserTab) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        loadWithOverviewMode = true
        useWideViewPort = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

        if (tab.isDesktopMode) {
            userAgentString = DESKTOP_USER_AGENT
        }
    }
}
