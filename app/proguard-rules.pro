# ---------------------------------------------------------------------------
# Онлайн 06 — правила R8/ProGuard для release-сборки.
# Hilt, Room и Compose работают с настройками по умолчанию,
# поэтому здесь только небольшие дополнения.
# ---------------------------------------------------------------------------

# kotlinx-serialization: не переименовывать сериализуемые модели
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class ru.online06.shop.**$$serializer { *; }
-keepclassmembers class ru.online06.shop.** {
    *** Companion;
}
-keepclasseswithmembers class ru.online06.shop.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Модели domain — используются как DTO при чтении assets/products.json
-keep class ru.online06.shop.domain.model.** { *; }

# Оставляем номера строк для читаемых стек-трейсов
-keepattributes SourceFile,LineNumberTable
