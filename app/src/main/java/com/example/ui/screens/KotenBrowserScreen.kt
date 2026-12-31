package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.components.KotenBookmarksSheet
import com.example.ui.components.KotenBottomBar
import com.example.ui.components.KotenHistorySheet
import com.example.ui.components.KotenHomeView
import com.example.ui.components.KotenMenuSheet
import com.example.ui.components.KotenQuickSearchModal
import com.example.ui.components.KotenRustDiagnosticsSheet
import com.example.ui.components.KotenSettingsDialog
import com.example.ui.components.KotenShieldDialog
import com.example.ui.components.KotenTabOverview
import com.example.ui.components.KotenTopBar
import com.example.ui.components.KotenWebViewContainer
import com.example.viewmodel.BrowserViewModel

@Composable
fun KotenBrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsState()
    val isTabOverviewOpen by viewModel.isTabOverviewOpen.collectAsState()
    val isMenuOpen by viewModel.isMenuOpen.collectAsState()
    val isShieldModalOpen by viewModel.isShieldModalOpen.collectAsState()
    val isBookmarksOpen by viewModel.isBookmarksOpen.collectAsState()
    val isHistoryOpen by viewModel.isHistoryOpen.collectAsState()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsState()
    val isRustDiagnosticsOpen by viewModel.isRustDiagnosticsOpen.collectAsState()
    val isQuickSearchFocused by viewModel.isQuickSearchFocused.collectAsState()

    // Handle Hardware & Gesture Back Navigation
    BackHandler(enabled = true) {
        when {
            isQuickSearchFocused -> viewModel.isQuickSearchFocused.value = false
            isTabOverviewOpen -> viewModel.isTabOverviewOpen.value = false
            activeTab?.canGoBack == true -> viewModel.goBack()
            activeTab?.isHome == false -> viewModel.navigateToHome()
            else -> {
                // At root home with no back history - let system handle minimize
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Scaffold(
            topBar = {
                KotenTopBar(
                    viewModel = viewModel,
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                KotenBottomBar(
                    viewModel = viewModel
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (activeTab?.isHome == true) {
                    KotenHomeView(viewModel = viewModel)
                } else {
                    KotenWebViewContainer(viewModel = viewModel)
                }
            }
        }

        // --- Overlays & Modals ---
        if (isTabOverviewOpen) {
            KotenTabOverview(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isMenuOpen) {
            KotenMenuSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.isMenuOpen.value = false }
            )
        }

        if (isShieldModalOpen) {
            KotenShieldDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.isShieldModalOpen.value = false }
            )
        }

        if (isBookmarksOpen) {
            KotenBookmarksSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.isBookmarksOpen.value = false }
            )
        }

        if (isHistoryOpen) {
            KotenHistorySheet(
                viewModel = viewModel,
                onDismiss = { viewModel.isHistoryOpen.value = false }
            )
        }

        if (isSettingsOpen) {
            KotenSettingsDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.isSettingsOpen.value = false }
            )
        }

        if (isRustDiagnosticsOpen) {
            KotenRustDiagnosticsSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.isRustDiagnosticsOpen.value = false }
            )
        }

        if (isQuickSearchFocused) {
            KotenQuickSearchModal(
                viewModel = viewModel,
                onDismiss = { viewModel.isQuickSearchFocused.value = false }
            )
        }
    }
}
