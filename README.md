# YourChoice — E-commerce storefront

YourChoice is a local-first e-commerce application with a React storefront and a Spring Boot REST API. The current backend is a single Spring Boot application (a modular monolith), not a distributed microservices deployment.

## Features

- Product catalog with seeded demo items, product details, category browsing, search, sorting, and server-side pagination.
- Persistent shopping bag in the browser, quantity controls, inventory checks, and order history.
- Customer registration, BCrypt password storage, six-digit one-time-code sign-in, and stateless JWT-protected order APIs.
- Local cash-on-delivery demo checkout; no payment provider or real charge is connected.
- Admin-protected product/category API routes.
- Responsive React interface, with a sample-catalog preview if the API is unavailable.

## Run locally (Windows)

### Prerequisites

- JDK 25 (the project compiler target)
- The included Maven Wrapper; Maven downloads are handled automatically

The default `local` profile uses a file-backed H2 database, so MySQL is not required for the first run. Demo products and categories are inserted automatically. The local database is created under `data/`.

From the project root, run:

```powershell
.\mvnw.cmd spring-boot:run
```

Open <http://localhost:8080>. Maven builds the React app and Spring serves the resulting site and API from the same origin.

The local login flow displays the verification code in the sign-in dialog. This is intentionally a development-only convenience; do not expose verification codes from a deployed application.

### Use MySQL instead of local H2

Create a MySQL database named `yourchoice`, then set credentials and a private signing key in the current PowerShell session before starting the application:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'mysql'
$env:DB_URL = 'jdbc:mysql://localhost:3306/yourchoice?serverTimezone=UTC'
$env:DB_USERNAME = 'your-local-user'
$env:DB_PASSWORD = '<your-local-password>'
$env:JWT_SECRET = '<at-least-32-random-bytes>'
.\mvnw.cmd spring-boot:run
```

For SMTP delivery of login codes, configure `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, and `MAIL_SMTP_STARTTLS`. For production, also set `EXPOSE_VERIFICATION_CODE=false`, provide a strong private `JWT_SECRET`, use HTTPS, and configure a production database. Never commit local secrets.

### Frontend-only development server

Start the backend first, then in another PowerShell window run Vite (the proxy forwards `/api` requests to port 8080):

```powershell
Set-Location .\src\main\frontend
..\..\..\target\node\npm.cmd run dev
```

Open the URL Vite prints (normally <http://localhost:5173>).

## Test and build

From the project root:

```powershell
.\mvnw.cmd clean test
.\target\node\npm.cmd --prefix .\src\main\frontend test
.\target\node\npm.cmd --prefix .\src\main\frontend run lint
.\target\node\npm.cmd --prefix .\src\main\frontend run build
```

The Java tests include unit tests for authentication/JWT/order rules and an MVC integration test for browsing, account registration, OTP verification, checkout, and order history. Frontend utility tests cover prices and cart calculations.

## API overview

- `GET /api/public/products` — paginated product list (`pageNumber`, `pageSize`, `sortBy`, `sortOrder`)
- `GET /api/public/products/{keyword}` — paginated product search
- `GET /api/public/{categoryId}/products` — products by category
- `GET /api/public/product/{productId}` — product details
- `GET /api/public/getcategories` — paginated categories
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/verify` — registration and two-step sign-in
- `POST /api/orders`, `GET /api/orders` — JWT-protected checkout and customer order history
- `/api/admin/**` — JWT-protected catalog management for users with the `ADMIN` role

## Scope and production notes

This project provides a runnable local storefront, catalog, customer authentication, and demo ordering flow. It does not process card payments, send real email unless SMTP is configured, or run as multiple independently deployed microservices. Those require payment credentials, email-provider configuration, and a deployment/operations design. The admin APIs are protected; an administrator role must be provisioned by the deployment owner.
