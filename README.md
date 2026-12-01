# StockFlow — Smart Inventory Management and Demand Forecasting

StockFlow is a microservices-based inventory management system. It is designed to help a business manage products and stock movements, monitor low inventory, and estimate future demand so that it can make better replenishment decisions.

The system separates authentication, inventory management, and demand forecasting into independent backend services. A React frontend provides the user-facing application.

> **Project status:** The three backend services have been implemented and have been reported to pass their Maven tests. Backend-to-backend prediction/inventory communication has also been reported as working. The React frontend, frontend-to-service connection, complete end-to-end role matrix, and deployment work are still in progress. Verify the current repository and test output before treating any item as complete.

## Features

- User registration and login with BCrypt password hashing.
- Stateless JWT-based authentication.
- Role-based access control for `ADMIN`, `MANAGER`, and `VIEWER` users.
- Product management and inventory tracking.
- Stock-in (`IN`) and stock-out (`OUT`) movements with movement history.
- Low-stock listing and prevention of negative stock quantities.
- Demand forecasting based on inventory movement history.
- Forecast outputs including estimated demand, days until stockout, reorder point, and suggested reorder quantity.
- Health checks and API documentation for backend services.

## Architecture

```text
                         StockFlow React Frontend
                                    |
                    +---------------+---------------+
                    |               |               |
                    v               v               v
              Auth Service   Inventory Service  Prediction Service
                :8081             :8082              :8083
                    |               |                  |
                    v               v                  |
              stockflow_auth  stockflow_inventory      |
                                    ^                  |
                                    +------------------+
                               movement-history API
```

The Auth Service issues JWT access tokens. Protected backend services validate the token and enforce their own authorization rules. The Prediction Service obtains inventory movement history from the Inventory Service when generating a forecast. Each service owns its own business responsibility; services should not directly share another service's database.

### Services

| Service | Folder | Local port | Responsibility | Current status |
|---|---|---:|---|---|
| Gateway | `gateway-service/` | `8080` | Central API Gateway, JWT verification, reverse proxy | Implemented |
| Auth | `auth-service/` | `8081` | Registration, login, JWT, users, roles | Implemented |
| Inventory | `inventory-service/` | `8082` | Products, stock movements, stock levels, low-stock listing | Implemented |
| Prediction | `prediction-service/` | `8083` | Demand forecast and reorder recommendations | Implemented |
| Frontend | `stockflow-frontend/` | `5173` (Vite default) | User interface and service API calls | In progress |
| Deployment | `deployment/` | — | Containers, orchestration and autoscaling configuration | Planned / teammate-owned |

The ports above are the current local development ports. Update this table if the configuration changes.

## Repository layout

The intended monorepo layout is:

```text
StockFlow/
├── auth-service/
│   ├── src/
│   ├── pom.xml
│   ├── .env.example
│   └── README.md
├── inventory-service/
│   ├── src/
│   ├── pom.xml
│   └── .env.example
├── prediction-service/
│   ├── src/
│   ├── pom.xml
│   └── .env.example
├── stockflow-frontend/
│   ├── src/
│   ├── package.json
│   └── .env.example
├── deployment/
├── .gitignore
└── README.md
```

If the checked-out repository currently uses different folder names, preserve the existing names or update this document to match the actual tree. Do not move service source code solely to match this illustrative layout without checking build scripts and teammate changes.

## Technology stack

### Backend

- Java 17+
- Spring Boot 3.5.x
- Spring Security
- Spring Data JPA / Hibernate
- MySQL
- Maven
- JJWT for JWT handling
- springdoc-openapi / Swagger UI
- Spring Boot Actuator

### Frontend

- React
- Vite
- JavaScript / CSS (and the UI libraries actually present in `stockflow-frontend/package.json`)

### Deployment

Containerization and autoscaling are part of the deployment workstream. Add the exact Docker, orchestration, and infrastructure technologies here once they are selected and committed.

## Prerequisites

For local development, install:

- JDK 17 or later.
- Maven 3.6.3 or later.
- MySQL Server for the services that use MySQL.
- Node.js and npm for the React frontend.

Check Java and Maven:

```bash
java -version
mvn -version
```

Check Node and npm:

```bash
node --version
npm --version
```

## Environment configuration and secrets

Each backend service has its own environment configuration. Use the committed `.env.example` files as templates and create local `.env` files in the relevant service folders.

- Never commit `.env` files, database passwords, real JWT signing keys, bootstrap passwords, access tokens, or production credentials.
- The Auth, Inventory, and Prediction services must use compatible JWT verification settings. The shared JWT secret must be identical wherever symmetric signing is used.
- Environment variable names and service URLs must match the actual configuration files in each service. Consult each service's `.env.example` and README rather than guessing variable names.
- Spring Boot does not automatically load a plain `.env` file by default. Follow the service-specific README. For the Auth Service instructions, the variables are loaded into the current shell before starting Maven.
- Use distinct, strong credentials for local development and deployment secrets for deployed environments.

