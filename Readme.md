# Stop the local containers safely
docker compose down

# Delete the five local database volumes
$volumes = @(
"eei6369-luxeretail_product-db-data",
"eei6369-luxeretail_inventory-db-data",
"eei6369-luxeretail_order-db-data",
"eei6369-luxeretail_payment-db-data",
"eei6369-luxeretail_notification-db-data"
)

Write-Host "`n========== RESETTING LOCAL DATABASES ==========" -ForegroundColor Cyan

foreach ($volume in $volumes) {
docker volume rm $volume

    if ($LASTEXITCODE -ne 0) {
        throw "Failed to remove volume: $volume"
    }

}

Write-Host "`nAll five local database volumes have been removed." -ForegroundColor Green

# Recreate the databases and start backend services
docker compose up --build -d product-db inventory-db order-db payment-db notification-db product-service inventory-service order-service payment-service notification-service

# Check the status
docker compose ps

# up everything including fe
docker compose up -d --build
