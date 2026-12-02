@echo off
setlocal
set "BASE_DIR=%~dp0"

echo ======================================================================
echo       LEVANTANDO PLATAFORMA VIDASALUD (RABBITMQ + APACHE KAFKA)
echo ======================================================================

echo [1/9] Levantando RabbitMQ mediante Docker...
cd /d "%BASE_DIR%infra\apps"
docker compose -f compose.local.yml up -d rabbitmq
timeout /t 5 /nobreak >nul

echo [2/9] Levantando Cluster Kafka (Zookeeper + 3 Brokers + Kafka UI)...
cd /d "%BASE_DIR%infra\kafka"
docker compose up -d
timeout /t 10 /nobreak >nul

echo [3/9] Iniciando ms-vidasalud-catalog en puerto 8082...
start "Catalog (8082)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-catalog && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [4/9] Iniciando ms-vidasalud-appointments en puerto 8081...
start "Appointments (8081)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-appointments && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [5/9] Iniciando ms-vidasalud-notifications en puerto 8083...
start "Notifications (8083)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-notifications && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [6/9] Iniciando ms-vidasalud-rabbit-admin en puerto 8084...
start "Rabbit-Admin (8084)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-rabbit-admin && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [7/9] Iniciando ms-vidasalud-analytics en puerto 8086...
start "Analytics (8086)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-analytics && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [8/9] Iniciando ms-vidasalud-kafka-admin en puerto 8087...
start "Kafka-Admin (8087)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-kafka-admin && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo [9/9] Iniciando ms-vidasalud-bff en puerto 8080...
start "BFF (8080)" cmd /k "cd /d %BASE_DIR%ms-vidasalud-bff && mvn spring-boot:run"
timeout /t 4 /nobreak >nul

echo Iniciando Frontend Angular en puerto 4200...
start "Frontend Angular (4200)" cmd /k "cd /d %BASE_DIR%frontend-vidasalud && npm start"

echo.
echo Consola RabbitMQ: http://localhost:15672 (vidasalud / vidasalud-local)
echo Kafka UI:         http://localhost:8085
echo Frontend Angular: http://localhost:4200
echo BFF Gateway:      http://localhost:8080
echo.
pause
