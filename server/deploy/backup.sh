#!/usr/bin/env bash
# Резервная копия базы в папку backups/ (хранится 14 дней).
# Запуск вручную: ./backup.sh   Автоматически: см. ../DEPLOY.md, раздел «Резервные копии».
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p backups
docker compose exec -T db pg_dump -U online06 online06 | gzip > "backups/online06-$(date +%F-%H%M).sql.gz"
# Загруженные картинки товаров (лежат в томе uploads)
docker compose exec -T app tar -C /data -czf - uploads > "backups/uploads-$(date +%F-%H%M).tar.gz" || true
find backups -name 'uploads-*.tar.gz' -mtime +14 -delete
find backups -name 'online06-*.sql.gz' -mtime +14 -delete
echo "Готово: $(ls -1t backups | head -1)"
