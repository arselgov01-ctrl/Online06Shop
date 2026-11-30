# Сборка и запуск сервера «Онлайн 06» в Docker. Используется через deploy/docker-compose.yml.

# --- Этап 1: сборка ---------------------------------------------------------
FROM gradle:8-jdk21 AS build
WORKDIR /src
COPY build.gradle.kts settings.gradle.kts ./
COPY src ./src
RUN gradle installDist --no-daemon -Dorg.gradle.jvmargs=-Xmx512m

# --- Этап 2: запуск (только JRE, без инструментов сборки) -------------------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --create-home appuser \
    && mkdir -p /data/uploads && chown appuser /data/uploads
COPY --from=build /src/build/install/online06-server/ /app/
USER appuser
EXPOSE 8080
ENTRYPOINT ["/app/bin/online06-server"]
