package ru.online06.shop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import ru.online06.shop.ui.navigation.Online06App

/**
 * Единственная Activity приложения.
 *
 * Вся логика и вся навигация живут внутри Compose:
 *  - Online06App выбирает тему (светлая / тёмная / как в системе) и рисует Scaffold;
 *  - Online06NavHost переключает экраны;
 *  - нижняя панель показывает четыре вкладки и счётчик корзины.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Контент «под системные бары»: статус-бар прозрачный, отступы берём из WindowInsets.
        enableEdgeToEdge()
        setContent {
            Online06App()
        }
    }
}
