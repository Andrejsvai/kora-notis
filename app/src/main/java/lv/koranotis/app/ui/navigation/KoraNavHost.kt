package lv.koranotis.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import lv.koranotis.app.R
import lv.koranotis.app.ui.concerts.ConcertDetailScreen
import lv.koranotis.app.ui.concerts.ConcertDetailViewModel
import lv.koranotis.app.ui.concerts.ConcertsScreen
import lv.koranotis.app.ui.concerts.ConcertsViewModel
import lv.koranotis.app.ui.edit.PhotoEditScreen
import lv.koranotis.app.ui.edit.PhotoEditViewModel
import lv.koranotis.app.ui.library.CategoriesScreen
import lv.koranotis.app.ui.library.CategoriesViewModel
import lv.koranotis.app.ui.library.LibraryScreen
import lv.koranotis.app.ui.library.LibraryViewModel
import lv.koranotis.app.ui.scan.CameraScanScreen
import lv.koranotis.app.ui.scan.CornerEditScreen
import lv.koranotis.app.ui.scan.ScanScreen
import lv.koranotis.app.ui.viewer.ScoreViewerScreen
import lv.koranotis.app.ui.viewer.ViewerViewModel

private data class Tab(
    val route: String,
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
fun KoraNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val tabs = listOf(
        Tab(Routes.LIBRARY, R.string.nav_library, Icons.Default.LibraryMusic),
        Tab(Routes.CATEGORIES, R.string.nav_categories, Icons.Default.Category),
        Tab(Routes.CONCERTS, R.string.nav_concerts, Icons.Default.MusicNote),
    )
    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.LIBRARY) {
                val vm: LibraryViewModel = viewModel()
                LibraryScreen(
                    viewModel = vm,
                    onOpenSong = { id -> navController.navigate(Routes.viewer(id)) },
                    onScan = { navController.navigate(Routes.SCAN) },
                )
            }
            composable(Routes.CATEGORIES) {
                val vm: CategoriesViewModel = viewModel()
                CategoriesScreen(viewModel = vm)
            }
            composable(Routes.CONCERTS) {
                val vm: ConcertsViewModel = viewModel()
                ConcertsScreen(
                    viewModel = vm,
                    onOpenProgram = { id -> navController.navigate(Routes.concertDetail(id)) },
                )
            }
            composable(
                route = Routes.CONCERT_DETAIL,
                arguments = listOf(navArgument("programId") { type = NavType.LongType }),
            ) {
                val vm: ConcertDetailViewModel = viewModel()
                ConcertDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenSong = { id -> navController.navigate(Routes.viewer(id)) },
                )
            }
            composable(
                route = Routes.VIEWER,
                arguments = listOf(
                    navArgument("songId") { type = NavType.LongType },
                    navArgument("startPage") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) {
                val vm: ViewerViewModel = viewModel()
                ScoreViewerScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEditPage = { songId, pageId ->
                        navController.navigate(Routes.edit(songId, pageId))
                    },
                )
            }
            composable(
                route = Routes.EDIT,
                arguments = listOf(
                    navArgument("songId") { type = NavType.LongType },
                    navArgument("pageId") { type = NavType.LongType },
                ),
            ) {
                val vm: PhotoEditViewModel = viewModel()
                PhotoEditScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SCAN) {
                ScanScreen(
                    onBack = { navController.popBackStack() },
                    onImported = { songId ->
                        navController.navigate(Routes.viewer(songId)) {
                            popUpTo(Routes.LIBRARY)
                        }
                    },
                    onOpenCameraScan = { navController.navigate(Routes.SCAN_CAMERA) },
                )
            }
            composable(Routes.SCAN_CAMERA) {
                CameraScanScreen(
                    onBack = { navController.popBackStack() },
                    onCaptured = {
                        navController.navigate(Routes.SCAN_CORNERS) {
                            popUpTo(Routes.SCAN)
                        }
                    },
                )
            }
            composable(Routes.SCAN_CORNERS) {
                CornerEditScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { songId ->
                        navController.navigate(Routes.viewer(songId)) {
                            popUpTo(Routes.LIBRARY)
                        }
                    },
                )
            }
        }
    }
}
