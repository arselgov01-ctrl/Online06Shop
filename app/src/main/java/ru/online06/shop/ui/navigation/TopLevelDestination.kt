package ru.online06.shop.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.StringRes
import ru.online06.shop.R

/**
 * Пять вкладок нижней панели.
 *
 * route — тот же маршрут, что в [Routes], по нему определяется выбранная вкладка.
 * Иконки: «обведённая» — вкладка неактивна, «залитая» — активна (стиль Ozon).
 */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    CATALOG(Routes.CATALOG, R.string.nav_catalog, Icons.Filled.GridView, Icons.Outlined.GridView),
    SEARCH(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    CART(Routes.CART, R.string.nav_cart, Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    PROFILE(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person);

    companion object {

        /** Является ли маршрут одной из пяти вкладок (для показа нижней панели). */
        fun isTopLevel(route: String?): Boolean = entries.any { it.route == route }

        /** Вкладка по маршруту или null. */
        fun fromRoute(route: String?): TopLevelDestination? = entries.firstOrNull { it.route == route }
    }
}
