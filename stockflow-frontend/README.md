# StockFlow Frontend

A React + Vite frontend starter for the StockFlow inventory management and demand-prediction platform.

## Implemented in this frontend

- Sign-in against the confirmed Auth Service endpoint `POST /api/auth/login`.
- Registration against the confirmed Auth Service endpoint `POST /api/auth/register`.
- Session-scoped token storage (`sessionStorage`) and current-user lookup through `GET /api/auth/me`.
- Role-aware navigation (the role-based UI is for usability only; backend authorization remains authoritative).
- Auth Service health status through the confirmed `/actuator/health` endpoint.
- Demand forecast view using the confirmed `GET /api/prediction/products/{id}/forecast` route.
- Admin role-update screen using the confirmed `PUT /api/auth/users/{id}/role` route with `{ "role": "VIEWER" | "MANAGER" | "ADMIN" }`.
- Inventory product and movement screens, with the endpoint paths intentionally left configurable pending confirmation from Inventory Service Swagger.
- Vite development proxies so the browser uses same-origin `/auth-api`, `/inventory-api`, and `/prediction-api` routes while Vite forwards requests to the local services. This avoids needing development CORS configuration for the Vite development server. Production deployment still needs a gateway/reverse proxy or correctly configured CORS.

## Requirements

- Node.js 20.19+ or 22.12+ recommended
- npm
- Auth Service on port 8081
- Inventory Service on port 8082
- Prediction Service on port 8083

## Run locally

```bash
cp .env.example .env.local
npm install
npm run dev
```

Open `http://localhost:5173`.

The Vite proxy targets default to:

- Auth: `http://localhost:8081`
- Inventory: `http://localhost:8082`
- Prediction: `http://localhost:8083`

Change the proxy targets in `.env.local` if the services run elsewhere. Restart Vite after editing environment variables.

## Inventory API contract still required

The known project handoff described product CRUD, stock IN/OUT movements, low-stock listing and movement history, but did not include their exact route paths or JSON request/response schemas. This frontend deliberately does not invent those routes.

After checking the Inventory Service Swagger/OpenAPI contract, set the exact paths in `.env.local`, for example:

```dotenv
VITE_INVENTORY_PRODUCTS_PATH=/confirmed/path/from/swagger
VITE_INVENTORY_MOVEMENTS_PATH=/confirmed/path/with/{id}/placeholder
VITE_INVENTORY_CREATE_PRODUCT_PATH=/confirmed/create-product/path
VITE_INVENTORY_STOCK_MOVEMENT_PATH=/confirmed/stock-movement/path
```

The list-products view has a tolerant response normalizer for common array/wrapper structures. Confirm the actual product property names and refine that mapping against the real API response. Stock movement writes are not exposed as a form until their precise payload contract is known.

## Security notes

- No backend passwords, JWT secrets, access tokens, or real `.env` files are included.
- The access token is stored in `sessionStorage` for this initial development build. This is a pragmatic SPA development choice, not an XSS-proof storage mechanism. A production deployment should consider a backend-for-frontend with Secure, HttpOnly, SameSite cookies or another reviewed token-storage strategy.
- Frontend role checks only control navigation and screen visibility. Every service must independently validate the token and enforce authorization on protected API operations.
- Never rely on the frontend to enforce ADMIN/MANAGER/VIEWER permissions.

## Current status / integration boundaries

The auth and prediction routes above are based on the project details supplied for this frontend. The inventory routes are deliberately pending the backend API contract. The application has not been built against the user's local services in this environment; verify the service contracts and run `npm run build` after installing dependencies on the development machine.
