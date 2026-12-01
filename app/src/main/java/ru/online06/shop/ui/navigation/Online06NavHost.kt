package ru.online06.shop.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ru.online06.shop.ui.cart.CartScreen
import ru.online06.shop.ui.catalog.CatalogScreen
import ru.online06.shop.ui.catalog.CategoryScreen
import ru.online06.shop.ui.checkout.CheckoutScreen
import ru.online06.shop.ui.checkout.OrderSuccessScreen
import ru.online06.shop.ui.contact.ContactScreen
import ru.online06.shop.ui.favorites.FavoritesScreen
import ru.online06.shop.ui.home.HomeScreen
import ru.online06.shop.ui.product.ProductScreen
import ru.online06.shop.ui.profile.AboutScreen
import ru.online06.shop.ui.profile.OrdersScreen
import ru.online06.shop.ui.profile.ProfileScreen
import ru.online06.shop.ui.profile.SettingsScreen
import ru.online06.shop.ui.search.SearchScreen

/**
 * Граф навигации приложения.
 *
 * Стартовый экран — «Главная». Вкладки работают по принципу Ozon:
 * состояние каждой вкладки сохраняется (saveState / restoreState),
 * поэтому возврат на вкладку не сбрасывает прокрутку и фильтры.
 *
 * Экраны карточки товара и оформления открываются поверх вкладок:
 * системная кнопка «назад» возвращает на то место, откуда пришли.
 */
@Composable
fun Online06NavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier
    ) {
        // ------------------------------ Главная ------------------------------
        composable(Routes.HOME) {
            HomeScreen(
                onOpenSearch = { query -> navController.navigateToSearch(query) },
                onOpenCategory = { slug -> navController.navigateToCategory(slug) },
                onOpenProduct = { productId -> navController.navigateToProduct(productId) },
                onOpenCatalog = { navController.navigateToTab(Routes.CATALOG) }
            )
        }

        // ------------------------------ Каталог ------------------------------
        composable(Routes.CATALOG) {
            CatalogScreen(
                onOpenCategory = { slug -> navController.navigateToCategory(slug) },
                onOpenSearch = { query -> navController.navigateToSearch(query) }
            )
        }

        /** Товары выбранной категории. */
        composable(
            route = Routes.CATEGORY,
            arguments = listOf(navArgument(Routes.ARG_SLUG) { type = NavType.StringType })
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString(Routes.ARG_SLUG).orEmpty()
            CategoryScreen(
                categorySlug = slug,
                onBack = { navController.popBackStack() },
                onOpenProduct = { productId -> navController.navigateToProduct(productId) }
            )
        }

        // ------------------------------- Поиск -------------------------------
        composable(
            route = Routes.SEARCH,
            arguments = listOf(navArgument(Routes.ARG_QUERY) {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val initialQuery = backStackEntry.arguments?.getString(Routes.ARG_QUERY).orEmpty()
            SearchScreen(
                initialQuery = initialQuery,
                onOpenProduct = { productId -> navController.navigateToProduct(productId) }
            )
        }

        // ------------------------------ Корзина ------------------------------
        composable(Routes.CART) {
            CartScreen(
                onOpenCheckout = { navController.navigate(Routes.CHECKOUT) },
                onOpenCatalog = { navController.navigateToTab(Routes.CATALOG) },
                onOpenProduct = { productId -> navController.navigateToProduct(productId) }
            )
        }

        // ------------------------- Оформление заказа -------------------------
        composable(Routes.CHECKOUT) {
            CheckoutScreen(
                onBack = { navController.popBackStack() },
                onOrderPlaced = { orderId ->
                    // Заказ оформлен: корзина пуста, назад на оформление не возвращаемся.
                    navController.navigate(Routes.orderSuccess(orderId)) {
                        popUpTo(Routes.CHECKOUT) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.ORDER_SUCCESS,
            arguments = listOf(navArgument(Routes.ARG_ORDER_ID) { type = NavType.LongType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getLong(Routes.ARG_ORDER_ID) ?: 0L
            OrderSuccessScreen(
                orderId = orderId,
                // Передаём id заказа: экран связи подставит его состав в текст менеджеру.
                onSendToManager = { navController.navigate(Routes.contact(orderId = orderId)) },
                onContinueShopping = { navController.navigateToTab(Routes.HOME) }
            )
        }

        // --------------------------- Карточка товара -------------------------
        composable(
            route = Routes.PRODUCT,
            arguments = listOf(navArgument(Routes.ARG_PRODUCT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString(Routes.ARG_PRODUCT_ID).orEmpty()
            ProductScreen(
                productId = productId,
                onBack = { navController.popBackStack() },
                onOpenContact = { id -> navController.navigate(Routes.contact(id)) },
                onOpenProduct = { otherId -> navController.navigateToProduct(otherId) }
            )
        }

        // ----------------------------- Избранное -----------------------------
        composable(Routes.FAVORITES) {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onOpenProduct = { productId -> navController.navigateToProduct(productId) },
                onOpenCatalog = { navController.navigateToTab(Routes.CATALOG) }
            )
        }

        // ------------------------------ Профиль ------------------------------
        composable(Routes.PROFILE) {
            ProfileScreen(
                onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                onOpenOrders = { navController.navigate(Routes.ORDERS) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenContact = { navController.navigate(Routes.contact()) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenContact = { navController.navigate(Routes.contact()) }
            )
        }

        composable(Routes.ORDERS) {
            OrdersScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        // ------------------------- Связь с менеджером ------------------------
        composable(
            route = Routes.CONTACT,
            arguments = listOf(
                navArgument(Routes.ARG_PRODUCT_ID) {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument(Routes.ARG_ORDER_ID) {
                    type = NavType.LongType
                    defaultValue = 0L
                }
            )
        ) {
            // Аргументы маршрута ViewModel читает через SavedStateHandle.
            ContactScreen(onBack = { navController.popBackStack() })
        }
    }
}

/* ---------------------------------------------------------------------
 * Помощники навигации. Отдельные функции, чтобы логика переходов
 * не размазывалась по всем экранам.
 * ------------------------------------------------------------------- */

/** Переход между четырьмя вкладками с сохранением состояния каждой. */
fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        // Возврат к стартовой вкладке — стек вкладки, с которой ушли, сбрасывается.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Поиск открывается поверх текущего экрана (это не вкладка); системная кнопка «назад» возвращает обратно. */
fun NavHostController.navigateToSearch(query: String = "") {
    navigate(Routes.search(query)) { launchSingleTop = true }
}

fun NavHostController.navigateToCategory(slug: String) {
    navigate(Routes.category(slug))
}

fun NavHostController.navigateToProduct(productId: String) {
    navigate(Routes.product(productId))
}
