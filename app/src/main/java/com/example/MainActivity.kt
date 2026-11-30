package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.remote.firebase.configureAppCheck
import com.example.data.remote.firestore.GoogleAuthManager
import com.example.data.remote.firestore.GoogleAuthManager.authStateFlow
import com.example.data.security.ApiSettingsRepository
import com.example.data.security.AssistantPreferences
import com.example.ui.components.ActionConfirmationDialogs
import com.example.ui.components.IncomingCallOverlayDialog
import com.example.ui.components.UiCopy
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ApiSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallAndDeviceScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingStudioScreen
import com.example.ui.screens.CyberSecurityScreen
import com.example.ui.screens.HackerSettingsScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.screens.OrbLiveCallScreen
import com.example.ui.screens.PhotoVisionScreen
import com.example.ui.screens.ProductivityNotesScreen
import com.example.ui.screens.ScreenGuideScreen
import com.example.ui.screens.SmartRoutinesScreen
import com.example.ui.screens.StockMarketScreen
import com.example.ui.screens.TextHelperScreen
import com.example.ui.screens.TradingToolsScreen
import com.example.ui.screens.TruthCheckScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.WorkbenchScreen
import com.example.ui.theme.ChatBubble
import com.example.ui.theme.ChatBubbleOutline
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.Explore
import com.example.ui.theme.NehastyleTheme
import com.example.ui.theme.Psychology
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.HackerLabViewModel
import com.example.ui.viewmodel.ModulesViewModel
import com.example.ui.viewmodel.PlatformViewModel
import com.example.ui.viewmodel.ScreenGuideViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.VerificationViewModel
import com.example.ui.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

sealed class AppRoute(val route: String) {
    data object Orb : AppRoute("orb")
    data object Chat : AppRoute("chat")
    data object Modules : AppRoute("modules")
    data object Memory : AppRoute("memory")
    data object ApiSettings : AppRoute("api_settings")
    data object StockMarket : AppRoute("stock_market")
    data object CyberSecurity : AppRoute("cyber_security")
    data object PhotoVision : AppRoute("photo_vision")
    data object CallAndDevice : AppRoute("call_device")
    data object SmartRoutines : AppRoute("smart_routines")
    data object ProductivityNotes : AppRoute("productivity_notes")
    data object TradingTools : AppRoute("trading_tools")
    data object Workbench : AppRoute("workbench")
    data object ScreenGuide : AppRoute("screen_guide")
    data object HackerSettings : AppRoute("hacker_settings")
    data object TruthCheck : AppRoute("truth_check")
    data object ImageStudio : AppRoute("image_studio")
    data object VideoStudio : AppRoute("video_studio")
    data object CodingStudio : AppRoute("coding_studio")
    data object TextHelper : AppRoute("text_helper")
    data object AdminPanel : AppRoute("admin_panel")
}

private data class TopLevelDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val settingsRepo = remember { ApiSettingsRepository(applicationContext) }
            val appPrefs by settingsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = AssistantPreferences())
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            NehastyleTheme(themeMode = appPrefs.themeMode) {
                val activeUser = currentUser
                if (activeUser == null) {
                    val authVm: AuthViewModel = viewModel()
                    AuthScreen(authViewModel = authVm)
                } else {
                    key(activeUser.uid) {
                        NehastyleAppRoot(currentUser = activeUser)
                    }
                }
            }
        }
    }
}

