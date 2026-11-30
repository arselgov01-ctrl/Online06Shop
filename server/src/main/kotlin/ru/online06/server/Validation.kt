package ru.online06.server

/** Результат проверки формы: либо готовый объект, либо список понятных ошибок. */
class FormResult<T>(val value: T?, val errors: List<String>)

/** То, что пользователь ввёл в форму товара (всё в виде текста, как пришло из браузера). */
data class ProductForm(
    val isNew: Boolean,
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val price: String = "",
    val oldPrice: String = "",
    val stock: String = "0",
    val popular: Boolean = false,
    val description: String = "",
    val specs: String = "",
    val images: String = ""
) {
    companion object {
        fun from(p: ProductDto) = ProductForm(
            isNew = false,
            id = p.id,
            name = p.name,
            category = p.category,
            price = p.price.toString(),
            oldPrice = p.oldPrice?.toString() ?: "",
            stock = p.stock.toString(),
            popular = p.popular,
            description = p.description,
            specs = p.specs.entries.joinToString("\n") { "${it.key}: ${it.value}" },
            images = p.images.joinToString("\n")
        )
    }
}

/** Форма категории. */
data class CategoryForm(
    val isNew: Boolean,
    val slug: String = "",
    val title: String = "",
    val shortDescription: String = "",
    val sortOrder: String = "0"
) {
    companion object {
        fun from(c: CategoryDto) = CategoryForm(
            isNew = false,
            slug = c.slug,
            title = c.title,
            shortDescription = c.shortDescription,
            sortOrder = c.sortOrder.toString()
        )
    }
}

object Validation {

    /** Идентификатор товара: латиница, цифры, «-» и «_». Попадает в адреса страниц, поэтому строго. */
    val PRODUCT_ID = Regex("^[A-Za-z0-9_-]{1,64}$")

    /** Код категории: строчная латиница, цифры, «-» и «_». */
    val SLUG = Regex("^[a-z0-9_-]{1,64}$")

    const val MAX_PRICE = 100_000_000L
    const val MAX_IMAGES = 20
    const val MAX_SPECS = 300
    const val MAX_SPEC_TEXT = 400

    /**
     * Характеристики в свободной форме, ошибок нет. Строка «Название: значение» делится по первому
     * двоеточию; любая другая строка (заголовок, пояснение, «Камеры (Leica):») сохраняется как есть
     * — без значения. Значки списка в начале строки («•», «-», «*») убираются. Порядок строк сохраняется.
     */
    fun parseSpecs(text: String): Pair<Map<String, String>, List<String>> {
        val specs = LinkedHashMap<String, String>()
        for (raw in text.lines()) {
            val line = raw.trim().trimStart('•', '-', '–', '—', '*', '·', '▪', '●').trim()
            if (line.isEmpty()) continue
            val colon = line.indexOf(':')
            val key: String
            val value: String
            if (colon > 0 && colon < line.length - 1 && line.substring(colon + 1).isNotBlank()) {
                key = line.substring(0, colon).trim().take(MAX_SPEC_TEXT)
                value = line.substring(colon + 1).trim().take(MAX_SPEC_TEXT * 5)
            } else {
                key = line.trimEnd(':').trim().take(MAX_SPEC_TEXT * 5)
                value = ""
            }
            if (key.isEmpty()) continue
            // Одинаковые названия не затирают друг друга: добавляем пробел в конец ключа.
            var unique = key
            while (specs.containsKey(unique)) unique += " "
            if (specs.size < MAX_SPECS) specs[unique] = value
        }
        return specs to emptyList()
    }

    /** Картинки, по одной в строке: загруженные на сайт («/uploads/…») или ссылки http(s). */
    fun parseImages(text: String): Pair<List<String>, List<String>> {
        val urls = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val errors = ArrayList<String>()
        if (urls.size > MAX_IMAGES) errors.add("Картинок не больше $MAX_IMAGES.")
        for (url in urls) {
            val lower = url.lowercase()
            val external = (lower.startsWith("https://") || lower.startsWith("http://")) &&
                url.length <= 500 && url.none { it.isWhitespace() }
            if (!external && !UploadStore.isUploadPath(url)) {
                errors.add("Некорректная ссылка на картинку: «${url.take(60)}». Загрузите файл кнопкой или вставьте ссылку вида https://…")
            }
        }
        return urls to errors
    }

    fun toDto(form: ProductForm, knownCategories: Set<String>): FormResult<ProductDto> {
        val errors = ArrayList<String>()

        val id = form.id.trim()
        if (!form.isNew && !PRODUCT_ID.matches(id)) {
            errors.add("Некорректный ID товара.")
        } else if (form.isNew && id.isNotEmpty() && !PRODUCT_ID.matches(id)) {
            errors.add("ID: только латинские буквы, цифры, «-» и «_», не длиннее 64 знаков.")
        }

        val name = form.name.trim()
        if (name.isEmpty()) errors.add("Укажите название товара.")
        if (name.length > 300) errors.add("Название не длиннее 300 знаков.")

        if (form.category !in knownCategories) errors.add("Выберите категорию из списка.")

        val price = form.price.trim().toLongOrNull()
        if (price == null || price <= 0 || price > MAX_PRICE) {
            errors.add("Цена — целое число рублей больше нуля.")
        }

        val oldPriceText = form.oldPrice.trim()
        var oldPrice: Long? = null
        if (oldPriceText.isNotEmpty()) {
            oldPrice = oldPriceText.toLongOrNull()
            if (oldPrice == null || oldPrice <= 0 || oldPrice > MAX_PRICE) {
                errors.add("Старая цена — целое число рублей больше нуля (или оставьте поле пустым).")
            } else if (price != null && oldPrice <= price) {
                errors.add("Старая цена должна быть больше обычной, иначе скидки нет. Оставьте поле пустым, если скидки нет.")
            }
        }

        val stock = form.stock.trim().toIntOrNull()
        if (stock == null || stock < 0 || stock > 1_000_000) errors.add("Остаток — целое число от 0.")

        val description = form.description.replace("\r\n", "\n").trim()
        if (description.length > 5000) errors.add("Описание не длиннее 5000 знаков.")

        val (specs, specErrors) = parseSpecs(form.specs)
        errors.addAll(specErrors)
        val (images, imageErrors) = parseImages(form.images)
        errors.addAll(imageErrors)

        if (errors.isNotEmpty() || price == null || stock == null) return FormResult(null, errors)

        return FormResult(
            ProductDto(
                id = id,
                name = name,
                category = form.category,
                price = price,
                oldPrice = oldPrice,
                description = description,
                specs = specs,
                images = images,
                stock = stock,
                popular = form.popular
            ),
            emptyList()
        )
    }

    fun toDto(form: CategoryForm): FormResult<CategoryDto> {
        val errors = ArrayList<String>()
        val slug = form.slug.trim()
        if (!SLUG.matches(slug)) errors.add("Код категории: строчные латинские буквы, цифры, «-» и «_», до 64 знаков.")
        val title = form.title.trim()
        if (title.isEmpty() || title.length > 200) errors.add("Название категории — от 1 до 200 знаков.")
        val shortDescription = form.shortDescription.trim()
        if (shortDescription.length > 500) errors.add("Описание категории не длиннее 500 знаков.")
        val sortOrder = form.sortOrder.trim().toIntOrNull()
        if (sortOrder == null || sortOrder < 0 || sortOrder > 10_000) errors.add("Порядок — целое число от 0 до 10000.")

        if (errors.isNotEmpty() || sortOrder == null) return FormResult(null, errors)
        return FormResult(CategoryDto(slug, title, shortDescription, sortOrder), emptyList())
    }
}