Example of creating a local environment file:

```bash
cp .env.example .env
```

Edit the copied file locally. Do not paste real secrets into README files, source code, screenshots, issue trackers, or public chats.

## Running the backend services locally

Start MySQL first, then start each service from its own folder in a separate terminal. Example:

### 1. Auth Service

```bash
cd auth-service
cp .env.example .env   # only the first time
# Edit .env with local values
set -a
source .env
set +a
mvn spring-boot:run
```

Auth Service: `http://localhost:8081`

Swagger UI: `http://localhost:8081/swagger-ui.html`

Health: `http://localhost:8081/actuator/health`

### 2. Inventory Service

```bash
cd inventory-service
cp .env.example .env   # only the first time
# Edit .env with local values
set -a
source .env
set +a
mvn spring-boot:run
```

Inventory Service: `http://localhost:8082`

Use the Inventory Service's own README or OpenAPI documentation for its exact endpoint paths and request formats.

### 3. Prediction Service

```bash
cd prediction-service
cp .env.example .env   # only the first time, if this service uses a local .env
# Edit .env with local values
set -a
source .env
set +a
mvn spring-boot:run
```

Prediction Service: `http://localhost:8083`

The known forecast route is:

```text
GET /api/prediction/products/{id}/forecast
```

It uses inventory movement history to calculate demand and stock-replenishment information. Consult the service's OpenAPI documentation for the exact response schema and supported parameters.

> Run each command in a separate terminal. Do not start a second copy of a service on a port that is already occupied.

## Running the React frontend

```bash
cd stockflow-frontend
cp .env.example .env.local   # only the first time, if provided
npm install
npm run dev
```

Vite normally serves the development frontend at `http://localhost:5173`. Confirm the actual URL printed by Vite. Configure frontend API base URLs using the variable names documented in the frontend `.env.example` and README.

CORS and/or gateway routing must be configured for the frontend origin before browser-based API calls can work across different local ports. Do not assume that a successful `curl` request proves browser CORS configuration is correct.

## API documentation and testing

- Use each service's Swagger UI / OpenAPI document to inspect its actual API contract.
- Use the Postman collection (when added to the repository) for repeatable multi-service API scenarios.
- Run `mvn test` separately in each Spring Boot service folder.
- Run frontend checks/build scripts listed in `stockflow-frontend/package.json`.
- Test the whole user journey, not just whether each service starts independently.

### Important end-to-end scenarios

1. Register a user and log in.
2. Verify that the returned token can access the authenticated profile.
3. Verify ADMIN, MANAGER, and VIEWER permissions on protected endpoints in every relevant service.
4. Create or retrieve a product.
5. Record stock-in and stock-out movements.
6. Verify stock levels, movement history, low-stock behavior, and prevention of negative stock.
7. Request a forecast for a product with several days of movement history.
8. Verify insufficient-history, no-history, invalid-product, low-stock, and irregular-demand cases.
9. Verify that Prediction Service reads actual movement history from Inventory Service.
10. Verify browser requests from the React frontend, including preflight/CORS behavior and service-unavailable handling.

## Security and operational notes

- Passwords must be stored as BCrypt hashes, never as plaintext.
- The frontend may hide controls based on a user's role for usability, but backend services must enforce authorization independently.
- Treat JWTs as credentials. Do not log or commit them.
- If roles are embedded in a JWT, role changes may not be reflected until the token expires unless the system has a revocation or refresh strategy. The current reported access-token lifetime is one hour; verify the actual configuration.
- Use database migrations (for example, Flyway) and a controlled schema strategy before production use instead of relying on automatic schema updates.
- Keep production secrets in a proper secret manager or deployment secret store.
- Add timeouts and clear error handling for service-to-service HTTP calls.
- Add readiness/liveness checks and monitoring to the deployment setup.

## Work split

The current division of work is:

- **Backend integration and final testing:** Claude / backend workstream, including service-to-service verification, role matrix, automated tests, Postman collection, and prediction tests with multiple days of history.
- **React frontend:** frontend workstream, including login, dashboards, inventory screens, forecasting UI, and browser-based API integration.
- **Deployment and autoscaling:** teammate-owned workstream.

Coordinate API contracts, environment variable names, CORS origins, and deployment ports before merging changes.

## Project status

Update this section as work is verified in the repository:

- [x] Auth Service core implementation (reported complete)
- [x] Inventory Service core implementation (reported complete)
- [x] Prediction Service core implementation (reported complete)
- [ ] React frontend and dashboard
- [ ] Frontend-to-backend browser integration (CORS / gateway as selected)
- [ ] Complete role-permission matrix across services
- [ ] Repeatable Postman collection
- [ ] Prediction tests with multiple days of history and edge cases
- [ ] Docker/container deployment and autoscaling
- [ ] Final end-to-end demonstration

A checked item should only be marked complete after its current implementation and test evidence have been reviewed.
