@echo off
setlocal
set "BASE_DIR=%~dp0"

echo ======================================================================
echo       COMPILANDO TODOS LOS MICROSERVICIOS DE VIDASALUD (MQ + KAFKA)
echo ======================================================================

echo.
echo [1/7] Compilando ms-vidasalud-catalog...
cd /d "%BASE_DIR%ms-vidasalud-catalog"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en catalog & exit /b %ERRORLEVEL% )

echo.
echo [2/7] Compilando ms-vidasalud-appointments...
cd /d "%BASE_DIR%ms-vidasalud-appointments"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en appointments & exit /b %ERRORLEVEL% )

echo.
echo [3/7] Compilando ms-vidasalud-notifications...
cd /d "%BASE_DIR%ms-vidasalud-notifications"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en notifications & exit /b %ERRORLEVEL% )

echo.
echo [4/7] Compilando ms-vidasalud-rabbit-admin...
cd /d "%BASE_DIR%ms-vidasalud-rabbit-admin"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en rabbit-admin & exit /b %ERRORLEVEL% )

echo.
echo [5/7] Compilando ms-vidasalud-analytics...
cd /d "%BASE_DIR%ms-vidasalud-analytics"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en analytics & exit /b %ERRORLEVEL% )

echo.
echo [6/7] Compilando ms-vidasalud-kafka-admin...
cd /d "%BASE_DIR%ms-vidasalud-kafka-admin"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en kafka-admin & exit /b %ERRORLEVEL% )

echo.
echo [7/7] Compilando ms-vidasalud-bff...
cd /d "%BASE_DIR%ms-vidasalud-bff"
call mvn clean compile -DskipTests
if %ERRORLEVEL% NEQ 0 ( echo Error en bff & exit /b %ERRORLEVEL% )

echo.
echo ======================================================================
echo   TODOS LOS 7 MICROSERVICIOS FUERON COMPILADOS CON EXITO!
echo ======================================================================
cd /d "%BASE_DIR%"
