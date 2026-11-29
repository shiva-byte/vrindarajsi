# vrindarajsi

Full-stack commerce application for the vrindarajsi storefront and store operations. The customer app is Next.js 16; the API is a Java 21 / Spring Boot 3.5 modular monolith using PostgreSQL and Flyway.

For a simple setup, keys, admin, and hosting walkthrough, see [Developer and Admin Operations Guide](Developer%20and%20Admin%20Operations%20Guide.md).

## Requirements

- Node.js and Corepack (the repository uses pnpm 12)
- JDK 21 and Maven 3.9+
- PostgreSQL 16, reachable from the API host

## Configure the API

Create a PostgreSQL database and application login, then set the backend environment variables in the shell that will run Maven. The names and safe placeholders are listed in [.env.example](.env.example). Spring Boot does not load that file automatically.

Required values are `DB_PASSWORD` and `JWT_SECRET`. `JWT_SECRET` must contain at least 32 bytes. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for your local PostgreSQL instance. To create the first administrator, also set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`; the password must be at least 12 characters. The bootstrap account is created only when that email does not already exist.

Example PowerShell setup (enter your own local values directly in your terminal; never commit them):

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/vrindarajsi'
$env:DB_USERNAME = 'vrindarajsi_app'
$env:DB_PASSWORD = '<your-local-database-password>'
$env:JWT_SECRET = '<at-least-32-random-bytes>'
$env:BOOTSTRAP_ADMIN_EMAIL = 'admin@example.com'
$env:BOOTSTRAP_ADMIN_PASSWORD = '<at-least-12-characters>'
```

The API applies the checked-in Flyway migrations at startup. Hibernate validates the schema rather than creating it. Do not use H2 as the application database; H2 is configured for automated tests only.

Optional integrations are configured only on the backend: Razorpay uses `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET`; signed Cloudinary product uploads use `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET`; Shiprocket uses its API-user email/password, configured pickup-location name, and a random `SHIPROCKET_WEBHOOK_TOKEN`. Transactional email uses AWS SES SMTP settings and remains disabled until `EMAIL_ENABLED=true` and a verified `EMAIL_FROM_ADDRESS` are supplied. Never put provider secrets in `NEXT_PUBLIC_*` variables.

Audit deletion is disabled by default. Set `AUDIT_RETENTION_DAYS` only after the business approves its privacy retention policy; the scheduled cleanup uses that period.

## Run locally

In one PowerShell terminal, configure the required API variables above, then:

```powershell
$env:JAVA_HOME = '<path-to-jdk-21>'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location backend
mvn spring-boot:run
```

In a second terminal, configure the frontend to use the API and disable preview fallback:

```powershell
Set-Location frontend
corepack pnpm install
$env:NEXT_PUBLIC_API_BASE_URL = 'http://127.0.0.1:8080/api/v1'
$env:NEXT_PUBLIC_DEMO_MODE = 'false'
corepack pnpm dev
```

Open `http://localhost:3000`. Routes include the storefront `/`, checkout `/checkout`, account `/account`, and staff workspace `/admin`. The API health endpoint is `http://localhost:8080/actuator/health`.

When using live mode, the storefront does not substitute sample catalog items if the API is unavailable. Checkout remains disabled by default until an administrator configures approved currency, tax treatment, shipping, and return-window values in Admin → Settings. Razorpay credentials are server-only environment variables; never expose or commit them. For production, configure HTTPS and set `REFRESH_COOKIE_SECURE=true`.

## Verify

Backend tests use the test-only H2 profile:

```powershell
Set-Location backend
mvn test
```

Frontend checks:

```powershell
Set-Location frontend
corepack pnpm lint
corepack pnpm build
```

Production scaffolding is in [compose.production.yml](compose.production.yml), the API/storefront Dockerfiles, [deploy/nginx/vrindarajsi.conf](deploy/nginx/vrindarajsi.conf), and [.github/workflows/ci.yml](.github/workflows/ci.yml). See the [Developer and Admin Operations Guide](Developer%20and%20Admin%20Operations%20Guide.md) before hosting. These deployment artifacts have not yet been run on a Docker host.

## Implemented scope and launch gates

Implemented API flows include registration/login and refresh-cookie sessions, one-time email verification and password reset, catalog/inventory administration, signed Cloudinary product uploads, customer carts, checkout quotes and idempotent order creation, Razorpay payment/refund requests and signature-verified webhooks, customer addresses/wishlist/returns/tracking, coupons, verified-purchase reviews, Shiprocket order/AWB creation and tracking webhooks, staff roles, customer block/export, immutable audit search, and operational aggregates. The admin workspace includes live Customers, Returns/Refunds, Audit logs, Reports, Team, Categories, Collections, Coupons, Reviews, Storefront, Settings, product media, and shipment controls.

Remaining launch work is primarily provider and policy configuration plus verification: set up the PostgreSQL credentials and run Flyway against that server; provide Razorpay, Shiprocket, Cloudinary, and SES credentials; select an approved pickup location and return/tax/shipping policy; set an approved audit retention duration; and test real provider calls and browser checkout without creating unintended charges or shipments. Broader analytics still needs implementation and approval. Analytics stays disabled until consent/privacy requirements are approved. Do not add real catalog content or business policy values without approval.