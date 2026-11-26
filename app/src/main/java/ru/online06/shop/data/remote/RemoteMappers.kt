package ru.online06.shop.data.remote

import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.model.Product.Spec

/**
 * Преобразование DTO сервера в доменные модели.
 * Формат тот же, что у assets/products.json, поэтому логика почти идентична
 * локальной реализации — расхождение устраняется здесь, а не в UI.
 */
internal fun CategoryDto.toDomain(): Category = Category(
    slug = slug,
    title = title,
    shortDescription = shortDescription,
    sortOrder = sortOrder
)

internal fun ProductDto.toDomain(): Product = Product(
    id = id,
    name = name,
    categorySlug = category,
    price = price,
    oldPrice = oldPrice?.takeIf { it > 0 },
    description = description,
    specs = specs.map { (key, value) -> Spec(key, value) },
    images = images,
    stock = stock,
    isPopular = popular
)
