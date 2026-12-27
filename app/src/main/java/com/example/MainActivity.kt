package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.BrandPrefs
import com.example.engine.UsageQuotaManager
import com.example.engine.configureAppCheck
import com.example.model.AppExperienceMode
import com.example.model.CoverMode
import com.example.model.EditorTool
import com.example.model.StudioTab
import com.example.model.VideoCoverStyle
import com.example.ui.AdDirectorScreen
import com.example.ui.AvatarStudioScreen
import com.example.ui.PhotoEditorScreen
import com.example.ui.ReelStudioScreen
import com.example.ui.StoryMakerScreen
import com.example.ui.StudioHomeScreen
import com.example.ui.VideoStudioScreen
import com.example.ui.WeddingMontageScreen
import com.example.ui.components.QuotaPaywallDialog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PixelPooshTheme
import com.example.ui.theme.PrivacyMint
import com.example.offline.privacy.PrivacyModeStore
import com.example.ui.theme.StoneMuted
import com.example.viewmodel.AdDirectorViewModel
import com.example.viewmodel.AvatarViewModel
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.ReelViewModel
import com.example.viewmodel.StoryViewModel
import com.example.viewmodel.VideoViewModel
import com.example.viewmodel.WeddingViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize reactive Online/Offline privacy mode before rendering studios.
        PrivacyModeStore.init(this)

        // CRITICAL: Configure Firebase App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            PixelPooshTheme {
                AfrinovaApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: StudioTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeRes: Int,
    val isOnline: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AfrinovaApp() {
    val context = LocalContext.current
    val editorViewModel: EditorViewModel = viewModel()
    val weddingViewModel: WeddingViewModel = viewModel()
    val avatarViewModel: AvatarViewModel = viewModel()
    val videoViewModel: VideoViewModel = viewModel()
    val reelViewModel: ReelViewModel = viewModel()
    val storyViewModel: StoryViewModel = viewModel()
    val directorViewModel: AdDirectorViewModel = viewModel()

    var experienceMode by remember {
        mutableStateOf(BrandPrefs.getExperienceMode(context))
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        UsageQuotaManager.refresh(context)
    }
    val quotaUsedCounts by UsageQuotaManager.usedCounts.collectAsStateWithLifecycle()
    val paywallVisible by UsageQuotaManager.paywallVisible.collectAsStateWithLifecycle()
    val paywallFeature by UsageQuotaManager.paywallFeature.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(StudioTab.HOME) }
    var showAllStudiosSheet by remember { mutableStateOf(false) }

    val updateMode: (AppExperienceMode) -> Unit = { newMode ->
        experienceMode = newMode
        BrandPrefs.setExperienceMode(context, newMode)
        if (newMode == AppExperienceMode.SIMPLE &&
            activeTab in setOf(StudioTab.WEDDING, StudioTab.AVATAR, StudioTab.DIRECTOR)
        ) {
            activeTab = StudioTab.HOME
        }
    }

    // Return cleanly to the Black & Gold Home Screen when pressing system Back from any studio tab
    BackHandler(enabled = activeTab != StudioTab.HOME) {
        activeTab = StudioTab.HOME
    }

    val simpleNavItems = remember {
        listOf(
            NavItemSpec(StudioTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home, R.string.badge_offline, false),
            NavItemSpec(StudioTab.PHOTO, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, R.string.badge_hybrid_ai, false),
            NavItemSpec(StudioTab.STORY, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, R.string.badge_offline, false),
            NavItemSpec(StudioTab.VIDEO, Icons.Rounded.Videocam, Icons.Outlined.Videocam, R.string.badge_offline, false),
            NavItemSpec(StudioTab.REEL, Icons.Rounded.Mic, Icons.Outlined.Mic, R.string.badge_offline, false),
        )
    }

    val proNavItems = remember {
        listOf(
            NavItemSpec(StudioTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home, R.string.badge_offline, false),
            NavItemSpec(StudioTab.PHOTO, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, R.string.badge_hybrid_ai, false),
            NavItemSpec(StudioTab.STORY, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, R.string.badge_offline, false),
            NavItemSpec(StudioTab.VIDEO, Icons.Rounded.Videocam, Icons.Outlined.Videocam, R.string.badge_offline, false),
            NavItemSpec(StudioTab.REEL, Icons.Rounded.Mic, Icons.Outlined.Mic, R.string.badge_offline, false),
            NavItemSpec(StudioTab.WEDDING, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, R.string.badge_online_ai, true),
            NavItemSpec(StudioTab.AVATAR, Icons.Rounded.Checkroom, Icons.Outlined.Checkroom, R.string.badge_online_ai, true),
            NavItemSpec(StudioTab.DIRECTOR, Icons.Rounded.MovieFilter, Icons.Outlined.MovieFilter, R.string.badge_online_ai, true),
        )
    }

    val railItems = if (experienceMode == AppExperienceMode.SIMPLE) simpleNavItems else proNavItems

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
    ) {
        val useRail = maxWidth >= 680.dp

        val activeContent: @Composable (Modifier) -> Unit = { contentMod ->
            Box(modifier = contentMod) {
                when (activeTab) {
                    StudioTab.HOME -> StudioHomeScreen(
                        experienceMode = experienceMode,
                        onModeChange = updateMode,
                        onOpenTab = { activeTab = it },
                        onQuickBlurPhoto = {
                            editorViewModel.selectTool(EditorTool.COVER)
                            editorViewModel.setCoverMode(CoverMode.BLUR)
                            activeTab = StudioTab.PHOTO
                        },
                        onQuickBlurVideo = {
                            videoViewModel.setCoverStyle(VideoCoverStyle.BLUR)
                            activeTab = StudioTab.VIDEO
                        },
                    )
                    StudioTab.PHOTO -> PhotoEditorScreen(viewModel = editorViewModel)
                    StudioTab.WEDDING -> WeddingMontageScreen(
                        viewModel = weddingViewModel,
                        onSendToPhotoStudio = { bitmap ->
                            editorViewModel.loadExternalBitmap(bitmap)
                            activeTab = StudioTab.PHOTO
                        },
                        onSendToStory = { bitmap ->
                            storyViewModel.loadExternalBitmap(bitmap)
                            activeTab = StudioTab.STORY
                        },
                    )
                    StudioTab.AVATAR -> AvatarStudioScreen(
                        viewModel = avatarViewModel,
                        onSendToPhotoStudio = { bitmap ->
                            editorViewModel.loadExternalBitmap(bitmap)
                            activeTab = StudioTab.PHOTO
                        },
                    )
                    StudioTab.VIDEO -> VideoStudioScreen(viewModel = videoViewModel)
                    StudioTab.REEL -> ReelStudioScreen(viewModel = reelViewModel)
                    StudioTab.STORY -> StoryMakerScreen(viewModel = storyViewModel)
                    StudioTab.DIRECTOR -> AdDirectorScreen(
                        viewModel = directorViewModel,
                        onSendToReel = { bitmaps, campaign ->
                            reelViewModel.applyAiCampaign(
                                bitmaps = bitmaps,
                                headline = campaign.headline,
                                ctaText = campaign.cta,
                                subtitleLines = campaign.slideSubtitles,
                                secondsPerSlide = campaign.recommendedSecondsPerSlide,
                                voiceoverScript = campaign.voiceoverScript,
                                musicMood = campaign.musicMood,
                            )
                            activeTab = StudioTab.REEL
                        },
                        onSendToStory = { lead, campaign ->
                            storyViewModel.applyAiStory(
                                bitmap = lead,
                                template = campaign.recommendedTemplate,
                                badge = campaign.badge,
                                headline = campaign.headline,
                                subtitle = campaign.slideSubtitles.firstOrNull().orEmpty(),
                                cta = campaign.cta,
                            )
                            activeTab = StudioTab.STORY
                        },
                    )
                }
            }
        }

        if (activeTab == StudioTab.HOME) {
            activeContent(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            )
        } else if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = CharcoalSurface,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    railItems.forEach { item ->
                        val selected = activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = item.tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.tab.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 10.sp,
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ChampagneGold,
                                selectedTextColor = ChampagneGold,
                                indicatorColor = ChampagneGoldDim,
                                unselectedIconColor = StoneMuted,
                                unselectedTextColor = StoneMuted,
                            ),
                            modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                        )
                    }
                }
                activeContent(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Scaffold(
                containerColor = ObsidianCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(containerColor = CharcoalSurface) {
                        if (experienceMode == AppExperienceMode.SIMPLE) {
                            simpleNavItems.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.tab.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 10.sp,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ChampagneGold,
                                        selectedTextColor = ChampagneGold,
                                        indicatorColor = ChampagneGoldDim,
                                        unselectedIconColor = StoneMuted,
                                        unselectedTextColor = StoneMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                )
                            }
                        } else {
                            // Pro Mode mobile bar: 4 core items + "همه" switcher sheet for ALL 8 studios
                            val proPrimary = listOf(
                                NavItemSpec(StudioTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home, R.string.badge_offline, false),
                                NavItemSpec(StudioTab.PHOTO, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, R.string.badge_hybrid_ai, false),
                                NavItemSpec(StudioTab.STORY, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, R.string.badge_offline, false),
                                NavItemSpec(StudioTab.REEL, Icons.Rounded.Mic, Icons.Outlined.Mic, R.string.badge_offline, false),
                            )
                            val primaryTabs = proPrimary.map { it.tab }.toSet()
                            proPrimary.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = item.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.tab.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 10.sp,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ChampagneGold,
                                        selectedTextColor = ChampagneGold,
                                        indicatorColor = ChampagneGoldDim,
                                        unselectedIconColor = StoneMuted,
                                        unselectedTextColor = StoneMuted,
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                )
                            }
                            val moreSelected = activeTab !in primaryTabs
                            NavigationBarItem(
                                selected = moreSelected,
                                onClick = { showAllStudiosSheet = true },
                                icon = {
                                    Icon(
                                        imageVector = if (moreSelected) Icons.Rounded.GridView else Icons.Outlined.GridView,
                                        contentDescription = stringResource(R.string.tab_all_studios),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.tab_all_studios),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 10.sp,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    indicatorColor = ChampagneGoldDim,
                                    unselectedIconColor = StoneMuted,
                                    unselectedTextColor = StoneMuted,
                                ),
                                modifier = Modifier.testTag("nav_all_studios"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                activeContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }

        if (showAllStudiosSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showAllStudiosSheet = false },
                sheetState = sheetState,
                containerColor = CharcoalSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sheet_all_studios_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.sheet_all_studios_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    proNavItems.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { item ->
                                val selected = activeTab == item.tab
                                val badgeColor = if (item.isOnline) ChampagneGoldBright else PrivacyMint
                                Surface(
                                    onClick = {
                                        activeTab = item.tab
                                        showAllStudiosSheet = false
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) ChampagneGoldDim else Color(0xFF141418),
                                    border = BorderStroke(
                                        width = if (selected) 1.2.dp else 0.8.dp,
                                        color = if (selected) ChampagneGold else Color(0xFF2D2A24),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .testTag("sheet_nav_${item.tab.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = item.selectedIcon,
                                            contentDescription = null,
                                            tint = if (selected) ChampagneGoldBright else IvoryText,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(item.tab.labelRes),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) ChampagneGoldBright else IvoryText,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = stringResource(item.badgeRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        if (paywallVisible) {
            QuotaPaywallDialog(
                blockedFeature = paywallFeature,
                usedCounts = quotaUsedCounts,
                onDismiss = UsageQuotaManager::dismissPaywall,
            )
        }
    }
}
