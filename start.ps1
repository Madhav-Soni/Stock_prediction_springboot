# StockFlow — Start all services
# Run this script from the project root: .\start.ps1

# Self-elevate to Admin if not already running as Administrator
if (-not ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]"Administrator")) {
    Write-Host "Re-launching as Administrator..." -ForegroundColor Yellow
    Start-Process powershell -Verb RunAs -ArgumentList "-NoExit -ExecutionPolicy Bypass -File `"$PSCommandPath`""
    exit
}

$root = Split-Path -Parent $MyInvocation.MyCommand.Definition

function Load-Env($dir) {
    $envFile = Join-Path $dir ".env"
    if (Test-Path $envFile) {
        Get-Content $envFile | Where-Object { $_ -match '=' -and $_ -notmatch '^#' } | ForEach-Object {
            $k, $v = $_ -split '=', 2
            [System.Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim('"').Trim("'"), 'Process')
        }
    }
}

# --- Check RabbitMQ service ---
$rabbit = Get-Service -Name RabbitMQ -ErrorAction SilentlyContinue
if ($rabbit -and $rabbit.Status -ne 'Running') {
    Write-Host "Starting RabbitMQ service..." -ForegroundColor Yellow
    Start-Service RabbitMQ
    Start-Sleep -Seconds 3
} elseif ($rabbit -and $rabbit.Status -eq 'Running') {
    Write-Host "RabbitMQ already running." -ForegroundColor Green
} else {
    Write-Host "WARNING: RabbitMQ service not found. Async events will not work." -ForegroundColor Red
}

# --- Auth Service ---
Write-Host "Starting Auth Service (port 8081)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
    Set-Location '$root\auth-service'
    Get-Content .env | Where-Object { `$_ -match '=' -and `$_ -notmatch '^#' } | ForEach-Object { `$k,`$v = `$_ -split '=',2; [Environment]::SetEnvironmentVariable(`$k.Trim(), `$v.Trim('\"').Trim(\"'\"), 'Process') }
    Write-Host 'Starting Auth Service...' -ForegroundColor Cyan
    mvn spring-boot:run
"@

Start-Sleep -Seconds 2

# --- Inventory Service ---
Write-Host "Starting Inventory Service (port 8082)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
    Set-Location '$root\inventory-service'
    Get-Content .env | Where-Object { `$_ -match '=' -and `$_ -notmatch '^#' } | ForEach-Object { `$k,`$v = `$_ -split '=',2; [Environment]::SetEnvironmentVariable(`$k.Trim(), `$v.Trim('\"').Trim(\"'\"), 'Process') }
    Write-Host 'Starting Inventory Service...' -ForegroundColor Cyan
    mvn spring-boot:run
"@

Start-Sleep -Seconds 2

# --- Prediction Service ---
Write-Host "Starting Prediction Service (port 8083)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
    Set-Location '$root\prediction-service'
    Get-Content .env | Where-Object { `$_ -match '=' -and `$_ -notmatch '^#' } | ForEach-Object { `$k,`$v = `$_ -split '=',2; [Environment]::SetEnvironmentVariable(`$k.Trim(), `$v.Trim('\"').Trim(\"'\"), 'Process') }
    Write-Host 'Starting Prediction Service...' -ForegroundColor Cyan
    mvn spring-boot:run
"@

Start-Sleep -Seconds 2

# --- Gateway Service ---
Write-Host "Starting API Gateway Service (port 8080)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
    Set-Location '$root\gateway-service'
    Get-Content .env | Where-Object { `$_ -match '=' -and `$_ -notmatch '^#' } | ForEach-Object { `$k,`$v = `$_ -split '=',2; [Environment]::SetEnvironmentVariable(`$k.Trim(), `$v.Trim('\"').Trim(\"'\"), 'Process') }
    Write-Host 'Starting API Gateway Service...' -ForegroundColor Cyan
    mvn spring-boot:run
"@

Start-Sleep -Seconds 2

# --- React Frontend ---
Write-Host "Starting React Frontend (port 5173)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
    Set-Location '$root\stockflow-frontend'
    Write-Host 'Starting React Frontend...' -ForegroundColor Cyan
    if (-not (Test-Path 'node_modules')) {
        Write-Host 'Running npm install first...' -ForegroundColor Yellow
        npm install
    }
    npm run dev
"@

Write-Host ""
Write-Host "=====================================" -ForegroundColor Green
Write-Host " All services starting in new windows" -ForegroundColor Green
Write-Host "=====================================" -ForegroundColor Green
Write-Host " Frontend  : http://localhost:5173" -ForegroundColor White
Write-Host " Gateway   : http://localhost:8080" -ForegroundColor White
Write-Host " Auth      : http://localhost:8081/swagger-ui.html" -ForegroundColor White
Write-Host " Inventory : http://localhost:8082/swagger-ui.html" -ForegroundColor White
Write-Host " Prediction: http://localhost:8083/swagger-ui.html" -ForegroundColor White
Write-Host " RabbitMQ  : http://localhost:15672  (guest/guest)" -ForegroundColor White
Write-Host "=====================================" -ForegroundColor Green
