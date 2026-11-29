# 2. Business Requirements & Customer Website

## 2.1 Business Overview

The website represents a cotton-led women's ethnic-wear brand. Every customer interaction should communicate comfort, clarity, trust, and contemporary Indian style.

The platform must provide an intuitive shopping experience from product discovery to order delivery while minimizing friction during the buying process.

Primary goals:

- Inspire customers through beautiful product presentation.
- Help customers quickly discover relevant products.
- Make checkout effortless.
- Build trust through transparency.
- Encourage repeat purchases.

---

# 2.2 Website Structure (Sitemap)

```

Homepage
│
├── Shop
│ ├── Anarkali Suits
│ ├── Kurta Sets
│ ├── Kurta-Palazzo Sets
│ ├── Kurtis
│ └── All Products
│
├── Collections
│ ├── New Arrivals
│ ├── Festive
│ └── Current Campaigns
│
├── About the Brand (optional)
├── Contact Us
├── FAQ
├── Shipping Policy
├── Return Policy
├── Privacy Policy
├── Terms & Conditions
├── Social and Editorial Content
│
├── Wishlist
├── Cart
├── Checkout
├── Login/Register
└── My Account

```

---

# 2.3 Homepage

The homepage is the primary product-discovery and campaign page.

It should create a strong first impression within the first few seconds.

## Sections

### Hero Banner

Purpose

Highlight the current collection, product category, or approved promotion.

Requirements

- Large high-quality image/video
- One clear primary CTA; a secondary CTA is optional
- Mobile-optimized media
- Admin configurable

---

### Featured Collections

Initial examples, managed as products and collections rather than hard-coded categories:

- New Arrivals
- Festive Collection
- Kurta Sets

Each collection card should display:

- Cover image
- Collection title
- Short description
- CTA

---

### Shop by Category

Display the initial product categories. Keep categories data-driven so the catalog can change without code changes.

Example

- Anarkali Suits
- Kurta Sets
- Kurta-Palazzo Sets
- Kurtis

---

### Featured Products

Show curated products selected by administrators.

Use a small, configurable set of in-stock products; do not impose a fixed maximum unless performance testing requires one.

Support

- Wishlist
- Add to Cart
- Quick add only when size/variant selection can be made clear before adding

---

### Product Video and Social Content

Allow short product or styling videos and links to the brand's social channels. Use only owned or licensed content, and provide captions or equivalent text for meaningful video information.

---

### Customer Reviews

Display genuine customer reviews with clear rating and moderation rules. Do not label a review as verified unless the purchase can be confirmed.

---

---

# 2.4 Navigation

Navigation must remain simple and consistent throughout the website.

Header includes

- Brand Logo
- Shop
- Collections
- Search
- Wishlist
- Cart
- Account

Behavior

Desktop

- Horizontal navigation

Tablet

- Collapsible menu

Mobile

- Hamburger menu
- Keep mobile navigation focused; use a sticky bottom bar only if usability testing shows it helps.

---

# 2.5 Product Listing Page

Purpose

Display products matching the selected category or collection.

Features

- Grid layout
- Product image
- Product name
- Price
- Discount
- Rating
- Wishlist
- Quick Add to Cart

Support

Sorting

- Newest
- Price Low to High
- Price High to Low
- Best Selling
- Customer Rating

Filtering

- Price
- Category
- Collection
- Color
- Size
- Fabric
- Occasion
- Availability

Pagination

Use accessible page-based pagination for the initial release. Add load-more behavior only if usability testing supports it.

---

# 2.6 Product Detail Page

The product page is the most important conversion page.

Every product should contain:

## Basic Information

- Product Name
- SKU
- Brand
- Rating
- Review Count

## Pricing

- MRP
- Selling Price
- Discount
- Tax Information

## Product Media

Support

- Multiple images
- Zoom
- Fabric close-up
- Lifestyle images
- Product video

## Variant Selection

Support

- Size
- Color

Variant selection should update

- Images
- Price
- Stock
- SKU

## Product Description

Include

- Fabric composition and care
- Garment type and set contents (for example, kurta, pant, and dupatta)
- Pattern, print, and embellishment where applicable
- Fit and size guide
- Occasion

Products with selectable sizes must include a size chart and garment measurements with clearly stated units. Display the components included in each set. Do not publish fabric-content, origin, fit, or care claims unless supplied or approved by the business.

## Delivery Information

Display

- Delivery estimate
- Shipping availability
- Return policy summary

## Related Products

Show

- Similar Products

---

# 2.7 Search

Search should be accessible from every page.

Search by

- Product Name
- SKU
- Collection
- Category
- Fabric

---

# 2.8 Wishlist

Customers should be able to

- Add products
- Remove products
- Move products to cart

Wishlist should synchronize across devices after login.

---

# 2.9 Shopping Cart

Display

- Product
- Variant
- Quantity
- Price
- Discount
- Shipping estimate
- Tax
- Coupon

Capabilities

- Increase quantity
- Decrease quantity
- Remove item

Business Rules

Quantity cannot exceed available inventory.

The displayed price, discount, tax, shipping charge, and order total must be calculated or verified by the backend at checkout. Never trust a price or discount submitted by the browser.

---

# 2.10 Checkout

Checkout should be completed with minimal steps.

Steps

1. Address
2. Delivery Method
3. Payment
4. Review Order
5. Confirmation

Support

Guest Checkout

Registered Customer Checkout

# 2.11 Customer Account

Customers can view and update their profile, addresses, order history, wishlist, and return requests. Provide secure password reset and account access flows; do not expose saved payment credentials to the application.

# 2.12 Social and Editorial Content

Support homepage product videos, simple styling/editorial content, and links to official social channels. A full blog publishing system is not required for Version 1.

---

# 2.13 Contact Us

Support

- Contact Form
- Email
- Phone
- Store Address (if applicable)
- Google Map (optional)

---

# 2.14 Footer

The footer should contain:

Quick Links

Customer Service

Policies

Collections

Categories

Social Media

Copyright

---

# 2.15 General Business Rules

- Products without inventory cannot be purchased.
- Discounted price must never exceed MRP.
- Customers may purchase as guests or registered users.
- Product prices include applicable tax information.
- Every order receives a unique order number.
- Customers must receive confirmation after successful payment.
- Returns are allowed only within the configured return window.
- Send transactional email for defined events such as account verification, order confirmation, shipment updates, and refunds. Send promotional email only with the customer's explicit consent and provide an unsubscribe mechanism.
- Mark an order as paid only after payment is confirmed by a verified provider response or signed webhook; a browser redirect alone is not proof of payment.
- Preserve the product name, SKU, selected variant, unit price, tax, and discount as an order-item snapshot so later catalog changes do not rewrite order history.
- Define whether inventory is reserved during checkout and when an expired or failed payment releases that reservation before implementation.
- Website must remain fully responsive across mobile, tablet, laptop, and desktop devices.

---

# End of Part 2

