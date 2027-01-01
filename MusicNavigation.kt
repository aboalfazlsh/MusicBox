package com.musicbox.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("خانه"),
    ONLINE("آنلاین"),
    DOWNLOADS("دانلودها"),
    LIBRARY("کتابخانه")
}

@Composable
private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.HOME -> Icons.Filled.Home
    MainTab.ONLINE -> Icons.Filled.Cloud
    MainTab.DOWNLOADS -> Icons.Filled.Download
    MainTab.LIBRARY -> Icons.Filled.LibraryMusic
}

/**
 * ریشهٔ جدید ناوبری: تب‌های پایین + سوایپ بین صفحه‌ها + Mini Player ثابت.
 * صفحه‌های فعلی برنامه به‌صورت Composable جدا داده می‌شوند تا لازم نباشد
 * ساختار فعلی صفحه‌ها عوض شود. منوی سه‌خط برای تب‌های اصلی دیگر لازم نیست.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MusicAppRoot(
    viewModel: PlayerViewModel,
    homeContent: @Composable () -> Unit,
    onlineContent: @Composable () -> Unit,
    downloadsContent: @Composable () -> Unit,
    libraryContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.values()
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    val scope = rememberCoroutineScope()

    val currentSong by viewModel.currentSong.collectAsState()
    var showFullPlayer by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }

    val fullPlayerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    androidx.activity.compose.BackHandler(enabled = pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val error by viewModel.error.collectAsState()
    androidx.compose.runtime.LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); viewModel.clearError() }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (currentSong != null) {
                    MiniPlayer(
                        viewModel = viewModel,
                        onExpand = { showFullPlayer = true },
                        onOpenQueue = { showQueue = true }
                    )
                }
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(paddingValues).fillMaxSize()
        ) { page ->
            when (tabs[page]) {
                MainTab.HOME -> Column {
                    Text("MusicBox • نسخه $APP_VERSION", Modifier.padding(12.dp),
                        style = MaterialTheme.typography.labelMedium)
                    homeContent()
                }
                MainTab.ONLINE -> onlineContent()
                MainTab.DOWNLOADS -> downloadsContent()
                MainTab.LIBRARY -> libraryContent()
            }
        }
    }

    if (showFullPlayer) {
        ModalBottomSheet(
            onDismissRequest = { showFullPlayer = false },
            sheetState = fullPlayerSheetState
        ) {
            FullPlayer(
                viewModel = viewModel,
                onOpenQueue = { showQueue = true },
                onClose = { showFullPlayer = false }
            )
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }) {
            QueueSheet(viewModel = viewModel)
        }
    }
}