@Composable
fun NehastyleAppRoot(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val coroutineScope = rememberCoroutineScope()
    val navController = rememberNavController()
    val activityStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val assistantVm: AssistantViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
    val platformVm: PlatformViewModel = viewModel(
        key = "platform_${currentUser.uid}",
        factory = PlatformViewModel.Factory(application, currentUser)
    )

    val pendingAction by assistantVm.pendingAction.collectAsStateWithLifecycle()
    val incomingCall by assistantVm.activeIncomingCall.collectAsStateWithLifecycle()
    val prefs by assistantVm.preferences.collectAsStateWithLifecycle()
    val userProfile by platformVm.userProfile.collectAsStateWithLifecycle()
    val isAdmin = remember(userProfile, currentUser.email, currentUser.isEmailVerified) {
        platformVm.isCurrentUserAdmin()
    }
    val uiCopy = UiCopy.forLanguage(prefs.primaryLanguage)

    val handleSignOut: () -> Unit = remember(context, coroutineScope) {
        {
            GoogleAuthManager.signOut(
                credentialManager = CredentialManager.create(context),
                scope = coroutineScope
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topLevelItems = listOf(
        TopLevelDestination(AppRoute.Orb, uiCopy.navHome, Icons.Filled.Home, Icons.Filled.Home, "nav_home"),
        TopLevelDestination(AppRoute.Chat, uiCopy.navChat, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
        TopLevelDestination(AppRoute.Modules, uiCopy.navTools, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_tools"),
        TopLevelDestination(AppRoute.Memory, uiCopy.navMemory, Icons.Filled.Psychology, Icons.Outlined.Psychology, "nav_memory"),
        TopLevelDestination(AppRoute.ApiSettings, uiCopy.navSettings, Icons.Filled.Settings, Icons.Filled.Settings, "nav_settings")
    )

    val navigateToTab: (AppRoute) -> Unit = remember(navController) {
        { target ->
            navController.navigate(target.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val topLevelRoutes = remember(topLevelItems) { topLevelItems.map { it.route.route }.toSet() }
    val showTopLevelNav = currentRoute in topLevelRoutes
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_wallpaper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .testTag("app_wallpaper_image")
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !isWideScreen) {
                    Column(
                        modifier = Modifier
                            .background(CosmicDeepNavy.copy(alpha = 0.96f))
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.7f))
                        NavigationBar(
                            containerColor = Color.Transparent
                        ) {
                            topLevelItems.forEach { item ->
                                val selected = currentRoute == item.route.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    alwaysShowLabel = true,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RosePrimary,
                                        selectedTextColor = CoralAccent,
                                        indicatorColor = RosePrimary.copy(alpha = 0.18f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && isWideScreen) {
                    NavigationRail(containerColor = CosmicDeepNavy.copy(alpha = 0.96f)) {
                        topLevelItems.forEach { item ->
                            val selected = currentRoute == item.route.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = if (selected) RosePrimary else TextSecondary
                                    )
                                },
                                label = { Text(item.label, color = if (selected) CoralAccent else TextPrimary) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Orb.route
                    ) {
                        composable(AppRoute.Orb.route) {
                            OrbLiveCallScreen(
                                viewModel = assistantVm
                            )
                        }
                        composable(AppRoute.Chat.route) {
                            ChatScreen(
                                viewModel = assistantVm,
                                onOpenApiSettings = { navigateToTab(AppRoute.ApiSettings) },
                                onOpenVisionLab = { navController.navigate(AppRoute.PhotoVision.route) },
                                onOpenStockMarket = { navController.navigate(AppRoute.StockMarket.route) },
                                onOpenDailyAssistant = { navController.navigate(AppRoute.ProductivityNotes.route) },
                                onOpenPhoneHelper = { navController.navigate(AppRoute.CallAndDevice.route) },
                                onOpenScreenGuide = { navController.navigate(AppRoute.ScreenGuide.route) },
                                onOpenHackerSettings = { navController.navigate(AppRoute.HackerSettings.route) },
                                onOpenTruthCheck = { navController.navigate(AppRoute.TruthCheck.route) }
                            )
                        }
                        composable(AppRoute.Modules.route) {
                            ModulesHubScreen(
                                onOpenStockMarket = { navController.navigate(AppRoute.StockMarket.route) },
                                onOpenCyberSecurity = { navController.navigate(AppRoute.CyberSecurity.route) },
                                onOpenPhotoVision = { navController.navigate(AppRoute.PhotoVision.route) },
                                onOpenCallAndDevice = { navController.navigate(AppRoute.CallAndDevice.route) },
                                onOpenSmartRoutines = { navController.navigate(AppRoute.SmartRoutines.route) },
                                onOpenProductivityNotes = { navController.navigate(AppRoute.ProductivityNotes.route) },
                                onOpenTradingTools = { navController.navigate(AppRoute.TradingTools.route) },
                                onOpenWorkbench = { navController.navigate(AppRoute.Workbench.route) },
                                onOpenApiSettings = { navigateToTab(AppRoute.ApiSettings) },
                                onOpenScreenGuide = { navController.navigate(AppRoute.ScreenGuide.route) },
                                onOpenHackerSettings = { navController.navigate(AppRoute.HackerSettings.route) },
                                onOpenTruthCheck = { navController.navigate(AppRoute.TruthCheck.route) },
                                onOpenImageStudio = { navController.navigate(AppRoute.ImageStudio.route) },
                                onOpenVideoStudio = { navController.navigate(AppRoute.VideoStudio.route) },
                                onOpenCodingStudio = { navController.navigate(AppRoute.CodingStudio.route) },
                                onOpenTextHelper = { navController.navigate(AppRoute.TextHelper.route) },
                                onOpenAdminPanel = { navController.navigate(AppRoute.AdminPanel.route) },
                                isAdmin = isAdmin
                            )
                        }
                        composable(AppRoute.Memory.route) {
                            MemoryScreen(
                                viewModel = assistantVm,
                                onOpenApiSettings = { navigateToTab(AppRoute.ApiSettings) },
                                platformVm = platformVm
                            )
                        }
                        composable(AppRoute.ApiSettings.route) {
                            val settingsVm: SettingsViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            ApiSettingsScreen(
                                viewModel = settingsVm,
                                showBackButton = false,
                                onBack = { navigateToTab(AppRoute.Orb) },
                                onOpenHackerPage = { navController.navigate(AppRoute.HackerSettings.route) },
                                onOpenScreenGuide = { navController.navigate(AppRoute.ScreenGuide.route) },
                                platformVm = platformVm,
                                onOpenAdminPanel = { navController.navigate(AppRoute.AdminPanel.route) },
                                onOpenTextHelper = { navController.navigate(AppRoute.TextHelper.route) },
                                onSignOut = handleSignOut
                            )
                        }
                        composable(AppRoute.StockMarket.route) {
                            val modulesVm: ModulesViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            StockMarketScreen(
                                viewModel = modulesVm,
                                onBack = { navController.popBackStack() },
                                onOpenTradingTools = { navController.navigate(AppRoute.TradingTools.route) }
                            )
                        }
                        composable(AppRoute.CyberSecurity.route) {
                            val modulesVm: ModulesViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            CyberSecurityScreen(
                                viewModel = modulesVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.PhotoVision.route) {
                            val modulesVm: ModulesViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            PhotoVisionScreen(
                                viewModel = modulesVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.CallAndDevice.route) {
                            CallAndDeviceScreen(
                                viewModel = assistantVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.SmartRoutines.route) {
                            val workspaceVm: WorkspaceViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            SmartRoutinesScreen(
                                viewModel = workspaceVm,
                                onBack = { navController.popBackStack() },
                                platformVm = platformVm
                            )
                        }
                        composable(AppRoute.ProductivityNotes.route) {
                            val workspaceVm: WorkspaceViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            ProductivityNotesScreen(
                                viewModel = workspaceVm,
                                onBack = { navController.popBackStack() },
                                platformVm = platformVm
                            )
                        }
                        composable(AppRoute.TradingTools.route) {
                            val workspaceVm: WorkspaceViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            TradingToolsScreen(
                                viewModel = workspaceVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.Workbench.route) {
                            val workspaceVm: WorkspaceViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            WorkbenchScreen(
                                viewModel = workspaceVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.ScreenGuide.route) {
                            val screenGuideVm: ScreenGuideViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            ScreenGuideScreen(
                                viewModel = screenGuideVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.HackerSettings.route) {
                            val hackerVm: HackerLabViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            HackerSettingsScreen(
                                viewModel = hackerVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.TruthCheck.route) {
                            val verificationVm: VerificationViewModel = viewModel(viewModelStoreOwner = activityStoreOwner)
                            TruthCheckScreen(
                                viewModel = verificationVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.ImageStudio.route) {
                            ImageStudioScreen(
                                platformVm = platformVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.VideoStudio.route) {
                            VideoStudioScreen(
                                platformVm = platformVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.CodingStudio.route) {
                            CodingStudioScreen(
                                platformVm = platformVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.TextHelper.route) {
                            TextHelperScreen(
                                platformVm = platformVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoute.AdminPanel.route) {
                            AdminDashboardScreen(
                                platformVm = platformVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    ActionConfirmationDialogs(
        pendingAction = pendingAction,
        onSelectWhatsAppContact = assistantVm::selectWhatsAppContact,
        onUpdateWhatsAppMessage = assistantVm::updateWhatsAppMessage,
        onConfirmWhatsApp = assistantVm::confirmWhatsAppSend,
        onSelectPhoneContact = assistantVm::selectPhoneContact,
        onConfirmCall = assistantVm::confirmPhoneCall,
        onRefreshContacts = assistantVm::refreshContactsForPendingAction,
        onDismiss = assistantVm::dismissPendingAction
    )

    IncomingCallOverlayDialog(
        callEvent = incomingCall,
        onAnswer = assistantVm::answerIncomingCall,
        onDecline = assistantVm::declineIncomingCall
    )
}
