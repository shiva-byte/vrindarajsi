# 4. Technology Architecture & Development Standards

## 4.1 Architecture Philosophy

The platform shall be designed as a **Modular Monolith**.

A Modular Monolith provides:

- Simpler deployment
- Easier debugging
- Lower infrastructure costs
- Faster development
- Easier maintenance
- Clear module boundaries

Keep domain modules separated behind explicit service interfaces for maintainability. The modular structure is not a commitment to split the application into separately deployed services.

---

# 4.2 Logical Application Architecture

This diagram shows the logical request and integration flow, not the physical hosting topology. See the Technology Stack, Infrastructure & Cost Analysis document for the Version 1 deployment topology and its single-VPS availability limitation.

                  Customer Browser
                    │
                  Next.js Web Application
                    │ REST API (HTTPS)
                  Spring Boot Backend API
                    ├── PostgreSQL
                    ├── Cloudinary (media storage and delivery)
                    ├── Razorpay (payments)
                    ├── Shiprocket (shipping)
                    ├── AWS SES (email)
                    └── Analytics services (as configured)

---

# 4.3 Technology Stack

## Frontend

Framework

Next.js

Language

TypeScript

Styling

Tailwind CSS

UI Components

shadcn/ui

Forms

React Hook Form

Validation

Zod

Icons

Lucide React

HTTP Client

Native Fetch API

Image Optimization

Next.js Image Component

---

## Backend

Language

Java 21

Framework

Spring Boot 3

Security

Spring Security

ORM

Hibernate / JPA

Validation

Jakarta Validation

Database Migration

Flyway

Build Tool

Maven

API

REST

Authentication

JWT + Refresh Token

Refresh tokens must be rotated and revocable. Logout must revoke the active refresh token; access-token expiry and revocation behavior must be documented as part of the authentication implementation.

---

## Database

PostgreSQL

Single primary database.

Normalized relational schema.

ACID compliant.

No replicas are planned for Version 1. Revisit only when measured load or an approved availability objective requires them.

### Core Commerce Data Invariants

- A Product has one or more Product Variants when size, color, or another selectable option affects the SKU, price, or stock. Each variant has a unique SKU.
- Product data supports category, collection, fabric composition, set contents, size chart and measurements, care instructions, pattern/embellishment, and owned or licensed media with alt text.
- Categories and collections are data-driven. Keep the initial category tree shallow; do not model multiple warehouses for Version 1.
- Inventory is tracked per variant. Stock adjustments are recorded, and concurrent checkout attempts must not sell more than the available quantity.
- A Cart line references a variant and quantity. The server recalculates current price, discounts, tax, shipping, and total at checkout.
- An Order stores immutable line-item snapshots including product name, SKU, selected variant, unit price, discount, and tax at purchase time.
- Payment and Shipment are separate records linked to an Order. Their provider references and statuses must not be conflated with the order lifecycle.
- Return Requests and Refunds are tracked separately from the original Order and Payment records.
- Store monetary amounts as integer minor units (paise for INR), never floating-point values. Confirm currency and tax rules before launch.
- Reviews marked verified must be linked to a completed order for the reviewed product.

---

## External Services

Payment

Razorpay

Shipping

Shiprocket

Email

AWS SES

Media

Cloudinary

Analytics

Optional: Google Analytics 4, subject to privacy and consent requirements.

Google Search Console is an optional site-owner tool, not a runtime backend dependency.

---

# 4.4 Backend Module Structure

Each business domain shall exist as an independent module.

Modules

Authentication

Customer

Product

Category

Collection

Inventory

Orders

Payments

Shipping

Coupons

Storefront Content

Reviews

Notifications

Reports

Every module shall expose only its public service interfaces.

No module may directly access another module's internal implementation.

---

# 4.5 API Design Standards

RESTful architecture shall be followed. Version customer and staff APIs under `/api/v1` and maintain an OpenAPI contract under `shared/openapi/`.

Core public resources

- `GET /api/v1/categories`
- `GET /api/v1/collections`
- `GET /api/v1/products?category=&collection=&size=&color=&fabric=&occasion=&availability=&page=`
- `GET /api/v1/products/{slug}`

Customer resources require authentication where they contain personal data; a customer may access only their own account, addresses, wishlist, carts, orders, and return requests.

