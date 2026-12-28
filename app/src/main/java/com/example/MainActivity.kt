package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.LezonLogoMark
import com.example.ui.components.LezonPublishUploadOverlay
import com.example.ui.components.LezonSplashScreen
import com.example.ui.components.LezonToastOverlay
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthModalScreen
import com.example.ui.screens.CreateVideoScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.theme.LezonTheme
import com.example.ui.viewmodel.LezonViewModel
import com.example.util.LezonShareHelper
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object FeedRoute

@Serializable
object NotificationsRoute

@Serializable
object DiscoverRoute

@Serializable
object CreateRoute

@Serializable
object MessagesRoute

@Serializable
object ProfileRoute

@Serializable
object UserProfileRoute

@Serializable
object AdminRoute

@Serializable
object SettingsRoute

@Serializable
object ActivityRoute

@Serializable
object RankingRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LezonTheme {
                LezonApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun LezonApp(
    viewModel: LezonViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity
    val widthSizeClass = if (activity != null) {
        calculateWindowSizeClass(activity).widthSizeClass
    } else {
        WindowWidthSizeClass.Compact
    }
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    // Abertura rápida: splash por no mínimo ~450ms (para não piscar) e no
    // máximo ~1,2s. Se isReady demorar além do teto, sai da splash mesmo
    // assim — para entrar ou para o feed, conforme a autenticação já
    // conhecida — em vez de travar esperando a rede.
    var minSplashElapsed by rememberSaveable { mutableStateOf(false) }
    var splashTimedOut by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(450)
        minSplashElapsed = true
        delay(750)
        splashTimedOut = true
    }

