# Technology Stack, Infrastructure & Cost Analysis

**Project:** RangNavi – Cotton-Led Women's Ethnic Wear Store

**Version:** 2.0

---

# 1. Objective

The objective of this document is to define the complete technology stack, infrastructure architecture, third-party integrations, operational costs, and future scalability plan for the RangNavi platform.

The architecture is designed for a secure, maintainable launch with predictable operating costs. It is not an enterprise high-availability design.

The architecture prioritizes:

- Low operational cost
- A small, justified set of third-party dependencies
- High maintainability
- Reduced vendor lock-in

Scale only when measured customer demand, performance, or availability requirements justify the added operational complexity.

All prices and free-tier references in this document are planning estimates, not quotes. Verify current provider pricing, regional availability, usage limits, and terms before procurement. A free software license or free service tier does not mean the complete deployment has no operating cost.

---

# 2. Deployment Topology

This diagram shows the physical deployment path. The logical application flow is documented in the Technology Architecture document. The application runtime and primary database are self-managed on a VPS. The platform still depends on third-party providers for DNS/CDN, payments, shipping, media, and email; this is not a fully self-hosted or vendor-independent deployment.

```

Customer Browser
	│ HTTPS
Cloudflare (DNS, CDN, and security)
	│
Ubuntu VPS
	└── Nginx reverse proxy
	    ├── Next.js frontend
	    └── Spring Boot backend API
		 ├── PostgreSQL
		 └── External integrations
		     ├── Razorpay (payments)
		     ├── Shiprocket (shipping)
		     ├── Cloudinary (media)
		     └── AWS SES (email)

```

This architecture limits managed hosting services while keeping the application and database under the team's operational control.

---

# 3. Approved Technology Stack

## Frontend

| Technology | Purpose | Cost |
|------------|---------|------|
| Next.js (App Router) | Frontend Framework | Free |
| React | UI Library | Free |
| TypeScript | Language | Free |
| Tailwind CSS | Styling | Free |
| shadcn/ui | Component Library | Free |
| React Hook Form | Forms | Free |
| Zod | Validation | Free |
| Lucide React | Icons | Free |
| clsx | Conditional Styling | Free |
| tailwind-merge | Tailwind Merge | Free |

Monthly Cost

No license fee for the listed open-source software. Hosting, domain registration, support, and paid add-ons are not included.

---

## Backend

| Technology | Purpose | Cost |
|------------|---------|------|
| Java 21 LTS | Programming Language | Free |
| Spring Boot 3 | Backend Framework | Free |
| Spring Security | Authentication | Free |
| Spring Data JPA | ORM | Free |
| Hibernate | Persistence | Free |
| Flyway | Database Migration | Free |
| MapStruct | DTO Mapping | Free |
| Jakarta Validation | Validation | Free |
| Maven | Build Tool | Free |
| JUnit | Testing | Free |
| Mockito | Unit Testing | Free |

Monthly Cost

No license fee for the listed open-source software. Hosting, support, and paid add-ons are not included.

---

## Database

| Technology | Purpose | Cost |
|------------|---------|------|
| PostgreSQL | Relational Database | Free |

Initially hosted inside the VPS.

Can later migrate to AWS RDS if required.

---

# 4. Infrastructure

## Operating System

Ubuntu Server LTS

Reason

- Stable
- Secure
- Long-Term Support
- Large Community

Cost

Free

---

## Reverse Proxy

Nginx

Responsibilities

- HTTPS
- SSL
- Reverse Proxy
- Compression
- Static File Serving
- Security Headers

Cost

Free

---

## Containerization

Docker

Docker Compose

Purpose

- Easy Deployment
- Environment Consistency
- Isolation
- Backup
- Rollback

Cost

Free

Container orchestration is not required for the single-VPS Version 1 deployment.

---

## DNS & CDN

Cloudflare

Purpose

DNS

Free SSL

CDN

Caching

DDoS Protection

Firewall

Image Optimization (Optional)

Cost

Free Plan

Upgrade only if traffic requires.

---

