# StockFlow – Inventory Service

Products, stock levels and stock movements. Port **8082**, database `stockflow_inventory`.
Authentication is done by the auth service: this service only verifies its JWTs
(same `JWT_SECRET`) and reads the user's role from the token's `role` claim.

## Run

```bash
cd inventory-service
cp .env.example .env     # set DB_PASSWORD, and JWT_SECRET identical to the auth service
mvn spring-boot:run      # run from this folder so .env is found
```

Swagger UI: http://localhost:8082/swagger-ui.html (log in on the auth service at :8081,
then **Authorize** with the `accessToken`). Tokens issued before this service existed have
no `role` claim: log in again.

## API

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/inventory/products` | ADMIN, MANAGER |
| GET | `/api/inventory/products?q=&lowStock=&page=&size=&sort=` | any logged-in role |
| GET | `/api/inventory/products/{id}` | any logged-in role |
| PUT | `/api/inventory/products/{id}` | ADMIN, MANAGER |
| DELETE | `/api/inventory/products/{id}` (soft delete) | ADMIN |
| POST | `/api/inventory/products/{id}/movements` (`IN`/`OUT`) | ADMIN, MANAGER |
| GET | `/api/inventory/products/{id}/movements?from=&to=` (ISO date-time) | any logged-in role |
| GET | `/actuator/health` | public |

Rules: SKUs are upper-cased and unique; stock cannot go below zero (409); movements lock the
product row so concurrent updates are applied one at a time; the full movement history is kept
for the future prediction service.

Note: because the role is read from the token, a role change takes effect when the user's
token expires (1 hour by default).
