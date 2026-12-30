package com.example.kmrltimetable

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.kmrltimetable.util.NotificationHelper
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.outlined.DirectionsSubway
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kmrltimetable.ui.RoutePreferences
import com.example.kmrltimetable.ui.TimetableViewModel
import com.example.kmrltimetable.ui.TimetableViewModelFactory
import com.example.kmrltimetable.ui.admin.AdminScreen
import com.example.kmrltimetable.ui.admin.AdminViewModel
import com.example.kmrltimetable.ui.components.AboutAppDialog
import com.example.kmrltimetable.ui.screens.FullTimetableScreen
import com.example.kmrltimetable.ui.screens.LiveTrainTrackingScreen
import com.example.kmrltimetable.ui.screens.LiveTrainTrackingViewModel
import com.example.kmrltimetable.ui.screens.StationTimingsScreen
import com.example.kmrltimetable.ui.screens.TodayScreen
import com.example.kmrltimetable.ui.screens.TomorrowScreen
import com.example.kmrltimetable.ui.screens.TrainSearchResultsScreen
import androidx.activity.compose.BackHandler
import com.example.kmrltimetable.ui.stations.StationTimingsViewModel
import com.example.kmrltimetable.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.List

enum class NavTab(val title: String, val icon: ImageVector, val showInBar: Boolean = true) {
    TODAY("Today", Icons.Default.Home),
    TOMORROW("Tomorrow", Icons.Default.DateRange),
    FULL("Full", Icons.AutoMirrored.Filled.List),
    STATION("Station", Icons.Outlined.DirectionsSubway),
    ADMIN("Admin", Icons.Default.AdminPanelSettings, showInBar = false)
}

class MainActivity : ComponentActivity() {

    private val viewModel: TimetableViewModel by viewModels {
        val app = application as KMRLApplication
        TimetableViewModelFactory(app.repository, RoutePreferences(app))
    }

    private val trackTrainFromIntent = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val trainExtra = intent?.getStringExtra("EXTRA_TRACK_TRAIN")
        if (!trainExtra.isNullOrBlank()) {
            trackTrainFromIntent.value = trainExtra
        }

        val themePrefs = ThemePreferences(this)