# 5. Third-Party Integrations

## Payment Gateway

Razorpay

Purpose

- Card Payments
- UPI
- Net Banking
- Wallets

Monthly Cost

₹0

Charges

Transaction Based

---

## Shipping

Shiprocket

Purpose

- Shipping Label
- Courier Selection
- Tracking
- Return Pickup

Monthly Cost

₹0

Charges

Per Shipment

---

## Image Storage

Cloudinary

Purpose

Product Images

Banner Images

Optimization

Responsive Images

CDN

Monthly Cost

Free Tier

Upgrade only after free limits are exceeded.

---

## Email

AWS SES

Purpose

OTP

Order Confirmation

Invoice

Shipment Notification

Monthly Cost

Very Low

Pay only for emails sent.

---

# 6. Analytics

| Service | Purpose | Cost |
|----------|---------|------|
| Google Analytics 4 | Analytics | Free |
| Google Search Console | SEO | Free |

---

# 7. Security

| Technology | Cost |
|------------|------|
| Let's Encrypt SSL | Free |
| CSP Headers | Free |
| CORS | Free |
| Spring Security | Free |
| JWT Authentication | Free |
| CSRF Protection | Free |
| Password Encryption | Free |

---

# 8. Production Infrastructure

Recommended VPS

Minimum

2 vCPU

4 GB RAM

80 GB SSD

Recommended

4 vCPU

8 GB RAM

160 GB SSD

Expected Cost

Indicative estimate: ₹800–₹2,000 per month depending on provider, region, and plan. Verify current pricing and capacity before purchase; backups, domain registration, taxes, and support may cost extra.

Recommended providers include DigitalOcean, Contabo, Hetzner, Hostinger VPS, AWS Lightsail, or similar services.

### Version 1 Availability Limitation

The Version 1 single-VPS deployment is a single point of failure and does not provide automatic host or database failover. A VPS outage can make the website and API unavailable; restoring from backup supports recovery but does not provide continuous availability. Before launch, approve the availability objective, RPO, and RTO. If the required objective cannot be met with restore-based recovery, revise the design to add redundancy before production.

---

## 8.1 Production Deployment Runbook

Use this sequence for the initial production release and subsequent releases. Keep Development, Testing, Staging, and Production isolated, with separate databases, configuration, and secrets.

### Before Deployment

1. Select the VPS provider and region, register the production domain, and create a private container registry. Confirm the VPS meets the selected capacity plan.
2. Provision Ubuntu Server LTS. Apply security updates, create a non-root deployment account, use SSH keys, restrict SSH access, and enable a host firewall. Allow only required inbound traffic; expose HTTPS publicly and restrict administrative access. Do not expose PostgreSQL to the public internet.
3. Configure Cloudflare DNS for the VPS and configure Nginx to route HTTPS traffic to the Next.js frontend and Spring Boot API. Require HTTPS from the browser to Cloudflare and from Cloudflare to the origin; use Cloudflare Full (strict) mode with a valid origin certificate. Redirect HTTP to HTTPS and automate certificate renewal where applicable.
4. Create a production Docker Compose configuration for the frontend, backend, and PostgreSQL. Persist database data on a protected volume, keep services on a private container network, configure health checks and restart policies, and pin application images to immutable release tags or digests.
5. Store production credentials in the CI/CD secret store or a restricted host-side secret store. Inject them at deployment time; never put secrets in source control, container images, or build logs.

### Build, Promote, and Release

1. For each change, run the required static analysis, linting, tests, security checks, and builds. Stop the release if any required check fails.
2. Build and scan the container images once, then publish them to the private registry using an immutable identifier tied to the source revision.
3. Deploy the same image versions to Testing and then Staging. Run automated smoke tests and critical user-flow checks in each environment. Use payment-provider test mode for payment validation.
4. Obtain explicit production approval. Before changing the production database, verify a recent restorable backup and confirm the migration is compatible with the release. Run Flyway migrations once as a controlled deployment step; do not assume schema migrations can be automatically reversed.
5. Deploy the approved image versions to Production using Docker Compose. Confirm all containers become healthy and Nginx routes requests to the intended services.
6. Verify HTTPS, frontend and API health endpoints, database connectivity, authentication, and critical customer journeys. Verify third-party integrations without creating unintended live charges or shipments.

