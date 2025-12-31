@echo off
REM Risk Valuation Platform - Local Setup Script for Windows
REM This script automates the setup of all services locally using Docker Compose

setlocal enabledelayedexpansion

REM Colors (using ANSI escape codes)
set "BLUE=[34m"
set "GREEN=[32m"
set "YELLOW=[33m"
set "RED=[31m"
set "NC=[0m"

echo.
echo %BLUE%========================================%NC%
echo %BLUE%Risk Valuation Platform - Local Setup%NC%
echo %BLUE%========================================%NC%
echo.

REM Check prerequisites
echo %BLUE%Checking Prerequisites...%NC%
echo.

REM Check Docker
docker --version >nul 2>&1
if errorlevel 1 (
    echo %RED%Error: Docker is not installed%NC%
    exit /b 1
)
echo %GREEN%Docker is installed%NC%

REM Check Docker Compose
docker-compose --version >nul 2>&1
if errorlevel 1 (
    echo %RED%Error: Docker Compose is not installed%NC%
    exit /b 1
)
echo %GREEN%Docker Compose is installed%NC%

REM Check Docker daemon
docker ps >nul 2>&1
if errorlevel 1 (
    echo %RED%Error: Docker daemon is not running%NC%
    exit /b 1
)
echo %GREEN%Docker daemon is running%NC%
echo.

REM Setup environment file
echo %BLUE%Setting Up Environment...%NC%
echo.

if exist .env (
    echo %YELLOW%Warning: .env file already exists%NC%
    set /p overwrite="Do you want to overwrite it? (y/n): "
    if /i not "!overwrite!"=="y" (
        echo %BLUE%Keeping existing .env file%NC%
        goto skip_env
    )
)

if exist .env.example (
    copy .env.example .env >nul
    echo %GREEN%Created .env file from .env.example%NC%
) else (
    echo %RED%Error: .env.example not found%NC%
    exit /b 1
)

:skip_env
echo.

REM Start services
echo %BLUE%Starting Services...%NC%
echo.

echo %BLUE%Starting Docker Compose services...%NC%
docker-compose up -d

if errorlevel 1 (
    echo %RED%Error: Failed to start services%NC%
    exit /b 1
)

echo %GREEN%Services started%NC%
echo %BLUE%Waiting for services to be healthy...%NC%
echo.

REM Wait for services
timeout /t 30 /nobreak

echo.
echo %BLUE%========================================%NC%
echo %BLUE%Service Information%NC%
echo %BLUE%========================================%NC%
echo.

echo %GREEN%Keycloak OAuth2 Server%NC%
echo   Admin Console: http://localhost:8180/admin
echo   Username: admin
echo   Password: admin_password
echo.

echo %GREEN%Tenant Management Service%NC%
echo   API: http://localhost:8081
echo   Health: http://localhost:8081/actuator/health
echo   Database: localhost:5434 (tenant_management)
echo.

echo %GREEN%Position Management Service%NC%
echo   API: http://localhost:8080
echo   Health: http://localhost:8080/actuator/health
echo   Database: localhost:5432 (position_service)
echo.

echo %GREEN%Audit Logging Service%NC%
echo   API: http://localhost:8082
echo   Health: http://localhost:8082/actuator/health
echo   Database: localhost:5435 (audit_logs)
echo.

echo %BLUE%========================================%NC%
echo %BLUE%Useful Commands%NC%
echo %BLUE%========================================%NC%
echo.

echo %YELLOW%View Logs:%NC%
echo   docker-compose logs -f                    # All services
echo   docker-compose logs -f tenant-service     # Tenant service
echo   docker-compose logs -f position-service   # Position service
echo   docker-compose logs -f keycloak           # Keycloak
echo.

echo %YELLOW%Manage Services:%NC%
echo   docker-compose ps                         # Show status
echo   docker-compose restart                    # Restart all
echo   docker-compose stop                       # Stop all
echo   docker-compose down                       # Stop and remove
echo   docker-compose down -v                    # Stop and remove data
echo.

echo %YELLOW%Database Access:%NC%
echo   psql -h localhost -p 5434 -U postgres -d tenant_management
echo   psql -h localhost -p 5432 -U postgres -d position_service
echo   psql -h localhost -p 5435 -U postgres -d audit_logs
echo.

echo %BLUE%========================================%NC%
echo %GREEN%Setup Complete!%NC%
echo %BLUE%========================================%NC%
echo.
echo %BLUE%All services are running%NC%
echo %BLUE%For detailed information, see LOCAL_SETUP_GUIDE.md%NC%
echo.

pause