        setContent {
            var isDarkMode by remember { mutableStateOf(themePrefs.isDarkMode) }

            KmrlTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        initialTrackTrainNo = trackTrainFromIntent.value,
                        onClearTrackTrainNo = { trackTrainFromIntent.value = null },
                        onThemeToggle = {
                            val newMode = !isDarkMode
                            isDarkMode = newMode
                            themePrefs.isDarkMode = newMode
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val trainExtra = intent.getStringExtra("EXTRA_TRACK_TRAIN")
        if (!trainExtra.isNullOrBlank()) {
            trackTrainFromIntent.value = trainExtra
        }
    }
}

@Composable
fun MainScreen(
    viewModel: TimetableViewModel,
    isDarkMode: Boolean,
    initialTrackTrainNo: String? = null,
    onClearTrackTrainNo: () -> Unit = {},
    onThemeToggle: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(NavTab.TODAY) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var searchResultMode by remember { mutableStateOf(false) }
    var trackingTrainNo by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showReleasesDialog by remember { mutableStateOf(false) }
    var updateInfoToShow by remember { mutableStateOf<com.example.kmrltimetable.data.remote.AppUpdateInfo?>(null) }
    var detectedUpdateInfo by remember { mutableStateOf<com.example.kmrltimetable.data.remote.AppUpdateInfo?>(null) }
    var whatsNewEntry by remember { mutableStateOf<com.example.kmrltimetable.data.remote.VersionChangelogEntry?>(null) }

    LaunchedEffect(initialTrackTrainNo) {
        if (!initialTrackTrainNo.isNullOrBlank()) {
            trackingTrainNo = initialTrackTrainNo
            onClearTrackTrainNo()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? ComponentActivity
    val intent = activity?.intent

    // Request notification permission on Android 13+ (API 33+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        android.util.Log.d("MainActivity", "Notification permission granted: $isGranted")
    }

    // Auto-check for updates and request permissions on launch
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // 1. Check if current installed build has unseen What's New changelog
        val currentVersion = com.example.kmrltimetable.data.remote.AppUpdateManager.getCurrentVersionName(context)
        if (!com.example.kmrltimetable.data.remote.AppUpdateManager.hasSeenWhatsNew(context, currentVersion)) {
            whatsNewEntry = com.example.kmrltimetable.data.remote.AppUpdateManager.getLatestVersionEntry()
        }

        // 2. Query GitHub Releases for new updates
        val info = com.example.kmrltimetable.data.remote.AppUpdateManager.checkForUpdate(context)
        if (info != null && info.isUpdateAvailable) {
            detectedUpdateInfo = info
            val fromNotification = intent?.getBooleanExtra("EXTRA_OPEN_UPDATE", false) == true
            if (fromNotification || com.example.kmrltimetable.data.remote.AppUpdateManager.shouldPromptForUpdate(context, info.latestVersion)) {
                updateInfoToShow = info
            }
            // Ensure notification is displayed in notification bar if not already notified
            NotificationHelper.showAppUpdateNotification(context, info)
        } else if (info != null) {
            com.example.kmrltimetable.data.remote.ApkUpdater.clearDownloads(context)
        }
    }

    // ViewModels — created lazily with access to the shared repository/DAO
    val app = context.applicationContext as KMRLApplication
    val adminViewModel: AdminViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return AdminViewModel(app.database.timetableDao()) as T
            }
        }
    )
    val stationViewModel: StationTimingsViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return StationTimingsViewModel(app.repository) as T
            }
        }
    )
    val liveTrainViewModel: LiveTrainTrackingViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return LiveTrainTrackingViewModel(app.repository) as T
            }
        }
    )

    // Search results and train tracking draw their teal app bar behind the status bar; the tabs show the page background there
    val tealStatusBar = searchResultMode || trackingTrainNo != null
    SideEffect {
        activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isDarkMode && !tealStatusBar
                isAppearanceLightNavigationBars = !isDarkMode
            }
        }
    }

    BackHandler(enabled = searchResultMode) {
        searchResultMode = false
    }

    BackHandler(enabled = trackingTrainNo != null) {
        trackingTrainNo = null
    }

    if (searchResultMode) {
        TrainSearchResultsScreen(
            viewModel = viewModel,
            isTomorrow = selectedTab == NavTab.TOMORROW,
            onBack = { searchResultMode = false },
            isDarkMode = isDarkMode,
            onThemeToggle = onThemeToggle
        )
    } else if (trackingTrainNo != null) {
        LiveTrainTrackingScreen(
            viewModel = liveTrainViewModel,
            trainNo = trackingTrainNo!!,
            onBack = { trackingTrainNo = null },
            isDarkMode = isDarkMode,
            onThemeToggle = onThemeToggle
        )
    } else {
        Scaffold(
            modifier = Modifier.systemBarsPadding(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = KmrlTeal,
                        selectedTextColor = KmrlTeal,
                        indicatorColor = KmrlTeal.copy(alpha = 0.14f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavTab.values().filter { it.showInBar }.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title) },
                            colors = navItemColors
                        )
                    }
                    // Hidden Admin tab — visible only after 5 rapid taps on it
                    if (logoTapCount >= 5 || selectedTab == NavTab.ADMIN) {
                        NavigationBarItem(
                            selected = selectedTab == NavTab.ADMIN,
                            onClick = { selectedTab = NavTab.ADMIN },
                            icon = { Icon(NavTab.ADMIN.icon, contentDescription = "Admin") },
                            label = { Text("Admin") },
                            colors = navItemColors
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    // Tapping the screen area 5 times reveals Admin tab
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                logoTapCount++
                            }
                        )
                    }
            ) {
                when (selectedTab) {
                    NavTab.TODAY    -> TodayScreen(
                        viewModel = viewModel,
                        onFindTrainsClick = { searchResultMode = true },
                        onStationTimingSearch = { station ->
                            selectedTab = NavTab.STATION
                            stationViewModel.selectStation(station)
                        },
                        onTrackTrainClick = { trainNo ->
                            trackingTrainNo = trainNo
                        },
                        availableUpdateInfo = detectedUpdateInfo,
                        onViewUpdateChangelog = { info -> updateInfoToShow = info },
                        whatsNewEntry = whatsNewEntry,
                        onDismissWhatsNew = {
                            val curVer = com.example.kmrltimetable.data.remote.AppUpdateManager.getCurrentVersionName(context)
                            com.example.kmrltimetable.data.remote.AppUpdateManager.markWhatsNewSeen(context, curVer)
                            whatsNewEntry = null
                        },
                        onOpenReleases = { showReleasesDialog = true },
                        isDarkMode = isDarkMode,
                        onThemeToggle = onThemeToggle,
                        onMenuClick = { showAboutDialog = true }
                    )
                    NavTab.TOMORROW -> TomorrowScreen(
                        viewModel = viewModel,
                        onFindTrainsClick = { searchResultMode = true },
                        isDarkMode = isDarkMode,
                        onThemeToggle = onThemeToggle,
                        onMenuClick = { showAboutDialog = true }
                    )
                    NavTab.FULL     -> FullTimetableScreen(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        onThemeToggle = onThemeToggle,
                        onMenuClick = { showAboutDialog = true }
                    )
                    NavTab.STATION  -> StationTimingsScreen(
                        viewModel = stationViewModel,
                        isDarkMode = isDarkMode,
                        onThemeToggle = onThemeToggle,
                        onMenuClick = { showAboutDialog = true }
                    )
                    NavTab.ADMIN    -> AdminScreen(
                        viewModel = adminViewModel,
                        isDarkMode = isDarkMode,
                        onThemeToggle = onThemeToggle
                    )
                }
            }
        }
    }

    if (showAboutDialog) {
        AboutAppDialog(
            isDarkMode = isDarkMode,
            onDismiss = { showAboutDialog = false },
            onThemeToggle = onThemeToggle,
            onShowUpdate = { info ->
                updateInfoToShow = info
            }
        )
    }

    if (showReleasesDialog) {
        val curVer = com.example.kmrltimetable.data.remote.AppUpdateManager.getCurrentVersionName(context)
        com.example.kmrltimetable.ui.components.AppReleasesDialog(
            currentVersion = curVer,
            onDismiss = { showReleasesDialog = false },
            onShowUpdate = { info -> updateInfoToShow = info }
        )
    }

    updateInfoToShow?.let { info ->
        com.example.kmrltimetable.ui.components.UpdateAvailableDialog(
            updateInfo = info,
            onDismiss = {
                com.example.kmrltimetable.data.remote.AppUpdateManager.dismissUpdate(context, info.latestVersion)
                updateInfoToShow = null
            }
        )
    }
}

