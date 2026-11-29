# 4.16 Engineering Standards & Project Constitution

This section defines the mandatory engineering standards for the project.

Every developer, AI coding assistant, and contributor must follow these standards. These rules are non-negotiable unless explicitly approved through architectural review.

---

# 4.16.1 Approved Technology Stack

The following technologies are approved for Version 1.

## Frontend

| Purpose | Technology |
|----------|------------|
| Framework | Next.js (App Router) |
| Language | TypeScript |
| Styling | Tailwind CSS |
| UI Components | shadcn/ui |
| Forms | React Hook Form |
| Schema Validation | Zod |
| Icons | Lucide React |
| Package Manager | pnpm |
| Linting | ESLint |
| Formatting | Prettier |

Only these technologies should be used unless a strong architectural reason exists.

---

## Backend

| Purpose | Technology |
|----------|------------|
| Language | Java 21 |
| Framework | Spring Boot 3 |
| Security | Spring Security |
| ORM | Spring Data JPA + Hibernate |
| Database Migration | Flyway |
| Object Mapping | MapStruct |
| Validation | Jakarta Validation |
| Build Tool | Maven |
| Testing | JUnit 5 + Mockito |

---

## Database

PostgreSQL shall be the primary relational database.

All database schema changes must be managed through Flyway migrations.

Manual database modifications are prohibited.

---

## External Integrations

| Purpose | Service |
|----------|---------|
| Payment Gateway | Razorpay |
| Shipping | Shiprocket |
| Image Storage | Cloudinary |
| Email Service | AWS SES |
| Analytics | Google Analytics 4 (optional; enable only with approved privacy and consent handling) |
| Search Console | Google Search Console (optional operational tool) |

---

# 4.16.2 Dependency Policy

Dependencies should be kept to the minimum required.

Before adding any new dependency, verify that:

- The functionality is not already provided by the framework.
- The dependency is actively maintained.
- It has a permissive license.
- It has good community support.
- It does not significantly increase bundle size.

Avoid introducing multiple libraries that solve the same problem.

---

# 4.16.3 Design Token Policy

All visual styling must be implemented using centralized design tokens.

Hardcoded visual values are prohibited.

The following must never be hardcoded inside components:

- Colors
- Font Sizes
- Font Weights
- Border Radius
- Shadows
- Animation Duration
- Spacing
- Breakpoints
- Z-Index Values
- Opacity Values

Example (Incorrect)

```css
background: #7B1E3A;
padding: 18px;
border-radius: 14px;
```

Example (Correct)

```css
background: var(--color-primary);
padding: var(--space-lg);
border-radius: var(--radius-md);
```

---

# 4.16.4 Tailwind Configuration

Tailwind should be configured to use project design tokens.

Example class names:

- bg-primary
- bg-secondary
- bg-accent
- text-primary
- text-muted
- rounded-md
- rounded-lg
- shadow-sm
- shadow-lg

Default Tailwind utility values should not be referenced directly in reusable components unless they map to approved design tokens.

---

# 4.16.5 Design Tokens

The design system shall expose the following tokens.

## Colors

- Primary
- Secondary
- Accent
- Background
- Surface
- Border
- Success
- Warning
- Error
- Muted

## Typography

- Display
- Heading 1
- Heading 2
- Heading 3
- Body
- Caption
- Button

## Spacing

- xs
- sm
- md
- lg
- xl
- 2xl
- 3xl

## Border Radius

- sm
- md
- lg
- xl
- full

## Shadows

- sm
- md
- lg
- xl

## Motion

- fast
- normal
- slow

---

# 4.16.6 Component Standards

Every reusable component must:

- Use design tokens.
- Be fully typed.
- Support keyboard navigation.
- Support accessibility requirements.
- Avoid duplicated logic.
- Avoid duplicated styling.
- Be responsive.
- Include loading and disabled states where applicable.

Reusable components should be preferred over creating new components.

---

# 4.16.7 Naming Conventions

Use clear and descriptive names.

Examples:

Components

- ProductCard
- ProductGallery
- ProductPrice
- CheckoutSummary

Services

- ProductService
- OrderService
- PaymentService

Repositories

- ProductRepository
- CustomerRepository

Avoid abbreviations unless universally accepted.

---

# 4.16.8 Constants & Enumerations

Magic strings are prohibited.

Magic numbers are prohibited.

Examples:

Instead of

```java
if(role.equals("ADMIN"))
```

Use

```java
UserRole.ADMIN
```

Instead of

```java
status.equals("DELIVERED")
```

Use

```java
OrderStatus.DELIVERED
```

Common enumerations include:

- UserRole
- OrderStatus
- PaymentStatus
- InventoryStatus
- CouponType
- NotificationType
- ProductVisibility
- ReturnStatus

Application constants should be centralized.

---

# 4.16.9 Configuration Management

Application configuration must be environment-based.

Examples include:

- Database URLs
- API Keys
- JWT Secrets
- Payment Gateway Keys
- Cloud Storage Credentials
- Email Credentials
- Analytics IDs

Sensitive configuration must never be committed to source control.

---

# 4.16.10 Code Quality Rules

Every contribution must satisfy the following:

- No compiler warnings.
- No linting errors.
- No unused imports.
- No duplicated code.
- No commented-out production code.
- No TODO statements without associated work items.
- No dead code.
- No hardcoded business values.

---

# 4.16.11 Accessibility Requirements

Every UI component must:

- Be keyboard accessible.
- Have visible focus indicators.
- Support screen readers.
- Use semantic HTML.
- Meet WCAG 2.2 AA contrast requirements.
- Respect reduced motion preferences.

Accessibility testing is mandatory before release.

---

# 4.16.12 AI Code Generation Rules

AI-generated code must:

- Follow SOLID principles.
- Respect modular architecture.
- Reuse existing components whenever possible.
- Prefer composition over inheritance.
- Do not introduce microservices in Version 1. Any future extraction of a module requires measurable need and architectural review.
- Generate production-ready implementations.
- Avoid placeholder logic.
- Include appropriate validation.
- Include meaningful error handling.
- Include unit tests for business logic.
- Follow project naming conventions.
- Never introduce unnecessary dependencies.

Every AI-generated contribution should be reviewed against this constitution before acceptance.