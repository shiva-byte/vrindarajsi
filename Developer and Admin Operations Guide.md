# Developer and Admin Operations Guide

A plain-language guide to running vrindarajsi, setting up its keys, managing staff, and preparing a production host.

## At a Glance

- **Storefront:** Next.js at port `3000`.
- **API:** Java 21 / Spring Boot at port `8080`.
- **Database:** PostgreSQL 16. Flyway applies schema changes when the API starts.
- **Staff workspace:** `/admin`. Customers and staff use the same sign-in page; permissions come from the account role.

## Roles and First Sign-In

Public sign-up always creates a `CUSTOMER` account. Customers cannot grant themselves staff access.

For the first Store Admin, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` before starting the API for the first time. The password must be at least 12 characters. The bootstrap process creates the account only if that email does not already exist. Once it exists, the normal database account is used; changing the bootstrap variables does not reset its password.

Sign in at `/account`, then open `/admin`:

- **Store Admin:** manages staff, settings, and all admin areas.
- **Catalog Manager:** manages products, inventory, categories, collections, coupons, and storefront content.
- **Order Manager:** manages orders, returns, refunds, shipments, reviews, and customer operations allowed by the API.

A Store Admin can add or deactivate staff in **Admin → Team**. The API prevents removing the last active Store Admin. Role changes and deactivation revoke existing refresh sessions.

## Keys and Where They Go

Start with [.env.example](.env.example). It is a reference list only; Spring Boot and Next.js do not load that file automatically. Put values in your local shell for development, or in your hosting provider’s protected secret/environment settings for deployment. Do not commit real values or put provider secrets in `NEXT_PUBLIC_*` variables.

| Setting | Who supplies it | Where it is used |
| --- | --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Developer/host administrator | Backend connection to PostgreSQL. Create an empty database and a restricted application login first. |
| `JWT_SECRET` | Developer/host administrator | Backend token signing. Use a unique random value of at least 32 bytes. |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | Store owner | Optional first Store Admin creation. Keep these out of source control. |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Store owner, from Razorpay | Backend payment creation and refund requests. Use test credentials in testing. |
| `RAZORPAY_WEBHOOK_SECRET` | Store owner, from Razorpay webhook setup | Verifies payment and refund webhooks. Configure the public URL as `https://YOUR-DOMAIN/api/v1/webhooks/razorpay`. |
| `EMAIL_ENABLED`, `EMAIL_FROM_ADDRESS`, `SES_SMTP_HOST`, `SES_SMTP_PORT`, `SES_SMTP_USERNAME`, `SES_SMTP_PASSWORD` | Store owner/SES administrator | Backend transactional mail. Delivery stays off unless enabled and the sender address is verified with SES. |
| `STOREFRONT_BASE_URL` | Developer/host administrator | Base link used in verification and reset emails. Set it to the public HTTPS storefront in production. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Store owner, from Cloudinary | Backend creates short-lived signed upload instructions. The API secret stays on the backend; staff confirm image rights and provide alt text in the product form. |
| `SHIPROCKET_API_EMAIL`, `SHIPROCKET_API_PASSWORD`, `SHIPROCKET_PICKUP_LOCATION` | Store owner, from a Shiprocket API user | Backend order creation, courier assignment, pickup, and label requests. The pickup location must match the provider account. |
| `SHIPROCKET_WEBHOOK_TOKEN` | Store owner/host administrator | Shared token configured in Shiprocket and sent as `x-api-key` to `https://YOUR-DOMAIN/api/v1/webhooks/delivery-status`. The URL is intentionally neutral to meet Shiprocket’s URL rule. |
| `NEXT_PUBLIC_API_BASE_URL` | Developer/host administrator | Browser-visible API address, e.g. `https://YOUR-DOMAIN/api/v1`. It is not a secret. |
| `NEXT_PUBLIC_DEMO_MODE` | Developer | Use `false` for API-backed operation. This does not enable checkout; store settings must also be configured. |
| `AUDIT_RETENTION_DAYS` | Store owner/privacy lead | Days to retain audit events. Default `0` disables deletion. Set only after approving a privacy retention policy. |

`JWT_ACCESS_MINUTES`, `JWT_REFRESH_DAYS`, `JWT_VERIFICATION_TOKEN_HOURS`, and `JWT_RESET_TOKEN_MINUTES` adjust token lifetimes. `REFRESH_COOKIE_SECURE` must be `true` in production over HTTPS. `CORS_ALLOWED_ORIGINS` must contain the exact storefront origins, separated by commas.

Never send passwords, API keys, database passwords, or webhook tokens in chat or commit them to Git. Enter them directly into your local terminal or hosting secret manager.

## Run on a Developer Computer

### 1. Prepare PostgreSQL

Install/start PostgreSQL 16, create an empty `vrindarajsi` database, and create an application login with access to that database. Use pgAdmin or your organization’s approved database process. Do not create tables manually; Flyway owns the schema.

### 2. Start the API

Open a PowerShell terminal. Set the required variables from the table above in that terminal, then run:

```powershell
$env:JAVA_HOME = '<path-to-jdk-21>'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location backend
mvn spring-boot:run
```

The API is at `http://localhost:8080`; health check: `http://localhost:8080/actuator/health`. On startup, Flyway creates/updates the database schema. If startup reports a database login error, check the database name, host, user, password, and grants; an open PostgreSQL port alone does not prove credentials work.

