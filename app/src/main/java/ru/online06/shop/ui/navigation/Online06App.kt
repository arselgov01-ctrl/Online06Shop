package ru.online06.shop.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.ui.AppViewModel
import ru.online06.shop.ui.theme.Online06Theme

/**
 * Snackbar-хост доступен всем экранам приложения:
 * «Товар добавлен в корзину», «Текст заказа скопирован…» и так далее.
 *
 * Использование внутри экрана:
 *   val snackbar = LocalAppSnackbar.current
 *   scope.launch { snackbar.showSnackbar("Текст") }
 */
val LocalAppSnackbar = staticCompositionLocalOf { SnackbarHostState() }

/**
 * Корневой композабл приложения: тема → Scaffold с нижней панелью → NavHost.
 * Здесь же решается, показывать ли нижнюю панель (на четырёх вкладках и на экране поиска, где ни одна вкладка не выбрана).
 */
@Composable
fun Online06App(viewModel: AppViewModel = hiltViewModel()) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val cartCount by viewModel.cartCount.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    Online06Theme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Online06AppContent(cartCount = cartCount)
        }
    }
}

@Composable
private fun Online06AppContent(cartCount: Int) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelDestination.isTopLevel(currentRoute) || currentRoute == Routes.SEARCH

    CompositionLocalProvider(LocalAppSnackbar provides snackbarHostState) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    Online06BottomBar(
                        currentRoute = currentRoute,
                        cartCount = cartCount,
                        onTabSelected = { destination -> navController.navigateToTab(destination.route) }
                    )
                }
            }
        ) { innerPadding ->
            // innerPadding учитывает высоту нижней панели: контент не «заезжает» под неё.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Online06NavHost(navController = navController)
            }
        }
    }
}
