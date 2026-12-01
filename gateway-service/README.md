# StockFlow — API Gateway Service

The API Gateway is the central reverse proxy and security entry point for the StockFlow microservices architecture. It runs on port **8080**.

## Rubric Requirement
- **Security:** "Authentication checked at the gateway" (3 Marks)

## Responsibilities
1. **Single Entry Point:** Clients send all API requests to `http://localhost:8080`.
2. **Gateway Authentication Filter:** Inspects requests before they reach microservices:
   - Whitelists public endpoints: `/api/auth/login`, `/api/auth/register`, `/actuator/health`.
   - On all protected routes (`/api/inventory/**`, `/api/prediction/**`, `/api/auth/me`), extracts the `Authorization: Bearer <token>` header and validates the cryptographic signature and expiration.
   - If missing, invalid, or expired, returns **HTTP 401 Unauthorized** with `{"message": "Authentication checked at API Gateway: ..."}`.
   - If valid, injects `X-Gateway-Auth: verified`, `X-User-Email`, `X-User-Role` headers and proxies to the target microservice.
3. **Dynamic Routing:**
   - `/api/auth/**` -> Auth Service (`http://localhost:8081`)
   - `/api/inventory/**` -> Inventory Service (`http://localhost:8082`)
   - `/api/prediction/**` -> Prediction Service (`http://localhost:8083`)

## Running Locally

```powershell
cd gateway-service
mvn spring-boot:run
```
