# StockFlow — Auth Service

The Auth Service is the authentication and user-management microservice for StockFlow, a distributed inventory management and demand forecasting project.

It provides user registration, login, stateless JWT authentication, role-based access control, and an optional bootstrap administrator. Other protected StockFlow services use compatible JWT verification settings to authenticate requests.

## What is implemented

- User registration and login.
- BCrypt password hashing.
- Stateless JWT access tokens.
- Roles: `ADMIN`, `MANAGER`, and `VIEWER`.
- Authenticated-user profile endpoint.
- Role-protected endpoints and ADMIN-only role assignment.
- MySQL persistence with Spring Data JPA / Hibernate.
- Optional bootstrap administrator through environment variables.
- Swagger UI and OpenAPI documentation.
- Spring Boot Actuator health endpoint.
- JWT and JWT-filter unit tests.

## Technology stack

- Java 17+
- Spring Boot 3.5.16
- Spring Security
- Spring Data JPA / Hibernate
- MySQL
- Maven
- JJWT 0.12.6
- springdoc-openapi

## Prerequisites

- JDK 17 or later.
- Maven 3.6.3 or later.
- MySQL Server running locally or reachable at the configured database URL.

Check Java and Maven:

```bash
java -version
mvn -version
```

## 1. Create the database

Log in to MySQL:

```bash
mysql -u root -p
```

Create the database:

```sql
CREATE DATABASE stockflow_auth;
EXIT;
```

If your MySQL user is not `root`, set the correct username in `.env`.

## 2. Configure environment variables

From the `auth-service/` folder, create a local environment file:

```bash
cp .env.example .env
```

Edit `.env` and set your local database credentials, JWT signing key, and bootstrap administrator details.

The configuration uses these variables where applicable:

| Variable | Purpose |
|---|---|
| `AUTH_SERVICE_PORT` | Service port; defaults to `8081` |
| `DB_URL` | JDBC URL for the `stockflow_auth` database |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Base64-encoded JWT signing key; required |
| `JWT_EXPIRATION_SECONDS` | Access-token lifetime; defaults to `3600` seconds |
| `AUTH_DEFAULT_ROLE` | Role assigned at public registration; defaults to `VIEWER` |
| `BOOTSTRAP_ADMIN_NAME` | Name for the optional bootstrap administrator |
| `BOOTSTRAP_ADMIN_EMAIL` | Email for the optional bootstrap administrator |
| `BOOTSTRAP_ADMIN_PASSWORD` | Password for the optional bootstrap administrator; must meet the implementation's minimum length |

`JWT_SECRET` must contain a sufficiently long Base64-encoded key for the algorithm used by this service. Generate a fresh key for local development:

```bash
openssl rand -base64 48
```

Copy the generated value into `JWT_SECRET`. The Inventory and Prediction services must use the same compatible JWT verification secret/configuration when verifying tokens issued by Auth Service.

The bootstrap administrator is optional. If bootstrap is enabled, configure its name, email, and password. The current bootstrap implementation requires all three values and a password of at least 12 characters.

### Load `.env` into the terminal

Spring Boot does not automatically load a plain `.env` file by default. From the `auth-service/` folder, load it into the current shell before starting Maven:

```bash
set -a
source .env
set +a
```

This example uses a POSIX-compatible shell command supported by the default macOS zsh. Run the service from the folder containing `.env`, and do not commit the real `.env` file.

## 3. Run the service

From `auth-service/`:

```bash
mvn spring-boot:run
```

The Auth Service starts at:

```text
http://localhost:8081
```

Swagger UI:

```text
http://localhost:8081/swagger-ui.html
```

Actuator health:

```text
http://localhost:8081/actuator/health
```

## 4. API summary

| Method | Endpoint | Access |
|---|---|---|
| `POST` | `/api/auth/register` | Public |
| `POST` | `/api/auth/login` | Public |
| `GET` | `/api/auth/me` | Authenticated |
| `PUT` | `/api/auth/users/{id}/role` | ADMIN |
| `GET` | `/api/auth/manager/ping` | ADMIN or MANAGER |
| `GET` | `/api/auth/admin/ping` | ADMIN |
| `GET` | `/actuator/health` | Public |

## 5. Test the APIs

### Health check

```bash
curl -i http://localhost:8081/actuator/health
```

### Log in with the bootstrap administrator

Use the email and password configured in the local `.env` file:

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@stockflow.local","password":"YOUR_BOOTSTRAP_ADMIN_PASSWORD"}'
```

The response contains an `accessToken`. Treat it as a secret and do not commit or share it.

### Get the authenticated user

Replace `PASTE_TOKEN_HERE` with the access token returned by login:

```bash
curl -i http://localhost:8081/api/auth/me \
  -H 'Authorization: Bearer PASTE_TOKEN_HERE'
```

### Register a VIEWER

Public registration does not accept a role field. New users receive the configured `AUTH_DEFAULT_ROLE` (default: `VIEWER`).

```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Test Viewer","email":"viewer@stockflow.local","password":"ViewerPass123!"}'
```

### Promote a registered user to MANAGER (ADMIN only)

Use the numeric user ID returned by registration:

```bash
curl -X PUT http://localhost:8081/api/auth/users/2/role \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer PASTE_ADMIN_TOKEN_HERE' \
  -d '{"role":"MANAGER"}'
```

Only an ADMIN can change a user's role. Public registration must not allow a user to register themselves as ADMIN or MANAGER.

### Verify role protection

ADMIN can access the admin endpoint:

```bash
curl -i http://localhost:8081/api/auth/admin/ping \
  -H 'Authorization: Bearer PASTE_ADMIN_TOKEN_HERE'
```

A VIEWER should receive `403 Forbidden` from both `/api/auth/manager/ping` and `/api/auth/admin/ping`. An authenticated VIEWER should be able to access `/api/auth/me`.

## 6. Swagger UI

Open:

```text
http://localhost:8081/swagger-ui.html
```

1. Execute `POST /api/auth/login`.
2. Copy the `accessToken` from the actual server response.
3. Click **Authorize** in Swagger UI.
4. Paste the access token without adding the word `Bearer` if the Swagger security scheme is configured to add the prefix.
5. Use the protected endpoints.

The example response shown in the Swagger schema is documentation placeholder data. Use the actual **Server response → Response body** when checking a user's ID, email, or role.

## 7. Run tests

From `auth-service/`:

```bash
mvn test
```

Review the Maven test summary and ensure the build exits successfully.

## 8. Security and deployment notes

- Never commit `.env`, real passwords, database credentials, JWT signing keys, or access tokens.
- Keep `.env.example` free of real secrets.
- Use a fresh signing key for deployed environments and store it in a secret manager or deployment secret store.
- Use secure, unique database credentials rather than the local MySQL root account in deployment.
- `ddl-auto: update` is convenient for local development. Use database migrations (for example, Flyway) and a controlled schema strategy before production deployment.
- Keep the service stateless; persist user records in MySQL rather than process memory.
- If roles are embedded in JWT claims, role changes may not be reflected until the token expires unless a revocation or refresh strategy is implemented. The configured default access-token lifetime is one hour unless overridden.
- The Auth Service does not require Eureka in the current local setup. Service discovery can be added later if it is required by the deployment architecture.

## 9. Service information

| Property | Value |
|---|---|
| Service name | `auth-service` |
| Folder in monorepo | `auth-service/` |
| Default local port | `8081` |
| Database | `stockflow_auth` |
| Health endpoint | `/actuator/health` |
| Swagger UI | `/swagger-ui.html` |