### 3. Start the storefront

In a second terminal:

```powershell
Set-Location frontend
corepack pnpm install
$env:NEXT_PUBLIC_API_BASE_URL = 'http://127.0.0.1:8080/api/v1'
$env:NEXT_PUBLIC_DEMO_MODE = 'false'
corepack pnpm dev
```

Open `http://localhost:3000`. If port 3000 is already in use, start Next.js on another port, for example `corepack pnpm dev -- --port 3001`.

### 4. Create and use the first admin

Before the first API startup, set the bootstrap admin email and password. Sign in at `/account`, then visit `/admin`. After signing in, use **Team** to add staff roles. Do not register an ordinary customer and expect it to have admin access.

## Store Admin Setup

Before accepting real orders, review **Admin → Settings** with the business owner and enter the approved:

- Currency
- Tax rate and whether displayed prices include tax
- Flat shipping charge
- Return window

Keep checkout disabled until those decisions are approved. Then use **Settings** to enable checkout. Do not guess prices, policies, package weights, pickup details, or tax treatment.

Other common tasks:

- **Products:** create a draft, add a licensed image, confirm media rights, and write descriptive alt text. A draft is not public until approved information is supplied and the product is published.
- **Inventory:** adjust stock through the admin screen so the action is recorded.
- **Coupons:** new coupons start inactive; review the terms before activating them.
- **Reviews:** approve, reject, or hide reviews. Verified-purchase status is server-derived.
- **Returns:** advance the return through allowed statuses. A refund is requested separately; the return becomes refunded only after Razorpay confirms it. Partial refunds are supported.
- **Shipments:** for a paid order in Processing, enter the actual courier ID and packed parcel measurements. The app creates the provider order/AWB. Pickup and label actions are separate. Do not repeat an ambiguous provider action until it has been reconciled.
- **Reports:** select a report type and export CSV. Exports are role-restricted and exclude visitor/advertising analytics.
- **Audit logs:** Store Admin only. Retention cleanup is off until `AUDIT_RETENTION_DAYS` is approved and configured.

## Hosting and Deployment

The architecture documents recommend an Ubuntu LTS VPS, with Nginx and Cloudflare in front of the storefront/API, PostgreSQL on a private network, HTTPS everywhere, and protected environment secrets. The infrastructure estimate in the architecture documents is indicative; check current provider pricing before purchase. Their suggested minimum is 2 vCPU / 4 GB RAM / 80 GB SSD; 4 vCPU / 8 GB RAM / 160 GB SSD is the recommended starting size. A single VPS is a single point of failure, not a high-availability setup.

The repository now includes API and storefront Dockerfiles, [compose.production.yml](compose.production.yml), an [Nginx HTTPS template](deploy/nginx/vrindarajsi.conf), a production environment template ([.env.production.example](.env.production.example)), and a CI workflow at [.github/workflows/ci.yml](.github/workflows/ci.yml). CI runs tests/lint/build and builds container images; it does not deploy them or push to a registry. Docker/Compose and a production host are not available in this workspace, so these deployment files still need validation on a Docker host before use.

1. Provision the VPS and domain; secure SSH, firewall, and host updates. The architecture recommends at least 2 vCPU/4 GB RAM/80 GB SSD; 4/8/160 GB is the recommended starting size. Confirm current provider pricing and capacity before purchase.
2. Copy `.env.production.example` to `.env.production` on the host (never commit the filled file), enter production values, and protect it from other users. `PUBLIC_API_BASE_URL` is compiled into the storefront image, so it must be set before building that image.
3. Build and start the stack with `docker compose --env-file .env.production -f compose.production.yml up -d --build`. PostgreSQL has no public port; the API and frontend are bound to loopback for the host Nginx proxy. The API applies Flyway migrations on startup.
4. Replace example domain names and certificate paths in the Nginx template, install it on the host, configure HTTPS certificates, and use Cloudflare Full (strict) mode if Cloudflare is in front. Shiprocket’s webhook callback is `https://YOUR-DOMAIN/api/v1/webhooks/delivery-status` with the `x-api-key` token.
5. Keep development, test, staging, and production databases and keys separate. Use Razorpay test mode in non-production. Configure a private image registry and immutable release tags before moving from host builds to CI-built images.
6. Back up PostgreSQL daily to encrypted storage outside the VPS, and test restoration before launch. The single-VPS architecture is a single point of failure; approve RPO/RTO and availability expectations.
7. Release only after CI passes and a restorable backup exists. Test `/`, `/actuator/health`, login, checkout, payment/refund webhooks, shipment webhooks, media upload, and admin flows without creating unintended charges or shipments.

## Checks and Current Limitations

Run tests with Java 21:

```powershell
Set-Location backend
mvn test
```

Run frontend checks:

```powershell
Set-Location frontend
corepack pnpm lint
corepack pnpm build
```

The automated backend suite uses H2. It does not replace testing Flyway against your actual PostgreSQL database or testing Razorpay/Shiprocket/Cloudinary/SES with your provider accounts. Google Analytics and consent-aware analytics remain unimplemented; do not enable analytics IDs until privacy/consent behavior is approved. Wider business analytics and further operational reports can be added later. Production readiness still requires approved store policies, provider credentials, PostgreSQL migration verification, and a tested deployment setup.
