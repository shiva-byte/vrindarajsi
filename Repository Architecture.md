# Repository Architecture

**Document Version:** 1.0

---

# Purpose

This document defines the repository structure, module boundaries, naming conventions, dependency rules, and file organization for the project.

Its objectives are:

- Maintain a clean and scalable codebase.
- Enable AI to place new files correctly.
- Prevent architectural drift.
- Reduce duplicate implementations.
- Improve discoverability.
- Enforce separation of concerns.

This document is mandatory for all contributors.

---

# Repository Layout

```
rangnavi/

├── docs/
├── frontend/
├── backend/
├── infrastructure/
├── scripts/
├── shared/
├── .github/
├── .husky/
├── docker/
├── .env.example
├── docker-compose.yml
├── README.md
├── LICENSE
└── CONTRIBUTING.md
```

---

# Repository Responsibilities

## docs

Contains all architectural, business, API, engineering and deployment documentation.

Never store generated assets here.

---

## frontend

Contains the complete Next.js application.

No backend code is allowed.

---

## backend

Contains the Spring Boot application.

No frontend code is allowed.

---

## infrastructure

Infrastructure as Code.

Examples

Docker

Nginx

Terraform (Future)

GitHub Actions

Deployment Scripts

---

## shared

Contains shared resources that are technology-independent.

Examples

API Specifications

OpenAPI Documents

JSON Schemas

Shared Constants

Email Templates

---

## scripts

Contains development and automation scripts.

Examples

Database Seed

Backup

Migration Helpers

Image Optimization

Build Helpers

---

# Frontend Architecture

```
frontend/

├── public/
├── src/
│   ├── app/
│   ├── components/
│   ├── features/
│   ├── hooks/
│   ├── lib/
│   ├── services/
│   ├── providers/
│   ├── stores/
│   ├── types/
│   ├── constants/
│   ├── utils/
│   ├── styles/
│   ├── assets/
│   └── middleware.ts
├── package.json
└── next.config.ts
```

---

# Frontend Folder Responsibilities

## app/

Contains all routes.

Only routing logic belongs here.

Business logic is prohibited.

---

## components/

Reusable UI components.

Never place business-specific components here.

Example

Button

Input

Modal

Badge

Avatar

---

## features/

Contains business features.

Example

product/

cart/

checkout/

orders/

wishlist/

authentication/

Each feature owns its:

Components

Hooks

Services

Types

Validation

Tests

---

## hooks/

Reusable custom React hooks.

Examples

useDebounce

useInfiniteScroll

useMediaQuery

Do not place feature-specific hooks here.

---

## services/

HTTP communication only.

Business logic is prohibited.

Example

ProductApi

OrderApi

CustomerApi

---

## lib/

Framework integrations.

Examples

Fetch Configuration

Authentication Helpers

Utility Libraries

---

## providers/

React Providers.

Examples

Authentication Provider

---

## stores/

Global application state.

Global state should be minimal.

Do not store server state here.

---

## utils/

Pure utility functions.

No React code.

No API calls.

No business logic.

---

## constants/

Application constants.

Examples

Routes

Regex

Messages

Configuration Keys

Never hardcode repeated values.

---

## types/

Shared TypeScript interfaces.

Do not duplicate interfaces.

---

## styles/

Global styles only.

Examples

fonts.css

globals.css

tokens.css

No component-specific styling.

---

# Backend Architecture

```
backend/

src/

main/

java/

config/

modules/

common/

security/

exception/

util/

resources/

test/
```

---

# Module Structure

Every module follows the same structure.

Example

```
modules/

product/

controller/

service/

repository/

entity/

dto/

mapper/

validator/

specification/

event/

listener/

config/
```

---

# Module Rules

Modules communicate through public service interfaces.

Direct repository access across modules is prohibited.

Example

Order module

↓

ProductService

↓

NOT

↓

ProductRepository

---

# Common Module

Contains reusable backend utilities.

Examples

Exceptions

Base Entities

Auditing

Constants

Utilities

Annotations

---

# Dependency Direction

Allowed

```
Controller

↓

Service

↓

Repository

↓

Database
```

Forbidden

Repository

↓

Controller

Controller

↓

Repository

Entity

↓

Controller

---

# Shared Resources

The following must be centralized.

Constants

Enums

Validation Messages

Regex

Configuration Keys

Error Codes

API Response Objects

---

# File Naming Conventions

## Frontend

PascalCase

Components

ProductCard.tsx

CheckoutForm.tsx

WishlistButton.tsx

camelCase

Hooks

useCart.ts

useWishlist.ts

Utilities

formatPrice.ts

generateSlug.ts

---

## Backend

Classes

PascalCase

ProductService

OrderController

PaymentService

Methods

camelCase

Variables

camelCase

Packages

lowercase

---

# Import Rules

Allowed

Feature

↓

Shared Components

↓

Utilities

Forbidden

Feature A

↓

Feature B Internal Files

Instead expose a public API.

---

# Barrel Exports

Each folder should expose an index.ts.

Example

```
Button/

Button.tsx

Button.types.ts

index.ts
```

Avoid deep relative imports.

Preferred

```
import { Button } from "@/components";
```

Instead of

```
import Button from "../../../components/Button/Button";
```

---

# Assets

Images

```
assets/images/
```

Icons

```
assets/icons/
```

Fonts

```
assets/fonts/
```

Never place assets randomly.

---

# Environment Variables

Frontend

```
NEXT_PUBLIC_* for values that are safe to expose to the browser
```

Backend

```
SPRING_* for Spring Boot configuration; use the framework's environment-variable naming rules
```

Server-only secrets must never use the NEXT_PUBLIC_ prefix or be committed to source control.

---

# Tests

Frontend

```
Component.test.tsx
```

Backend

```
ServiceTest.java

ControllerTest.java

RepositoryTest.java
```

Tests should be located next to the implementation where practical.

---

# Documentation

Every module should include a README.md describing:

Purpose

Responsibilities

Public Interfaces

Dependencies

Known Limitations

---

# AI Repository Rules

Before generating code, AI must determine:

1. Which module owns the feature?

2. Does a reusable component already exist?

3. Does a reusable service already exist?

4. Does the repository already contain a similar implementation?

5. Is the new file placed in the correct folder?

6. Does the implementation violate module boundaries?

7. Can existing utilities be reused?

AI must never duplicate functionality that already exists.

---

# Acceptance Criteria

The repository architecture is considered compliant when:

✓ Folder structure follows this document.

✓ Module boundaries are respected.

✓ No circular dependencies exist.

✓ No duplicate utilities exist.

✓ No duplicate components exist.

✓ Shared resources are centralized.

✓ Naming conventions are followed.

✓ Tests accompany new functionality.

✓ Documentation is updated.

✓ Imports respect dependency rules.

---

# Final Principle

A developer or AI assistant should be able to locate any file within the repository in less than 30 seconds.

If the correct location of a file is ambiguous, the repository architecture should be improved rather than introducing another arbitrary folder.