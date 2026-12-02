#!/usr/bin/env bash
# ==============================================================================
# STAGE 1 READ-ONLY AUDIT & PRE-MIGRATION BACKUP SCRIPT FOR HOSTINGER VPS
# Run this on your Hostinger VPS BEFORE deploying or running any SQL migration.
# Does NOT modify live website files or drop existing database tables.
# ==============================================================================
set -euo pipefail

BACKUP_DIR="/var/backups/muscletonik/$(date +%Y%m%d_%H%M%S)"
mkdir -p "$BACKUP_DIR"

echo "=== 1. HOST & WEB SERVER AUDIT ==="
hostname -f || true
nginx -v 2>&1 || true
ls -la /etc/nginx/sites-enabled/ 2>/dev/null || true
grep -rn "muscletonik.com" /etc/nginx/ 2>/dev/null || true

echo ""
echo "=== 2. RUNTIME & EXISTING WEBSITE STACK DETECTION ==="
which php node npm pm2 composer wp psql mysql 2>/dev/null || true
systemctl list-units --type=service --state=running | grep -iE "nginx|apache|php|mysql|mariadb|postgres|node|pm2" || true
echo "Checking /var/www for existing website frameworks (WordPress/WooCommerce/Laravel/Node/Static):"
find /var/www -maxdepth 3 \( -name "wp-config.php" -o -name "artisan" -o -name "package.json" -o -name "index.php" -o -name "index.html" \) 2>/dev/null || true

echo ""
echo "=== 3. EXISTING API ENDPOINT CHECK ==="
curl -sS -o /dev/null -w "GET https://muscletonik.com/ -> HTTP %{http_code}\n" https://muscletonik.com/ || true
curl -sS -o /dev/null -w "GET https://muscletonik.com/api/v1/health -> HTTP %{http_code}\n" https://muscletonik.com/api/v1/health || true
curl -sS -o /dev/null -w "GET https://muscletonik.com/api/v1/products -> HTTP %{http_code}\n" https://muscletonik.com/api/v1/products || true

echo ""
echo "=== 4. NON-DESTRUCTIVE DATABASE BACKUP ==="
if [ -n "${DATABASE_URL:-}" ] && command -v pg_dump >/dev/null 2>&1; then
  echo "Backing up PostgreSQL database to $BACKUP_DIR/postgres_backup.sql.gz ..."
  pg_dump "$DATABASE_URL" | gzip > "$BACKUP_DIR/postgres_backup.sql.gz"
  echo "PostgreSQL tables currently present:"
  psql "$DATABASE_URL" -c "\dt"
elif [ -n "${DATABASE_NAME:-}" ] && command -v mysqldump >/dev/null 2>&1; then
  echo "Backing up MySQL/MariaDB database to $BACKUP_DIR/mysql_backup.sql.gz ..."
  mysqldump -h "${DATABASE_HOST:-127.0.0.1}" -u "${DATABASE_USER:-root}" -p "${DATABASE_NAME}" | gzip > "$BACKUP_DIR/mysql_backup.sql.gz"
else
  echo "Set DATABASE_URL (PostgreSQL) or DATABASE_NAME/DATABASE_USER (MySQL) to run automated backup."
fi

echo ""
echo "Audit complete. Backups saved in: $BACKUP_DIR"
