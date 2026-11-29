# 3. Admin Portal & Business Operations

## 3.1 Overview

The Admin Portal supports the day-to-day operation of the single-brand storefront.

It should let authorized staff manage products, inventory, orders, promotions, and approved storefront content without requiring developer intervention for routine updates. Technical configuration remains developer-owned.

The interface should be intuitive, responsive, role-based, and optimized for operational efficiency.

---

# 3.2 Dashboard

The dashboard provides an operational summary. Each metric must show its reporting period and last-updated time; do not promise real-time data unless the underlying source supports it.

## KPIs

Today's Sales

Monthly Revenue

Orders Today

Pending Orders

Delivered Orders

Return Requests

Refunds

New Customers

Average Order Value

Inventory Alerts

Out of Stock Products

Top Selling Products

Recent Reviews

## Dashboard Widgets

Recent Orders

Low Stock Alerts

Pending Returns

Top Selling Products

Recent Activities

---

# 3.3 Product Management

Products are the most valuable business asset.

## Capabilities

Create Product

Edit Product

Archive Product

Duplicate Product

Preview Product

Unpublish Product

Bulk Update

Bulk Archive

CSV Import

CSV Export

---

## Product Information

General

- Name
- SKU
- Slug
- Short Description
- Detailed Description
- Fabric composition
- Set contents
- Fit and size guide
- Care instructions
- Print, pattern, and embellishment where applicable

Pricing

- MRP
- Selling Price
- Discount
- Tax

Inventory

- Stock
- Reserved
- Threshold

Variants

- Size
- Color
- Fabric

SEO

- Meta Title
- Meta Description
- URL

Media

- Images
- Videos

---

# 3.4 Category Management

Use a shallow, administrator-configurable category tree. Do not require unlimited category depth.

Example

Kurta Sets

↓

Anarkali Suits

Categories support

Image

Description

SEO

Sorting

Visibility

---

# 3.5 Collection Management

Collections are marketing-driven groups.

Examples

New Arrivals

Festive

Current Campaigns

Capabilities

Create

Edit

Schedule

Archive

Feature on Homepage

---

# 3.6 Inventory Management

Inventory should be managed per SKU Variant.

Track

Available Stock

Reserved Stock

Sold Stock

Returned Stock

Damaged Stock

Low Stock Threshold

Capabilities

Stock Adjustment

Bulk Update

Inventory History

Stock Audit

Low Stock Notifications

---

# 3.7 Order Management

Lifecycle

Pending

↓

Confirmed

↓

Packed

↓

Shipped

↓

Delivered

↓

Completed

Alternative States

Cancelled

Returned

Refunded
# 3.7 Order Management

Order lifecycle

Pending Payment → Confirmed → Processing → Shipped → Delivered → Completed

An order may be cancelled before fulfillment or move through a configured return workflow after delivery. Track payment and shipment states separately from the order state.

Payment states

Pending → Paid → Partially Refunded or Refunded

Failed payments remain unpaid and must not trigger fulfillment.

Shipment states and tracking events are supplied by the shipping provider and must not overwrite payment status.

Capabilities

View Orders

Update Status

Generate Invoice

Generate Shipping Label

Initiate Refund

Customer Communication

---

# 3.8 Customer Management

View

Customer Profile

Addresses

Orders

Returns

Reviews

Coupons Used

Capabilities

Search

Export

Customer exports require an authorized role and must follow data-minimization and privacy requirements.
Block Customer

Send Password Reset Link

---

# 3.9 Review Management

View Reviews

Approve

Reject

Hide

Feature Review

Reply to Customer

Only verified purchases can submit reviews.

---

# 3.10 Coupons & Promotions

Coupon Types

Percentage

Flat

Free Shipping

First Order

Collection Specific

Category Specific

Rules

Expiry

Usage Limit

Minimum Cart Value

Maximum Discount

Customer Eligibility

---

# 3.11 Homepage Management (CMS)

Admin should configure homepage without developer assistance.

Manage

Announcement Bar and Hero Banner

Initial Product Categories and Collections

Featured Products

Product Videos and Customer Reviews

Section Visibility

Section Ordering

---

# 3.12 Social and Video Content

Manage the product and styling videos shown on the storefront, captions or alt text, publication status, and links to official social channels. Use only owned or licensed media.

---

# 3.13 Policy and Content Pages

Allow authorized staff to update contact details, FAQs, and approved shipping, return, privacy, and terms content. Version or audit material policy changes.

---

# 3.14 Media Library

Central repository for all assets.

Support

Product Images

Product Videos

Campaign Banners

Capabilities

Folders

Search

Replace

Bulk Upload

Compression

Alt Text

Usage Tracking

---

# 3.15 Reports

Provide summary reports for sales, inventory, returns, coupons, customers, collections, and products. Support CSV export for operational reports. Do not include visitor or advertising analytics in this admin dashboard unless a separate analytics integration is approved.

---

# 3.16 User & Role Management

Roles

Store Admin

Catalog Manager

Order Manager

Capabilities

Create User

Assign Role

Deactivate User

Send Password Reset Link

Audit Activity

---

# 3.17 Settings

Store Information

Business Hours

Tax Configuration

Shipping Configuration

Payment Configuration

Email Templates

Return Window

Invoice Settings

Brand Assets

Social Media

Analytics IDs

---

# 3.18 Notifications

Admin Notifications

New Order

Low Stock

Failed Payment

Return Request

Refund Request

Customer Registration

Channels

Email

Future

WhatsApp

Push Notifications

---

# 3.19 Audit Logs

Every administrative action should be recorded.

Track

User

Timestamp

IP Address

Action

Old Value

New Value

Logs must be immutable.

Audit records must exclude passwords, tokens, payment credentials, and other secrets. Restrict access to audit logs, define a retention period, and handle IP addresses and other personal data according to the applicable privacy policy and law.

---

# 3.20 Operational Principles

No business operation should require direct database modification.

All administrative actions must be traceable.

Critical operations require confirmation.

Destructive operations should support recovery where feasible.

Role-based access must be enforced consistently.

---

# End of Part 3

Next Section

4. Technology Architecture

This section will define:

- Frontend Architecture
- Backend Architecture
- Folder Structure
- API Standards
- Database Design
- Authentication
- Authorization
- Integrations