### Operations and Recovery

- Monitor application availability, API errors and latency, payment and order failures, database health, disk usage, and container restarts. Alert an identified operator when a critical threshold is exceeded.
- Back up PostgreSQL at least daily to encrypted storage outside the VPS. Protect deployment configuration and required media metadata as well. Define retention, recovery-point objective (RPO), and recovery-time objective (RTO), and regularly test restoration in an isolated environment.
- Keep the previous known-good image available. If health checks or smoke tests fail, stop promotion and redeploy the previous image when the database schema remains compatible. For incompatible schema changes or data corruption, follow the approved database recovery procedure; restoring a backup may lose writes made after that backup.
- Record the release identifier, approver, deployment time, migration version, verification results, and any recovery action. Restrict production access and audit administrative changes.

### Decisions Required Before Go-Live

- VPS provider, region, domain, and Cloudflare configuration.
- CI/CD provider, private container registry, and production approval owner.
- Secret storage mechanism and production access policy.
- Backup destination, retention period, RPO, RTO, and restore-test schedule.
- Business-approved availability objective and peak-load acceptance criteria; load-test the selected VPS against expected peak traffic and the API response-time target.
- Monitoring and alerting provider, thresholds, and on-call contact.
- Release and rollback method, including how schema changes remain compatible during rollback.

---

# 9. Monthly Operational Cost

## Fixed Costs

| Service | Monthly Cost |
|----------|-------------:|
| VPS | ₹800–₹2,000 |
| Cloudflare | Free |
| SSL | Free |
| Docker | Free |
| Nginx | Free |
| PostgreSQL | Free |
| Next.js | Free |
| Spring Boot | Free |

Estimated VPS Cost (not total operating cost)

₹800–₹2,000/month, based on the indicative estimate above. This excludes domain registration, backups, taxes, operational labor, and variable third-party charges.

---

## Variable Costs

| Service | Pricing Model |
|----------|---------------|
| Razorpay | Per Transaction |
| Shiprocket | Per Shipment |
| AWS SES | Per Email |
| Cloudinary | Free Until Limit |
| SMS Provider (Future) | Per SMS |
| WhatsApp API (Future) | Per Conversation |

---

# 10. Scaling Strategy

Start with the documented single-VPS deployment, accepting its availability limitation. Do not use monthly visitor counts alone as scaling thresholds.

Review resource usage, API latency, database performance, error rates, and peak-load test results. First optimize the application or scale the VPS vertically. Add a dedicated database, additional application instances, background processing, or a separate search service only when measurements or the approved availability objective require them.

---

# 11. Technology Introduction Gate

No additional infrastructure technology is required for Version 1. Evaluate an addition only when a measured requirement cannot be met adequately by the current stack, and document its cost, operational owner, security implications, and removal or rollback path.

---

# 12. Cost Optimization Principles

The platform shall follow these principles:

- Self-host whenever practical.
- Prefer open-source technologies.
- Minimize paid subscriptions.
- Avoid vendor lock-in.
- Upgrade infrastructure only when justified by measurable business needs.
- Prefer vertical scaling before horizontal scaling.
- Monitor infrastructure usage monthly.
- Introduce new technologies only after clear technical or business justification.

---

# 13. Final Recommendation

The selected architecture provides:

- Disciplined software engineering practices suited to the launch scope.
- Minimal recurring operational costs.
- Operational control of the self-managed application runtime and primary database.
- A stack suitable for AI-assisted development.
- Strong security and maintainability.
- A measured path to grow beyond the initial deployment.

The expected fixed operational cost for the initial production deployment is approximately **₹800–₹2,000 per month**, excluding payment gateway fees, shipping charges, email usage, and other transaction-based services.

This architecture is intentionally designed to maximize long-term flexibility while keeping the initial investment as low as possible.