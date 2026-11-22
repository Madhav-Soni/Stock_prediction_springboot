# StockFlow – Prediction Service

Demand forecasts and reorder suggestions. Port **8083**. No database: it reads each product's
stock movement history from the inventory service, forwarding the caller's own JWT.

## Run

```bash
cd prediction-service
cp .env.example .env        # JWT_SECRET must match the other services
set -a; source .env; set +a
mvn spring-boot:run
```

The inventory service (8082) must be running. Swagger UI: http://localhost:8083/swagger-ui.html.

## API

`GET /api/prediction/products/{id}/forecast?days=30&horizonDays=14&leadTimeDays=7`
(any logged-in role)

| Parameter | Default | Range | Meaning |
|---|---|---|---|
| `days` | 30 | 7–365 | History window for the moving average |
| `horizonDays` | 14 | 1–90 | How far ahead to forecast |
| `leadTimeDays` | 7 | 0–90 | Supplier delivery time |

## How it is calculated

- Demand = stock issued (`OUT` movements) per UTC day. Days with no sales count as zero.
- `averageDailyDemand` = simple moving average over the window (only days since the product
  was created, for new products). `recentAverageDailyDemand` = last 7 days; compared with the
  overall average to give `trend` (`INCREASING` / `STABLE` / `DECREASING`, needs ≥ 14 days).
- `forecastDemand` = average × `horizonDays`.
- `daysUntilStockout` = stock on hand ÷ average daily demand.
- `safetyStock` = 1.65 × daily standard deviation × √lead time (about a 95% service level).
- `reorderPoint` = average × lead time + safety stock; `needsReorder` when on hand ≤ reorder point.
- `suggestedReorderQuantity` = average × (lead time + horizon) + safety stock − on hand (never below 0).
- `stockoutRisk`: `HIGH` if stock runs out before a new order could arrive, `MEDIUM` within
  lead time + horizon, otherwise `LOW`; `NONE` if there was no demand.

Errors: 404 product not found, 400 invalid parameter, 503 inventory service unreachable.
