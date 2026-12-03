package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.example.data.repository.AppOwnerSecurity
import com.example.ui.components.CustomInstructionsDialog
import com.example.ui.components.EmailAuthDialog
import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.components.NuviaSideMenu
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.chat.ChatScreen
import com.example.ui.screens.explore.ExploreToolsScreen
import com.example.ui.screens.history.HistoryScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.memory.MemoryScreen
import com.example.ui.screens.opening.WarmOpeningScreen
import com.example.ui.screens.premium.UpgradeScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.projects.SavedProjectsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.studio.NuviaAiStudioScreen
import com.example.ui.screens.video.VideoStudioScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NuviaBackground
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioSubTab
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.util.configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                NuviaAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun NuviaAppRoot(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val conversations by viewModel.conversationList.collectAsState()
    val activeConversationId by viewModel.activeConversationId.collectAsState()
    val showAdmin by viewModel.showAdminScreen.collectAsState()
    val showUpgrade by viewModel.showUpgradeScreen.collectAsState()
    val showMemory by viewModel.showMemoryScreen.collectAsState()
    val showOpening by viewModel.showOpeningExperience.collectAsState()
    val showEmailAuth by viewModel.showEmailAuthDialog.collectAsState()
    val showCustomInstructions by viewModel.showCustomInstructionsDialog.collectAsState()
    val showGlobalLanguagePicker by viewModel.showLanguageDialog.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val customInstructions by viewModel.customInstructions.collectAsState()
    val responseSpeedMode by viewModel.responseSpeedMode.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val openMenu: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showAdmin && !showUpgrade && !showMemory && !showOpening,
        drawerContent = {
            NuviaSideMenu(
                currentTab = currentTab,
                user = currentUser,
                conversations = conversations,
                activeConversationId = activeConversationId,
                onNewChatClick = { viewModel.createNewChat(navigateToHome = true) },
                onAiStudioClick = { viewModel.openAiStudio(StudioSubTab.CREATE_IMAGE) },
                onHistoryClick = { viewModel.setNavTab(AppNavTab.HISTORY) },
                onSavedProjectsClick = { viewModel.setNavTab(AppNavTab.SAVED_PROJECTS) },
                onSettingsClick = { viewModel.setNavTab(AppNavTab.SETTINGS) },
                onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) },
                onSelectConversation = { convId -> viewModel.selectConversation(convId) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = NuviaBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NuviaBackground)
                        .padding(innerPadding)
                ) {
                    when {
                        showAdmin && (currentUser?.isAdmin == true || AppOwnerSecurity.isAuthorizedOwner(currentUser?.email)) -> {
                            AdminDashboardScreen(viewModel = viewModel)
                        }
                        showUpgrade -> {
                            UpgradeScreen(viewModel = viewModel)
                        }
                        showMemory -> {
                            MemoryScreen(viewModel = viewModel)
                        }
                        else -> {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
                                label = "tab_transition"
                            ) { targetTab ->
                                when (targetTab) {
                                    AppNavTab.HOME -> HomeScreen(
                                        viewModel = viewModel,
                                        onOpenMenu = openMenu
                                    )
                                    AppNavTab.CHAT -> ChatScreen(
                                        viewModel = viewModel,
                                        onOpenMenu = openMenu
                                    )
                                    AppNavTab.HISTORY -> HistoryScreen(
                                        viewModel = viewModel,
                                        onOpenMenu = openMenu
                                    )
                                    AppNavTab.SAVED_PROJECTS -> SavedProjectsScreen(
                                        viewModel = viewModel,
                                        onOpenMenu = openMenu
                                    )
                                    AppNavTab.EXPLORE -> ExploreToolsScreen(viewModel = viewModel)
                                    AppNavTab.AI_STUDIO -> NuviaAiStudioScreen(viewModel = viewModel)
                                    AppNavTab.VIDEO_STUDIO -> VideoStudioScreen(viewModel = viewModel)
                                    AppNavTab.PROFILE -> ProfileScreen(viewModel = viewModel)
                                    AppNavTab.SETTINGS -> SettingsScreen(
                                        viewModel = viewModel,
                                        onOpenMenu = openMenu
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Peaceful Warm Opening Overlay
            AnimatedVisibility(
                visible = showOpening,
                enter = fadeIn(tween(400)),
                exit = fadeOut(tween(500))
            ) {
                WarmOpeningScreen(viewModel = viewModel)
            }

            // Email Authentication Dialog (Supports Google & Any Email)
            EmailAuthDialog(
                isOpen = showEmailAuth,
                currentEmail = currentUser?.email,
                onDismiss = { viewModel.closeEmailAuthDialog() },
                onLogin = { email, name, code ->
                    viewModel.loginOrSignUp(email, name, code)
                },
                onGoogleSuccess = { email, displayName, photoUrl, firebaseUid ->
                    viewModel.handleGoogleSignInSuccess(email, displayName, photoUrl, firebaseUid)
                },
                onGoogleError = { errorMsg ->
                    viewModel.setToastMessage(errorMsg)
                }
            )

            if (showCustomInstructions) {
                CustomInstructionsDialog(
                    currentInstructions = customInstructions,
                    currentSpeedMode = responseSpeedMode,
                    onSave = { instructions, speedMode ->
                        viewModel.saveCustomPreferences(instructions, speedMode)
                    },
                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                    onDismiss = { viewModel.closeCustomInstructionsDialog() }
                )
            }

            if (showGlobalLanguagePicker) {
                LanguageSelectorDialog(
                    currentLanguageCode = selectedLanguage.code,
                    onLanguageSelected = { lang -> viewModel.selectLanguage(lang) },
                    onDismiss = { viewModel.closeLanguagePicker() }
                )
            }
        }
    }
}
