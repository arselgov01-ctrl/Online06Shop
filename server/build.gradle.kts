// ---------------------------------------------------------------------------
// Онлайн 06 — сервер (Ktor). Отдельный Gradle-проект: открывайте папку server/
// в IntelliJ IDEA (или как отдельный проект), а не вместе с Android-приложением.
// ---------------------------------------------------------------------------

plugins {
    kotlin("jvm") version "2.2.20"
    kotlin("plugin.serialization") version "2.2.20"
    application
}

group = "ru.online06"
version = "0.1.0"

repositories {
    mavenCentral()
}

val ktorVersion = "3.2.3"

dependencies {
    // --- Ktor: веб-сервер ----------------------------------------------------
    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-netty:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    implementation("io.ktor:ktor-server-auth:$ktorVersion")
    implementation("io.ktor:ktor-server-html-builder:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages:$ktorVersion")

    // --- База данных (обычный JDBC, без ORM — меньше «магии» и проще читать) ----
    implementation("com.h2database:h2:2.3.232")          // файл на диске: для разработки и старта
    implementation("org.postgresql:postgresql:42.7.7")   // PostgreSQL: для боевого сервера

    // --- Логи ------------------------------------------------------------------
    implementation("ch.qos.logback:logback-classic:1.5.18")

    // --- Тесты ------------------------------------------------------------------
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("ru.online06.server.MainKt")
}

tasks.test {
    useJUnitPlatform()
}
