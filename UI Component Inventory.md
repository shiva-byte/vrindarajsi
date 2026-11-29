# UI Component Inventory

Version: 1.0

---

# Purpose

This document defines every reusable UI component that may exist in the application.

Before creating a new component, developers and AI assistants must verify whether an existing component satisfies the requirement.

Duplicate components are prohibited.

---

# Component Classification

Components are grouped into six categories.

Foundation

↓

Layout

↓

Navigation

↓

Forms

↓

Commerce

↓

Feedback

↓

Admin

---

# 1. Foundation Components

These are the building blocks of the design system.

## Button

Variants

- Primary
- Secondary
- Outline
- Ghost
- Link
- Success
- Warning
- Danger

Sizes

- Small
- Medium
- Large
- Icon

States

- Default
- Hover
- Focus
- Active
- Disabled
- Loading

---

## IconButton

Support

- Tooltip
- Loading
- Disabled
- Badge

---

## Typography

Variants

- Display
- H1
- H2
- H3
- H4
- Body
- Small
- Caption
- Label

---

## Badge

Variants

- Success
- Warning
- Error
- Info
- Featured
- Sale
- New

---

## Avatar

Support

- Image
- Initials
- Status
- Sizes

---

## Divider

Horizontal

Vertical

---

## Spinner

Sizes

Small

Medium

Large

---

## Skeleton

Text

Image

Card

List

Table

Product Card

---

# 2. Layout Components

Container

Grid

Stack

Section

PageHeader

Card

Carousel

Drawer

Modal

Sidebar

Footer

Header

---

# 3. Navigation Components

Navbar

Breadcrumb

Tabs

Accordion

Pagination

Menu

Dropdown

Search Bar

Mega Menu

---

# 4. Form Components

Input

Password Input

Textarea

Select

Multi Select

Checkbox

Radio

Switch

Image Upload

Address Form

Search Input

Coupon Input

---

# 5. Commerce Components

Product Card

Product Gallery

Product Badge

Price

Discount Badge

Stock Indicator

Quantity Selector

Add to Cart Button

Wishlist Button

Review Stars

Review Card

Order Card

Order Timeline

Coupon Card

Shipping Card

Address Card

Collection Card

Category Card

---

# 6. Feedback Components

Alert

Toast

Banner

Empty State

Error State

Success State

Loading State

Confirmation Dialog

Progress Indicator

Retry Panel

---

# 7. Admin Components

Dashboard Card

Statistics Card

Data Table

Search Filter

Bulk Actions

Status Chip

Audit Timeline

Role Selector

CSV Import

CSV Export

Image Manager

---

# Component Creation Rules

Before creating a component:

✓ Search existing inventory

✓ Extend existing component if possible

✓ Create only if no reusable solution exists

Every reusable component must include:

- TypeScript types
- Tests
- Accessibility support
- Responsive behavior
- Design token usage
- Documentation

---

# Naming Convention

PascalCase

Examples

ProductCard

OrderSummary

CouponCard

AddressForm

WishlistButton

Avoid abbreviations.

---

# Deprecation Policy

Deprecated components shall not be deleted immediately.

They should:

- Be documented
- Be marked deprecated
- Include migration guidance
- Be removed only after all usages are migrated

---

# Acceptance Criteria

A new reusable component may only be added after architectural review confirming that no existing component can fulfill the same purpose.