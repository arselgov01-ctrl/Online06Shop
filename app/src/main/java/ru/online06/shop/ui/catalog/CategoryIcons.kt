package ru.online06.shop.ui.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pool
import androidx.compose.ui.graphics.vector.ImageVector
import ru.online06.shop.domain.model.Category

/**
 * Иконки категорий.
 *
 * Иконка — часть интерфейса, поэтому живёт здесь, а не в доменной модели:
 * замена локальных данных на сервер не затронет эти строки.
 *
 * @param icon векторная иконка из набора material-icons-extended
 */
fun Category.icon(): ImageVector = when (slug) {
    "tools" -> Icons.Filled.Build
    "bikes" -> Icons.Filled.DirectionsBike
    "pools" -> Icons.Filled.Pool
    "audio" -> Icons.Filled.Headphones
    "home" -> Icons.Filled.Chair
    else -> Icons.Filled.MoreHoriz
}
