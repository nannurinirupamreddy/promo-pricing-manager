# Promo Pricing Manager

A small pricing and promotions tool: a **Java 17 / Spring Boot** REST API and an **Angular** UI.
It answers the question a pricing team asks every day: *what does each product sell for today,
which promotion set that price, and how much margin is left?*

![Prices, promotions, and the new-promotion form](docs/screenshot.png)

## Pricing rules

| Rule | How it works |
|---|---|
| Active dates | A promotion counts only between its start and end dates, both inclusive. |
| Best price wins | If several promotions are active, the customer gets the lowest price. |
| Margin floor | A promotion can never push margin (as a share of the selling price) below the configured minimum (10% by default). The price stops at the floor, rounded **up** to the cent, and the UI flags it. |
| Exact money | All prices are `BigDecimal`, rounded half-up to cents only at the end. No floating-point money. |
| Validation | List price can't be below cost; percent discounts can't exceed 100; amount discounts can't exceed list price; promotions can't end before they start. Errors come back as RFC 7807 problem responses with a per-field `errors` map, which the UI shows next to the form. |

The price math lives in `PricingEngine`, a plain Java class with no Spring dependencies, so the
rules are tested on their own.

## API

| Method | Path | What it does |
|---|---|---|
| GET | `/api/products?date=YYYY-MM-DD` | Every product with its price on that date (today if omitted) |
| POST | `/api/products` | Create a product (SKU is trimmed, upper-cased, and must be unique: 409 if not) |
| GET | `/api/products/{id}/quote?date=` | One product's price quote |
| GET | `/api/promotions` | All promotions |
| POST | `/api/promotions` | Create a promotion |
| DELETE | `/api/promotions/{id}` | Remove a promotion |
| GET | `/api/settings` | The minimum margin the UI explains to users |
| GET | `/actuator/health` | Health check for Azure App Service |

## Tests

| Suite | Count | What it covers |
|---|---|---|
| `PricingEngineTest` (JUnit 5) | 11 | Percent and amount discounts, best-of-several, inclusive dates, margin floor, rounding, edge cases |
| `PricingApiTest` (JUnit 5 + MockMvc, real H2 database) | 11 | Every endpoint, validation errors, 404/409, quotes before and after a promotion ends |
| Angular (Vitest) | 12 | Service HTTP calls, price table, margin-floor badge, date change, form rules, API error display |

GitHub Actions runs all of them, plus the Angular production build, on every push.

## Run it locally

```bash
# API on http://localhost:8080 (loads a demo catalog)
cd backend && mvn spring-boot:run

# UI on http://localhost:4200 (proxies /api to the API)
cd frontend && npm install && npx ng serve
```

## Deploy to Azure App Service

`.github/workflows/deploy-azure.yml` builds the Angular UI into the Spring Boot jar, runs the tests,
and deploys one Java app to Azure App Service. Add a repository secret
`AZURE_WEBAPP_PUBLISH_PROFILE` and a variable `AZURE_WEBAPP_NAME`; until then the workflow
builds and tests the deployable jar and skips the deploy step.

## Stack

Java 17, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator), H2, JUnit 5, MockMvc ·
Angular 22, TypeScript, RxJS, reactive forms, Vitest · GitHub Actions, Azure App Service
