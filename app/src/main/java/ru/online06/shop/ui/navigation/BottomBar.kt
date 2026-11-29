package ru.online06.shop.ui.navigation
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.extended

/**
 * Нижняя панель из четырёх вкладок.
 *
 * На вкладке «Корзина» показывается бейдж с количеством единиц товара
 * (передаётся из AppViewModel → Room, обновляется сам).
 *
 * @param currentRoute маршрут текущего экрана — по нему подсвечивается вкладка
 * @param cartCount    количество товаров в корзине (0 — бейдж не показывается)
 */
@Composable
fun Online06BottomBar(
    currentRoute: String?,
    cartCount: Int,
    onTabSelected: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = TopLevelDestination.fromRoute(currentRoute) == destination

            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(destination) },
                icon = {
                    val icon = if (selected) destination.selectedIcon else destination.unselectedIcon

                    if (destination == TopLevelDestination.CART && cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = MaterialTheme.extended.price) {
                                    Text(text = cartCount.toString())
                                }
                            }
                        ) {
                            Icon(imageVector = icon, contentDescription = null)
                        }
                    } else {
                        Icon(imageVector = icon, contentDescription = null)
                    }
                },
                label = { Text(text = stringResource(destination.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                alwaysShowLabel = true
            )
        }
    }
}

@Preview(showBackground = true, name = "Нижняя панель")
@Composable
private fun BottomBarPreview() {
    Online06Theme(darkTheme = false) {
        Online06BottomBar(
            currentRoute = Routes.HOME,
            cartCount = 3,
            onTabSelected = { }
        )
    }
}

@Preview(showBackground = true, name = "Нижняя панель, тёмная тема")
@Composable
private fun BottomBarDarkPreview() {
    Online06Theme(darkTheme = true) {
        Online06BottomBar(
            currentRoute = Routes.CART,
            cartCount = 12,
            onTabSelected = { }
        )
    }
}