Staff resources for products, variants, inventory, collections, orders, coupons, content, users, and reports require role-based authorization.

Checkout and integration rules

- The backend is authoritative for price, discount, tax, shipping, stock, and order total.
- Checkout/order creation must be idempotent so retries do not create duplicate orders or charges.
- Payment is confirmed only through a verified provider API response or signature-verified webhook. Webhook processing must be idempotent.
- Shipping status updates must be authenticated and idempotent; they must not alter payment status.
- Public product endpoints return only published products that are eligible for sale.

Example webhooks

- `POST /api/v1/webhooks/razorpay`
- `POST /api/v1/webhooks/delivery-status` (neutral URL required by Shiprocket webhook setup)
---

## API Response Format

Every API should return a consistent response.

Success

```json
{
  "success": true,
  "message": "Product created successfully.",
  "data": {}
}
```

Error

```json
{
  "success": false,
  "message": "Validation failed.",
  "errors": []
}
```

---

# 4.6 Folder Structure

## Frontend

```
src/

app/

components/

features/

hooks/

lib/

services/

types/

styles/

utils/

constants/
```

---

## Backend

```
src/main/java

config

controller

service

repository

entity

dto

mapper

exception

security

util

modules/
```

Each business module should encapsulate its own:

- Controller
- Service
- Repository
- DTOs
- Entities
- Mappers
- Validators

---

# 4.7 Coding Standards

## General

- Follow SOLID principles.
- Keep methods focused on a single responsibility.
- Avoid duplicate code.
- Prefer composition over inheritance.
- Write self-documenting code.
- Use meaningful names.

---

## Frontend

- Functional components only.
- TypeScript strict mode.
- Reusable components.
- Avoid unnecessary state.
- Mobile-first design.

---

## Backend

- Constructor injection only.
- Immutable DTOs where possible.
- Business logic belongs in services.
- Controllers should remain thin.
- Validate all inputs.

---

# 4.8 Authentication

Support

Email + Password

JWT Access Token

Refresh Token

Secure Logout

Password Reset

Email Verification

---

# 4.9 Authorization

Role-based access control.

Roles

Customer

Store Admin

Catalog Manager

Order Manager

Each API must verify permissions before processing requests.

Store Admin manages users and settings. Catalog Manager manages products, variants, categories, collections, promotions, and storefront content. Order Manager handles orders, shipments, return requests, and refunds with only the customer data needed for those tasks. Customer access is limited to the authenticated customer's own data.

---

# 4.10 Security Standards

Mandatory

HTTPS

Content Security Policy

HTTP Security Headers

Input Validation

Output Encoding

Parameterized Queries

Password Hashing

Rate Limiting

CSRF Protection (where applicable)

XSS Prevention

SQL Injection Prevention

OWASP Top 10 Compliance

No sensitive information should ever be exposed in API responses.

---

# 4.11 Accessibility Standards

Target

WCAG 2.2 AA

Requirements

Semantic HTML

Keyboard Navigation

ARIA Labels

Color Contrast

Focus Indicators

Screen Reader Support

Reduced Motion Support

Accessible Forms

Every new component must comply with these standards.

---

# 4.12 Performance Standards

Homepage

≤ 2.5 seconds

API Response

≤ 300 ms

Image Optimization

Mandatory

Lazy Loading

Mandatory

Code Splitting

Mandatory

Caching

Where appropriate

Target Lighthouse Score

95+

---

# 4.13 Logging & Monitoring

Log

Application Errors

Security Events

Payment Events

Order Lifecycle

Inventory Changes

Admin Activities

Do not log

Passwords

Tokens

Payment Details

Personal Sensitive Data

---

# 4.14 Deployment

Environment

Development

Testing

Staging

Production

Configuration must be externalized using environment variables.

No secrets should exist inside source code.

---

# 4.15 Future Scalability

Do not add infrastructure complexity based only on projected traffic. Before adding caching, background queues, a separate search service, database replicas, or additional application instances:

- Measure the relevant bottleneck or availability gap.
- Load-test against expected peak traffic and the approved response-time objective.
- Compare the proposed change with simpler options such as query or application optimization and vertical scaling.
- Document operational ownership, security impact, and recurring cost.

Keep the Version 1 deployment a modular monolith unless an approved architecture decision changes that scope.

---

# End of Part 4

Next Section

5. UI/UX Design System & User Experience Standards