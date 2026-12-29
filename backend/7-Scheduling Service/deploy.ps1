while ($true) {
    docker compose -f docker-compose.yml -f docker-compose.cd.yml pull scheduling-service
    if ($LASTEXITCODE -eq 0) {
        docker compose -f docker-compose.yml -f docker-compose.cd.yml up -d --no-deps --no-build scheduling-service
    }
    Start-Sleep -Seconds 60
}