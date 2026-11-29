# CSS Architecture & Styling Standards

## Purpose

This section defines the styling architecture and rules for the entire application.

The objective is to maintain a consistent, scalable, maintainable, and themeable design system.

Every UI component, page, and layout must follow these standards.

---

# 5.22.1 Styling Philosophy

Styling should be:

- Consistent
- Reusable
- Minimal
- Responsive
- Accessible
- Themeable
- Easy to maintain

The visual language should remain consistent across the entire platform.

---

# 5.22.2 Styling Technology

The project shall use:

- Tailwind CSS
- CSS Variables (Design Tokens)
- tailwind.config.ts
- clsx
- tailwind-merge

Custom CSS should only be written when Tailwind cannot achieve the desired result cleanly.

---

# 5.22.3 Design Token Policy

Every visual property used by a component must reference a design token. Token values are defined centrally in the global token source; component styles must not introduce their own raw values.

The following properties must never be hardcoded.

## Colors

❌ Forbidden

```css
color: #7B1E3A;
```

✅ Correct

```css
color: var(--color-primary);
```

or

```tsx
className="text-primary"
```

---

## Spacing

❌ Forbidden

```css
padding: 18px;
margin: 23px;
```

✅ Correct

```tsx
className="p-lg"
```

or

```css
padding: var(--space-lg);
```

---

## Border Radius

❌ Forbidden

```css
border-radius: 13px;
```

✅ Correct

```tsx
className="rounded-md"
```

---

## Shadows

❌ Forbidden

```css
box-shadow: 0 6px 20px rgba(...);
```

✅ Correct

```tsx
className="shadow-lg"
```

---

## Font Sizes

❌ Forbidden

```css
font-size: 27px;
```

✅ Correct

```tsx
className="text-heading-lg"
```

---

## Font Weight

❌ Forbidden

```css
font-weight: 630;
```

✅ Correct

```tsx
className="font-semibold"
```

---

## Animation

❌ Forbidden

```css
transition: 315ms;
```

✅ Correct

```css
transition: var(--motion-normal);
```

---

# 5.22.4 Tailwind Theme

The Tailwind theme must expose semantic design tokens instead of raw utility values.

Example

Colors

- primary
- secondary
- accent
- surface
- background
- border
- success
- warning
- danger
- muted

Spacing

- xs
- sm
- md
- lg
- xl
- 2xl
- 3xl

Typography

- display
- h1
- h2
- h3
- body
- caption

Radius

- sm
- md
- lg
- xl
- full

Shadow

- sm
- md
- lg
- xl

---

# 5.22.5 CSS Variables

Global design tokens shall be declared using CSS variables. The values below are illustrative and must be aligned with the approved brand palette before implementation.

Example

```css
:root {
	--color-primary: #a54b12;
	--color-secondary: #f5f0e8;
	--color-background: #ffffff;
	--color-surface: #ffffff;

	--space-xs: 0.25rem;
	--space-sm: 0.5rem;
	--space-md: 1rem;
	--space-lg: 1.5rem;
	--space-xl: 2rem;

	--radius-sm: 0.25rem;
	--radius-md: 0.5rem;
	--radius-lg: 0.75rem;

	--shadow-sm: 0 1px 2px rgb(0 0 0 / 0.08);
	--shadow-md: 0 4px 12px rgb(0 0 0 / 0.12);
	--shadow-lg: 0 8px 24px rgb(0 0 0 / 0.16);

	--motion-fast: 150ms;
	--motion-normal: 250ms;
	--motion-slow: 400ms;
}
```

The token source may define additional values for typography, breakpoints, opacity, and stacking order as required by the approved design system. No component shall redefine token values.

---

# 5.22.6 Component Styling

Every reusable component must use only approved design tokens.

Example

Product Card

Uses

- Primary Color
- Background Surface
- Shadow md
- Radius lg
- Space md
- Typography body

No component should define its own visual system.

---

# 5.22.7 Responsive Design

Use a mobile-first approach.

Breakpoints

- Mobile
- Tablet
- Laptop
- Desktop
- Wide Desktop

Avoid fixed widths whenever possible.

Prefer

- Grid
- Flexbox
- Responsive Containers

---

# 5.22.8 Layout Rules

Use CSS Grid for:

- Product Listing
- Dashboard
- Reports

Use Flexbox for:

- Navigation
- Forms
- Buttons
- Toolbars
- Card Content

Avoid nested flex layouts where grid provides a cleaner solution.

---

# 5.22.9 Z-Index Policy

Do not use arbitrary z-index values.

Approved tokens only.

Example

- dropdown
- sticky
- overlay
- modal
- toast
- tooltip

---

# 5.22.10 Animation Standards

Animations should enhance usability.

Allowed

- Fade
- Slide
- Scale
- Opacity

Avoid

- Bounce
- Shake
- Infinite Animation
- Flashing
- Excessive Motion

Animations should respect the user's reduced-motion preference.

---

# 5.22.11 Theme Scope

Version 1 ships with a single light theme. Do not add a theme switcher or dark-mode variants unless a later approved requirement calls for them. Keep colors centralized in design tokens so brand changes remain consistent.

---

# 5.22.12 CSS Quality Rules

Forbidden

- Inline Styles
- !important
- Hardcoded Colors
- Hardcoded Font Sizes
- Hardcoded Spacing
- Hardcoded Radius
- Magic Numbers
- Duplicate Styles
- Unused CSS

Required

- Semantic Tokens
- Responsive Utilities
- Accessible Contrast
- Consistent Spacing
- Reusable Components

---

# 5.22.13 Performance

The styling system should:

- Minimize CSS bundle size.
- Remove unused styles in production.
- Avoid duplicate utility generation.
- Optimize font loading.
- Avoid layout shifts.
- Load only required styles.

---

# 5.22.14 Acceptance Criteria

A component is considered complete only if:

✓ Uses approved design tokens.

✓ Contains no hardcoded visual values.

✓ Is fully responsive.

✓ Meets WCAG 2.2 AA requirements.

✓ Supports keyboard navigation.

✓ Contains no duplicate styling.

✓ Passes Lighthouse Accessibility score ≥95.

