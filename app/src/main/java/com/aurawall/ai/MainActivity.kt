package com.aurawall.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurawall.ai.ui.MainViewModel
import com.aurawall.ai.ui.components.PreviewOverlayDialog
import com.aurawall.ai.ui.screens.CreateScreen
import com.aurawall.ai.ui.screens.GalleryScreen
import com.aurawall.ai.ui.screens.SettingsScreen
import com.aurawall.ai.ui.theme.AuraWallTheme
import com.aurawall.ai.ui.theme.DangerRed
import com.aurawall.ai.ui.theme.SurfaceDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            AuraWallTheme {
                AuraWallApp()
            }
        }
    }
}

@Composable
private fun AuraWallApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarIsError by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarIsError = state.errorMessage != null
            snackbarHostState.showSnackbar(
                message = msg,
                duration = if (snackbarIsError) SnackbarDuration.Long else SnackbarDuration.Short
            )
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (snackbarIsError) Color(0xFF3B151B) else Color(0xFF1D1D33),
                    contentColor = if (snackbarIsError) DangerRed else Color.White
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Üret") },
                    label = { Text("Üret") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Collections, contentDescription = "Koleksiyon") },
                    label = { Text("Koleksiyon") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Ayarlar") },
                    label = { Text("Ayarlar") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> CreateScreen(
                    state = state,
                    onPromptChange = viewModel::updatePrompt,
                    onSelectStyle = viewModel::selectStyle,
                    onToggleClockSafe = viewModel::toggleClockSafe,
                    onPickReference = viewModel::setReferenceImage,
                    onSelectReferenceMode = viewModel::setReferenceMode,
                    onGenerateCustom = { viewModel.generateWallpaper(isRandom = false) },
                    onGenerateRandom = { viewModel.generateWallpaper(isRandom = true) },
                    onOpenPreview = viewModel::openPreview,
                    onOpenSettings = { selectedTab = 2 }
                )

                1 -> GalleryScreen(
                    state = state,
                    onToggleFilter = viewModel::toggleFavoritesFilter,
                    onOpenPreview = viewModel::openPreview,
                    onToggleFavorite = viewModel::toggleFavorite
                )

                2 -> SettingsScreen(
                    state = state,
                    onSaveSettings = viewModel::updateSettings,
                    onTestGemini = viewModel::testGeminiConnection,
                    onTestCloudflare = viewModel::testCloudflareConnection,
                    onFetchModels = viewModel::fetchAvailableModels
                )
            }
        }
    }

    state.previewWallpaper?.let { item ->
        PreviewOverlayDialog(
            item = item,
            onDismiss = viewModel::closePreview,
            onApply = { target -> viewModel.applyWallpaper(item, target) },
            onExport = { viewModel.exportToGallery(item) },
            onToggleFavorite = { viewModel.toggleFavorite(item) },
            onDelete = { viewModel.deleteWallpaper(item) },
            onReusePrompt = {
                viewModel.reusePrompt(item)
                selectedTab = 0
            }
        )
    }
}
