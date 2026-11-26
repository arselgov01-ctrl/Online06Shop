// ---------------------------------------------------------------------------
// Онлайн 06 — настройки Gradle.
// Здесь перечислены репозитории и модули проекта.
// ---------------------------------------------------------------------------

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Запрещаем модулям объявлять свои репозитории — всё в одном месте.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Online06Shop"
include(":app")
