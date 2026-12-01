# StockFlow — Automated Minikube Build & Deploy Script
# Run from project root: .\deploy-minikube.ps1

Write-Host "=============================================" -ForegroundColor Cyan
Write-Host " StockFlow: Minikube Deployment" -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Cyan

# 1. Check & start Minikube
Write-Host "`n[1/6] Checking Minikube status..." -ForegroundColor Yellow
$status = minikube status --format "{{.Host}}" 2>$null
if ($status -ne "Running") {
    Write-Host "Starting Minikube (driver=docker)..." -ForegroundColor Yellow
    minikube start --driver=docker
} else {
    Write-Host "Minikube is already running." -ForegroundColor Green
}

# 2. Configure shell to use Minikube's in-cluster Docker daemon
Write-Host "`n[2/6] Pointing Docker CLI to Minikube's Docker daemon..." -ForegroundColor Yellow
& minikube -p minikube docker-env --shell powershell | Invoke-Expression
Write-Host "Docker is now targeting Minikube's internal registry (no remote registry needed)." -ForegroundColor Green

# 3. Build Java JARs
Write-Host "`n[3/6] Packaging Spring Boot services into JARs..." -ForegroundColor Yellow
$services = @("auth-service", "inventory-service", "prediction-service", "gateway-service")
foreach ($svc in $services) {
    Write-Host "Building $svc..." -ForegroundColor Cyan
    Push-Location $svc
    mvn clean package -DskipTests
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Build failed in $svc! Aborting." -ForegroundColor Red
        Pop-Location
        exit 1
    }
    Pop-Location
}

# 4. Build Frontend
Write-Host "`n[4/6] Building React Frontend..." -ForegroundColor Yellow
Push-Location stockflow-frontend
if (-not (Test-Path "node_modules")) {
    npm install
}
npm run build
if ($LASTEXITCODE -ne 0) {
    Write-Host "Frontend build failed! Aborting." -ForegroundColor Red
    Pop-Location
    exit 1
}
Pop-Location

# 5. Build Docker images inside Minikube
Write-Host "`n[5/6] Building Docker images inside Minikube..." -ForegroundColor Yellow
docker build -t stockflow-auth:latest auth-service
docker build -t stockflow-inventory:latest inventory-service
docker build -t stockflow-prediction:latest prediction-service
docker build -t stockflow-gateway:latest gateway-service
docker build -t stockflow-frontend:latest stockflow-frontend

Write-Host "Loading images into Minikube cluster..." -ForegroundColor Cyan
minikube image load stockflow-auth:latest
minikube image load stockflow-inventory:latest
minikube image load stockflow-prediction:latest
minikube image load stockflow-gateway:latest
minikube image load stockflow-frontend:latest

# 6. Apply Kubernetes manifests & Enable HPA metrics
Write-Host "`n[6/6] Applying Kubernetes manifests & setting up HPA..." -ForegroundColor Yellow
minikube addons enable metrics-server
kubectl apply -f k8s/00-secrets.yaml
kubectl apply -f k8s/01-mysql.yaml
kubectl apply -f k8s/02-rabbitmq.yaml
kubectl apply -f k8s/03-backend-services.yaml
kubectl apply -f k8s/04-frontend.yaml
kubectl apply -f k8s/05-hpa.yaml

Write-Host "Triggering fresh pod rollouts with updated images..." -ForegroundColor Cyan
kubectl rollout restart deployment auth-service inventory-service prediction-service gateway-service frontend

Write-Host "`nWaiting for deployments to roll out..." -ForegroundColor Yellow
kubectl rollout status deployment/mysql --timeout=120s
kubectl rollout status deployment/rabbitmq --timeout=120s
kubectl rollout status deployment/auth-service --timeout=120s
kubectl rollout status deployment/inventory-service --timeout=120s
kubectl rollout status deployment/prediction-service --timeout=120s
kubectl rollout status deployment/gateway-service --timeout=120s
kubectl rollout status deployment/frontend --timeout=120s

Write-Host "`n=============================================" -ForegroundColor Green
Write-Host " StockFlow successfully deployed to Minikube!" -ForegroundColor Green
Write-Host "=============================================" -ForegroundColor Green
Write-Host "Get running pods & services:" -ForegroundColor White
Write-Host "  kubectl get pods,services" -ForegroundColor Gray
Write-Host "Check Horizontal Pod Autoscalers (50% CPU threshold):" -ForegroundColor White
Write-Host "  kubectl get hpa" -ForegroundColor Gray
Write-Host ""
Write-Host "To access the Gateway in your browser, run:" -ForegroundColor White
Write-Host "  minikube service gateway-service" -ForegroundColor Cyan
Write-Host "To access the Frontend in your browser, run:" -ForegroundColor White
Write-Host "  minikube service frontend-service" -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Green
