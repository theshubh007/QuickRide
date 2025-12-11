#!/bin/bash

# QuickRide Database Initialization Script

set -e

echo "Initializing QuickRide Database..."

# Database configuration
DB_HOST=${DB_HOST:-localhost}
DB_PORT=${DB_PORT:-3306}
DB_NAME=${DB_NAME:-quickride}
DB_USER=${DB_USER:-quickride_user}
DB_PASSWORD=${DB_PASSWORD:-quickride_pass}
DB_ROOT_PASSWORD=${DB_ROOT_PASSWORD:-rootpassword}

# Wait for MySQL to be ready
echo "Waiting for MySQL to be ready..."
until mysql -h"$DB_HOST" -P"$DB_PORT" -uroot -p"$DB_ROOT_PASSWORD" -e "SELECT 1" &> /dev/null; do
    echo "MySQL is unavailable - sleeping"
    sleep 2
done

echo "MySQL is up - creating database and user..."

# Create database and user
mysql -h"$DB_HOST" -P"$DB_PORT" -uroot -p"$DB_ROOT_PASSWORD" <<-EOSQL
    CREATE DATABASE IF NOT EXISTS $DB_NAME CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
    CREATE USER IF NOT EXISTS '$DB_USER'@'%' IDENTIFIED BY '$DB_PASSWORD';
    GRANT ALL PRIVILEGES ON $DB_NAME.* TO '$DB_USER'@'%';
    FLUSH PRIVILEGES;
EOSQL

echo "Database initialized successfully!"
echo "Database: $DB_NAME"
echo "User: $DB_USER"
echo ""
echo "Run Flyway migrations with:"
echo "cd backend/auth-service && ./mvnw flyway:migrate"
