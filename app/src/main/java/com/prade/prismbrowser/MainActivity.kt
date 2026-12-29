package com.prade.prismbrowser

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.ui.screens.BrowserRootScreen
import com.prade.prismbrowser.ui.theme.PrismBrowserTheme
import com.prade.prismbrowser.viewmodel.BrowserEvent
import com.prade.prismbrowser.viewmodel.BrowserViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()
    private var pendingSaveAsMedia: DetectedMedia? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onVpnPermissionResult(result.resultCode == RESULT_OK)
    }

    private val runtimePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ -> }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onLocationPermissionResult(granted)
    }

    private val chooseWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        viewModel.onWallpaperPicked(uri)
    }

    private val saveAsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val target = pendingSaveAsMedia
        pendingSaveAsMedia = null
        if (uri != null && target != null) {
            viewModel.downloadSniffedMedia(target, destinationUri = uri)
        }
    }

    private val chooseFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            viewModel.onDownloadFolderPicked(treeUri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()

            LaunchedEffect(systemDark) {
                viewModel.setSystemDarkTheme(systemDark)
            }

            val isDarkIcons = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> !systemDark
                ThemeMode.LIGHT -> true
                ThemeMode.DARK -> false
            }
            LaunchedEffect(isDarkIcons) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = isDarkIcons
                    isAppearanceLightNavigationBars = isDarkIcons
                }
            }

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is BrowserEvent.LaunchIntent -> {
                            try {
                                startActivity(event.intent)
                            } catch (_: Exception) {
                                event.fallbackUrl?.let { viewModel.loadUrlInActiveTab(it) }
                            }
                        }

                        is BrowserEvent.RequestVpnPermission -> {
                            vpnPermissionLauncher.launch(event.intent)
                        }

                        BrowserEvent.RequestRuntimePermissions -> {
                            requestMissingRuntimePermissions()
                        }

                        BrowserEvent.RequestLocationPermission -> {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                viewModel.onLocationPermissionResult(true)
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }

                        is BrowserEvent.RequestSaveAs -> {
                            pendingSaveAsMedia = event.media
                            saveAsLauncher.launch(event.suggestedName)
                        }

                        BrowserEvent.RequestChooseDownloadFolder -> {
                            chooseFolderLauncher.launch(null)
                        }

                        BrowserEvent.RequestChooseWallpaper -> {
                            chooseWallpaperLauncher.launch("image/*")
                        }
                    }
                }
            }

            PrismBrowserTheme(
                themeMode = state.settings.themeMode,
                themePalette = state.settings.themePalette,
                glassIntensity = state.settings.glassIntensity,
            ) {
                BrowserRootScreen(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val url = intent.dataString
            if (!url.isNullOrBlank()) {
                viewModel.createNewTab(incognito = false, initialUrl = url)
            }
        }
    }

    private fun requestMissingRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(
                Manifest.permission.POST_NOTIFICATIONS,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
            ).forEach { perm ->
                if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                    needed += perm
                }
            }
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
        if (needed.isNotEmpty()) {
            runtimePermissionsLauncher.launch(needed.toTypedArray())
        }
    }
}