    val rootStage = when {
        !minSplashElapsed -> 0
        !uiState.isReady && !splashTimedOut -> 0
        !uiState.isAuthenticated -> 1
        else -> 2
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LezonBg)
    ) {
        AnimatedContent(
            targetState = rootStage,
            transitionSpec = {
                (fadeIn(tween(320)) + scaleIn(initialScale = 0.985f, animationSpec = tween(320))) togetherWith
                    fadeOut(tween(240))
            },
            label = "root_stage_transition",
            modifier = Modifier.fillMaxSize()
        ) { stage ->
            when (stage) {
                0 -> {
                    LezonSplashScreen(modifier = Modifier.fillMaxSize())
                }
                1 -> {
                    AuthModalScreen(
                        isSupabaseConfigured = uiState.isSupabaseConfigured,
                        isAuthLoading = uiState.isAuthLoading,
                        onLogin = viewModel::login,
                        onRegister = viewModel::register,
                        onCheckUsername = viewModel::checkUsername,
                        onRecoverPassword = viewModel::recoverPassword
                    )
                }
                else -> {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination

            fun navigateTopLevel(route: Any) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            fun tryOpenAdmin() {
                if (uiState.currentUser?.role == "admin") {
                    navController.navigate(AdminRoute) {
                        launchSingleTop = true
                    }
                } else {
                    viewModel.showToast("O painel é só para o administrador da LEZON.")
                }
            }

            fun openSettings() {
                navController.navigate(SettingsRoute) {
                    launchSingleTop = true
                }
            }

            var viewedUserId by rememberSaveable { mutableStateOf("") }
            val isHomeRoute = currentDestination?.hasRoute<HomeRoute>() == true
            val isFeedRoute = currentDestination?.hasRoute<FeedRoute>() == true
            val isDiscoverRoute = currentDestination?.hasRoute<DiscoverRoute>() == true
            val isCreateRoute = currentDestination?.hasRoute<CreateRoute>() == true
            val isMessagesRoute = currentDestination?.hasRoute<MessagesRoute>() == true
            val isProfileRoute = currentDestination?.hasRoute<ProfileRoute>() == true
            val isActivityRoute = currentDestination?.hasRoute<ActivityRoute>() == true

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && !isCreateRoute) {
                    LezonNavigationRail(
                        isHome = isHomeRoute,
                        isDiscover = isDiscoverRoute,
                        isCreate = isCreateRoute,
                        isReels = isFeedRoute,
                        isActivity = isActivityRoute,
                        isProfile = isProfileRoute,
                        unreadCount = uiState.visibleUnreadMessagesCount,
                        onHome = { navigateTopLevel(HomeRoute) },
                        onDiscover = { navigateTopLevel(DiscoverRoute) },
                        onCreate = { navigateTopLevel(CreateRoute) },
                        onReels = { navigateTopLevel(FeedRoute) },
                        onActivity = { navigateTopLevel(ActivityRoute) },
                        onProfile = { navigateTopLevel(ProfileRoute) }
                    )
                }

                Scaffold(
                    containerColor = LezonBg,
                    bottomBar = {
                        if (!useRail && !isCreateRoute) {
                            LezonBottomBar(
                                isHome = isHomeRoute,
                                isDiscover = isDiscoverRoute,
                                isReels = isFeedRoute,
                                isActivity = isActivityRoute,
                                isProfile = isProfileRoute,
                                unreadCount = uiState.visibleUnreadMessagesCount,
                                onHome = { navigateTopLevel(HomeRoute) },
                                onDiscover = { navigateTopLevel(DiscoverRoute) },
                                onCreate = { navigateTopLevel(CreateRoute) },
                                onReels = { navigateTopLevel(FeedRoute) },
                                onActivity = { navigateTopLevel(ActivityRoute) },
                                onProfile = { navigateTopLevel(ProfileRoute) }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = {
                            val enteringDetail =
                                targetState.destination.hasRoute<SettingsRoute>() ||
                                    targetState.destination.hasRoute<AdminRoute>()
                            if (enteringDetail) {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(260)
                                ) + fadeIn(tween(220))
                            } else {
                                fadeIn(tween(210))
                            }
                        },
                        exitTransition = {
                            val enteringDetail =
                                targetState.destination.hasRoute<SettingsRoute>() ||
                                    targetState.destination.hasRoute<AdminRoute>()
                            if (enteringDetail) {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(260),
                                    targetOffset = { it / 4 }
                                ) + fadeOut(tween(200))
                            } else {
                                fadeOut(tween(180))
                            }
                        },
                        popEnterTransition = {
                            val poppingDetail =
                                initialState.destination.hasRoute<SettingsRoute>() ||
                                    initialState.destination.hasRoute<AdminRoute>()
                            if (poppingDetail) {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(260),
                                    initialOffset = { it / 4 }
                                ) + fadeIn(tween(220))
                            } else {
                                fadeIn(tween(210))
                            }
                        },
                        popExitTransition = {
                            val poppingDetail =
                                initialState.destination.hasRoute<SettingsRoute>() ||
                                    initialState.destination.hasRoute<AdminRoute>()
                            if (poppingDetail) {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(260)
                                ) + fadeOut(tween(200))
                            } else {
                                fadeOut(tween(180))
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        composable<HomeRoute> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HomeFeedScreen(
                                    uiState = uiState,
                                    onOpenReels = { videoId ->
                                        viewModel.jumpToVideo(videoId)
                                        navigateTopLevel(FeedRoute)
                                    },
                                    onOpenProfile = { userId ->
                                        if (userId == uiState.currentUserId) navigateTopLevel(ProfileRoute)
                                        else {
                                            viewedUserId = userId
                                            navController.navigate(UserProfileRoute) { launchSingleTop = true }
                                        }
                                    },
                                    onToggleLike = viewModel::toggleLike,
                                    onOpenComments = { videoId ->
                                        viewModel.jumpToVideo(videoId)
                                        viewModel.openComments(videoId)
                                        navigateTopLevel(FeedRoute)
                                    },
                                    onToggleSave = viewModel::toggleSave,
                                    onShareVideo = { video, author ->
                                        LezonShareHelper.shareText(
                                            context = context,
                                            subject = "LEZON @${author.username}",
                                            text = LezonShareHelper.buildVideoShareText(video, author),
                                            chooserTitle = "Compartilhar publicação na LEZON"
                                        )
                                        viewModel.onVideoShared(video.id)
                                    },
                                    onRefresh = viewModel::refreshData
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .statusBarsPadding()
                                        .padding(top = 8.dp, end = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .clickable { navController.navigate(RankingRoute) { launchSingleTop = true } }
                                            .testTag("home_ranking_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.EmojiEvents, "Ranking", tint = LezonLime)
                                    }
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .clickable { navController.navigate(NotificationsRoute) { launchSingleTop = true } }
                                            .testTag("home_notifications_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Notifications, "Notificações", tint = Color.White)
                                    }
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .clickable { navigateTopLevel(MessagesRoute) }
                                            .testTag("home_direct_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.visibleUnreadMessagesCount > 0) {
                                            BadgedBox(badge = { Badge(containerColor = LezonPink) { Text(uiState.visibleUnreadMessagesCount.toString()) } }) {
                                                Icon(Icons.Outlined.MailOutline, "Mensagens", tint = Color.White)
                                            }
                                        } else {
                                            Icon(Icons.Outlined.MailOutline, "Mensagens", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                        composable<NotificationsRoute> {
                            NotificationsScreen(
                                uiState = uiState,
                                onOpenVideo = { videoId ->
                                    viewModel.jumpToVideo(videoId)
                                    navigateTopLevel(FeedRoute)
                                },
                                onOpenMessages = { navigateTopLevel(MessagesRoute) },
                                onOpenAdmin = ::tryOpenAdmin,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<FeedRoute> {
                            FeedScreen(
                                uiState = uiState,
                                isFeedRouteActive = isFeedRoute,
                                onSelectFeedTab = viewModel::setFeedTab,
                                onOpenSettings = ::openSettings,
                                onOpenDiscover = { navigateTopLevel(DiscoverRoute) },
                                onOpenCreate = { navigateTopLevel(CreateRoute) },
                                onRefresh = viewModel::refreshData,
                                onToggleLike = viewModel::toggleLike,
                                onToggleSave = viewModel::toggleSave,
                                onVideoShared = viewModel::onVideoShared,
                                onToggleFollow = viewModel::toggleFollow,
                                onOpenComments = viewModel::openComments,
                                onCloseComments = viewModel::closeComments,
                                onAddComment = viewModel::addComment,
                                onOpenReport = viewModel::openReport,
                                onCloseReport = viewModel::closeReport,
                                onSubmitReport = viewModel::submitReport,
                                onOpenUpdateLink = viewModel::openUpdateDownload,
                                onDismissOptionalUpdate = viewModel::dismissOptionalUpdate,
                                onConsumeJumpToVideo = viewModel::consumeJumpToVideo
                            )
                        }
                        composable<DiscoverRoute> {
                            DiscoverScreen(
                                uiState = uiState,
                                onSearchQueryChanged = viewModel::updateSearchQuery,
                                onToggleFollow = viewModel::toggleFollow,
                                onJumpToVideo = { videoId ->
                                    viewModel.jumpToVideo(videoId)
                                    navigateTopLevel(FeedRoute)
                                }
                            )
                        }
                        composable<CreateRoute> {
                            CreateVideoScreen(
                                draft = uiState.createDraft,
                                isR2SignerConfigured = uiState.isR2SignerConfigured,
                                isRouteActive = isCreateRoute,
                                viewModel = viewModel,
                                onPublished = {
                                    navigateTopLevel(FeedRoute)
                                },
                                onClose = { navigateTopLevel(FeedRoute) }
                            )
                        }
                        composable<MessagesRoute> {
                            MessagesScreen(
                                uiState = uiState,
                                onOpenChat = viewModel::openChatWithUser,
                                onCloseChat = viewModel::closeChat,
                                onSendMessage = viewModel::sendChatMessage,
                                onRefresh = viewModel::refreshData
                            )
                        }
                        composable<ProfileRoute> {
                            ProfileScreen(
                                uiState = uiState,
                                onSelectTab = viewModel::setProfileTab,
                                onOpenEditProfile = viewModel::openEditProfile,
                                onCloseEditProfile = viewModel::closeEditProfile,
                                onSaveProfile = viewModel::saveProfile,
                                onOpenSettings = ::openSettings,
                                onOpenAdmin = ::tryOpenAdmin,
                                onLogout = viewModel::logout,
                                onJumpToVideo = { videoId ->
                                    viewModel.jumpToVideo(videoId)
                                    navigateTopLevel(FeedRoute)
                                }
                            )
                        }
                        composable<UserProfileRoute> {
                            UserProfileScreen(
                                uiState = uiState,
                                userId = viewedUserId,
                                onBack = { navController.popBackStack() },
                                onToggleFollow = viewModel::toggleFollow,
                                onOpenMessage = { userId ->
                                    viewModel.openChatWithUser(userId)
                                    navigateTopLevel(MessagesRoute)
                                },
                                onShareProfile = {
                                    val viewed = uiState.userById(viewedUserId)
                                    LezonShareHelper.shareText(
                                        context = context,
                                        subject = "LEZON @${viewed.username}",
                                        text = LezonShareHelper.buildProfileShareText(viewed),
                                        chooserTitle = "Compartilhar perfil na LEZON"
                                    )
                                },
                                onJumpToVideo = { videoId ->
                                    viewModel.jumpToVideo(videoId)
                                    navigateTopLevel(FeedRoute)
                                }
                            )
                        }
                        composable<ActivityRoute> {
                            ActivityScreen(
                                onOpenRanking = {
                                    navController.navigate(RankingRoute) { launchSingleTop = true }
                                }
                            )
                        }
                        composable<RankingRoute> {
                            RankingScreen(
                                uiState = uiState,
                                onOpenActivity = { navigateTopLevel(ActivityRoute) },
                                onOpenProfile = { userId ->
                                    if (userId == uiState.currentUserId) navigateTopLevel(ProfileRoute)
                                    else {
                                        viewedUserId = userId
                                        navController.navigate(UserProfileRoute) { launchSingleTop = true }
                                    }
                                }
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onOpenEditProfile = {
                                    viewModel.openEditProfile()
                                    navigateTopLevel(ProfileRoute)
                                },
                                onRecoverPassword = viewModel::recoverPassword,
                                onRefreshStorageStats = viewModel::refreshStorageStats,
                                onClearAppCache = viewModel::clearAppCache,
                                onSelectOfflineQuantity = viewModel::setOfflineTargetCount,
                                onToggleAutoWifi = viewModel::setAutoDownloadOnWifi,
                                onDownloadOfflineNow = viewModel::downloadOfflineVideosNow,
                                onClearOfflineVideos = viewModel::clearOfflineVideos,
                                onSetDefaultVisibility = viewModel::setDefaultVideoVisibility,
                                onSetNotifyUnreadMessages = viewModel::setNotifyUnreadMessages,
                                onSetNotifyAppUpdates = viewModel::setNotifyAppUpdates,
                                onCheckUpdates = viewModel::checkForUpdatesManually,
                                onOpenAdmin = ::tryOpenAdmin,
                                onLogout = viewModel::logout,
                                onShowMessage = viewModel::showToast
                            )
                        }
                        composable<AdminRoute> {
                            AdminScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onResolveReportKeepVideo = viewModel::resolveReportKeepVideo,
                                onRemoveReportedVideo = viewModel::removeReportedVideo,
                                onToggleBlockUser = viewModel::toggleBlockUser,
                                onToggleVerifyUser = viewModel::toggleVerifyUser,
                                onRemoveVideo = viewModel::removeVideo,
                                onDownloadAndShareApk = viewModel::downloadAndShareApkFile,
                                onShowMessage = viewModel::showToast
                            )
                        }
                    }
                }
            }
                }
            }
        }

        // Publicação em segundo plano: janelinha flutuante no canto superior
        // direito, abaixo da barra de status e das abas Seguindo/Para você,
        // sobre qualquer tela logada, sem bloquear a navegação.
        val publishUpload = if (rootStage == 2) uiState.publishUpload else null
        // Guarda o último estado para a janelinha sair com animação, sem sumir de repente.
        var lastPublishUpload by remember { mutableStateOf(publishUpload) }
        LaunchedEffect(publishUpload) {
            if (publishUpload != null) lastPublishUpload = publishUpload
        }
        AnimatedVisibility(
            visible = publishUpload != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 3 },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 56.dp, end = 12.dp)
        ) {
            val upload = publishUpload ?: lastPublishUpload
            if (upload != null) {
                LezonPublishUploadOverlay(
                    progress = upload.progress,
                    stage = upload.stage,
                    thumbnailUri = upload.thumbnailUri,
                    errorMessage = upload.errorMessage,
                    isSuccess = upload.isSuccess,
                    onRetry = viewModel::retryPublishUpload,
                    onDismiss = viewModel::dismissPublishUpload
                )
            }
        }

        val mandatoryUpdate = uiState.visibleUpdateNotice?.takeIf { it.obrigatoria }
        if (mandatoryUpdate != null) {
            BackHandler(enabled = true) {}
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = LezonPanel,
                    border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.55f)),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mandatory_update_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LezonLogoMark(modifier = Modifier.size(72.dp))
                        Text(
                            text = "Atualização obrigatória",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        if (mandatoryUpdate.versaoNome.isNotBlank()) {
                            Text(
                                text = "Nova versão ${mandatoryUpdate.versaoNome}",
                                color = LezonLime,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (mandatoryUpdate.mensagem.isNotBlank()) {
                            Text(
                                text = mandatoryUpdate.mensagem,
                                color = LezonMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { viewModel.openUpdateDownload(mandatoryUpdate.linkDownload) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LezonLime,
                                contentColor = LezonDarkText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("mandatory_update_now_button")
                        ) {
                            Text("Atualizar agora", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        LezonToastOverlay(
            message = uiState.toastMessage,
            onDismiss = viewModel::dismissToast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        )
    }
}

@Composable
private fun LezonBottomBar(
    isHome: Boolean,
    isDiscover: Boolean,
    isReels: Boolean,
    isActivity: Boolean,
    isProfile: Boolean,
    unreadCount: Int,
    onHome: () -> Unit,
    onDiscover: () -> Unit,
    onCreate: () -> Unit,
    onReels: () -> Unit,
    onActivity: () -> Unit,
    onProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xF50D110E))
    ) {
        HorizontalDivider(color = LezonLine)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(
                label = "Início",
                icon = if (isHome) Icons.Rounded.Home else Icons.Outlined.Home,
                selected = isHome,
                onClick = onHome,
                testTag = "nav_feed",
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Explorar",
                icon = if (isDiscover) Icons.Rounded.Explore else Icons.Outlined.Explore,
                selected = isDiscover,
                onClick = onDiscover,
                testTag = "nav_discover",
                modifier = Modifier.weight(1f)
            )

            // Signature LEZON Create button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(38.dp)
                        .offset(x = (-3).dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(LezonPurple)
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.horizontalGradient(
                                0.0f to LezonLime,
                                0.72f to LezonLime,
                                0.72f to LezonPurple,
                                1.0f to LezonPurple
                            )
                        )
                        .clickable(onClick = onCreate)
                        .testTag("nav_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Criar vídeo",
                        tint = LezonDarkText,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            BottomNavItem(
                label = "Reels",
                icon = if (isReels) Icons.Rounded.SmartDisplay else Icons.Outlined.SmartDisplay,
                selected = isReels,
                onClick = onReels,
                testTag = "nav_reels",
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Atividade",
                icon = if (isActivity) Icons.Rounded.DirectionsRun else Icons.Outlined.DirectionsRun,
                selected = isActivity,
                onClick = onActivity,
                testTag = "nav_activity",
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Perfil",
                icon = if (isProfile) Icons.Rounded.Person else Icons.Outlined.PersonOutline,
                selected = isProfile,
                onClick = onProfile,
                testTag = "nav_profile",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (badgeCount > 0) {
            BadgedBox(
                badge = {
                    Badge(containerColor = LezonPink, contentColor = Color.White) {
                        Text(badgeCount.toString(), fontSize = 10.sp)
                    }
                }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else LezonMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else LezonMuted,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) Color.White else LezonMuted,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun LezonNavigationRail(
    isHome: Boolean,
    isDiscover: Boolean,
    isCreate: Boolean,
    isReels: Boolean,
    isActivity: Boolean,
    isProfile: Boolean,
    unreadCount: Int,
    onHome: () -> Unit,
    onDiscover: () -> Unit,
    onCreate: () -> Unit,
    onReels: () -> Unit,
    onActivity: () -> Unit,
    onProfile: () -> Unit
) {
    NavigationRail(
        containerColor = LezonBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = LezonDarkText,
            selectedTextColor = Color.White,
            indicatorColor = LezonLime,
            unselectedIconColor = LezonMuted,
            unselectedTextColor = LezonMuted
        )
        Spacer(modifier = Modifier.height(12.dp))
        NavigationRailItem(
            selected = isHome,
            onClick = onHome,
            icon = { Icon(if (isHome) Icons.Rounded.Home else Icons.Outlined.Home, "Início") },
            label = { Text("Início") },
            colors = railColors
        )
        NavigationRailItem(
            selected = isDiscover,
            onClick = onDiscover,
            icon = { Icon(if (isDiscover) Icons.Rounded.Explore else Icons.Outlined.Explore, "Descobrir") },
            label = { Text("Explorar") },
            colors = railColors
        )
        NavigationRailItem(
            selected = isCreate,
            onClick = onCreate,
            icon = { Icon(Icons.Rounded.Add, "Criar vídeo") },
            label = { Text("Criar") },
            colors = railColors
        )
        NavigationRailItem(
            selected = isReels,
            onClick = onReels,
            icon = { Icon(if (isReels) Icons.Rounded.SmartDisplay else Icons.Outlined.SmartDisplay, "Reels") },
            label = { Text("Reels") },
            colors = railColors
        )
        NavigationRailItem(
            selected = isActivity,
            onClick = onActivity,
            icon = { Icon(if (isActivity) Icons.Rounded.DirectionsRun else Icons.Outlined.DirectionsRun, "Atividade") },
            label = { Text("Atividade") },
            colors = railColors
        )
        NavigationRailItem(
            selected = isProfile,
            onClick = onProfile,
            icon = { Icon(if (isProfile) Icons.Rounded.Person else Icons.Outlined.PersonOutline, "Perfil") },
            label = { Text("Perfil") },
            colors = railColors
        )
    }
}
