# Property Management Mini Program UI Design Specification v2.0

> Liquid Glassmorphism + Organic Modernism Design System

---

## Table of Contents

1. [Design Philosophy](#1-design-philosophy)
2. [Design Principles](#2-design-principles)
3. [Color System](#3-color-system)
4. [Typography](#4-typography)
5. [Spacing & Radius](#5-spacing--radius)
6. [Shadow System](#6-shadow-system)
7. [Component Specifications](#7-component-specifications)
8. [Page Layouts](#8-page-layouts)
9. [Animation & Interactions](#9-animation--interactions)
10. [Implementation Guide](#10-implementation-guide)

---

## 1. Design Philosophy

### 1.1 Design Direction

**Style Positioning**: "Liquid Glassmorphism + Organic Modernism"

Incorporating the most popular design trends from 2024-2025:
- **Liquid Glass**: Softer and more fluid than traditional glassmorphism
- **Organic Curves**: Replacing sharp corners with superellipse and continuous curves
- **Micro-gravity Animations**: Light, elastic interaction animations
- **Deep Gradients**: Multi-layered, depth-rich color transitions

### 1.2 Design Goals

| Goal | Description |
|------|-------------|
| **Professional** | Aligns with B-end management tool positioning, conveying trustworthiness |
| **Approachable** | Breaks away from cold traditional management systems, adds warmth |
| **Modern** | At the forefront of design trends, showcasing technological advancement |
| **Consistent** | Unified visual language throughout the app, reducing cognitive load |

### 1.3 Core Memorability

**"Flowing Information Cards"** — All information is carried on liquid-textured glass cards, connected by smooth animated transitions between cards, creating a lightweight, organized, and warm management space.

### 1.4 Design Style Comparison

| Dimension | Traditional Design | v2.0 New Design |
|-----------|-------------------|-----------------|
| Background | Solid color / Simple gradient | Deep ocean blue multi-layer gradient |
| Cards | Pure white / Light gray | Liquid glass semi-transparent effect |
| Radius | Standard 8-16rpx | Superellipse 24-40rpx |
| Shadows | Simple projection | Multi-layer soft shadows + inner glow |
| Animations | Linear transitions | Elastic gravity animations |
| Icons | Monochrome linear | Gradient colors + Emoji symbols |

---

## 2. Design Principles

### 2.1 Five Core Principles

#### 1. Consistency
Unified visual language throughout the application. Same components maintain consistent behavior across different pages, establishing user cognitive models.

#### 2. Hierarchy
Establish clear visual hierarchy through shadows, transparency, and colors, guiding user attention to important information.

#### 3. Feedback
Every interaction has immediate, clear visual feedback, letting users perceive that their actions have been received by the system.

#### 4. Restraint
Avoid over-decoration, keep interfaces simple and professional. Content takes precedence over decoration, function over form.

#### 5. Accessibility
Ensure sufficient contrast (WCAG 4.5:1), touch areas (≥88rpx), supporting access for all users.

### 2.2 Design Checklist

- [ ] All cards use unified glass effects
- [ ] Buttons have clear pressed states (scale 0.96)
- [ ] Text contrast meets WCAG 4.5:1 standard
- [ ] Lists have staggered entrance animations
- [ ] Pages have smooth transition effects
- [ ] Icon styles are unified (Emoji + CSS)
- [ ] Colors follow semantic usage (success green, warning orange, error red)
- [ ] Touch areas are no less than 88rpx
- [ ] Supports dark mode adaptation
- [ ] Adapts to safe areas (notch, gesture bar)

---

## 3. Color System

### 3.1 Brand Colors

```scss
// Core brand gradient - Deep Ocean Blue
$brand-deep: #1E3A8A;      // Deep sea blue - for dark headers
$brand-primary: #3B82F6;   // Primary blue - main action color
$brand-light: #60A5FA;     // Sky blue - gradient helper
$brand-glow: #93C5FD;      // Glow blue - halo effects

// Brand gradients
$gradient-brand: linear-gradient(135deg, #1E3A8A 0%, #3B82F6 50%, #60A5FA 100%);
$gradient-brand-soft: linear-gradient(180deg, rgba(59, 130, 246, 0.15) 0%, rgba(59, 130, 246, 0.05) 100%);
```

### 3.2 Functional Colors

| Type | Dark | Main | Light | Background Opacity |
|------|------|------|-------|-------------------|
| **Success** | #059669 | #10B981 | #6EE7B7 | rgba(16, 185, 129, 0.12) |
| **Warning** | #D97706 | #F59E0B | #FCD34D | rgba(245, 158, 11, 0.12) |
| **Error** | #DC2626 | #EF4444 | #FCA5A5 | rgba(239, 68, 68, 0.12) |
| **Info** | #4B5563 | #6B7280 | #9CA3AF | rgba(107, 114, 128, 0.12) |

### 3.3 Neutral Colors

```scss
// Page backgrounds - Warm gray tones
$bg-primary: #F8FAFC;      // Main background
$bg-secondary: #F1F5F9;    // Secondary background (filter bar, input)
$bg-tertiary: #E2E8F0;     // Third level background (divider, border)

// Text colors
$text-primary: #0F172A;    // Primary text - deep slate
$text-secondary: #475569;  // Secondary text
$text-tertiary: #94A3B8;   // Helper text (time, description)
$text-inverse: #FFFFFF;    // Inverse text (on dark backgrounds)

// Glass effects
$glass-white: rgba(255, 255, 255, 0.75);
$glass-white-soft: rgba(255, 255, 255, 0.5);
$glass-border: rgba(255, 255, 255, 0.6);
```

### 3.4 Color Usage Guidelines

#### Background Usage
- **Page Background**: `$bg-primary` (#F8FAFC)
- **Card Background**: Glass effect (rgba + backdrop-filter)
- **Header Background**: Brand gradient ($gradient-brand)
- **Filter Bar Background**: `$bg-secondary` (#F1F5F9)

#### Text Usage
- **Title/Primary Text**: `$text-primary`
- **Body/Description**: `$text-secondary`
- **Helper Text**: `$text-tertiary`
- **On Dark Background**: `$text-inverse`

#### Status Color Usage
- **Success/Completed**: Green family (#10B981)
- **Warning/Pending**: Orange family (#F59E0B)
- **Error/Urgent**: Red family (#EF4444)
- **In Progress/Info**: Blue family (#3B82F6)

---

## 4. Typography

### 4.1 Font Selection

```scss
// Font stack
$font-family-base: 'PingFang SC', 'Noto Sans SC', -apple-system, BlinkMacSystemFont, sans-serif;
$font-family-mono: 'SF Mono', 'Monaco', 'Consolas', monospace;
```

### 4.2 Type Scale

| Level | Size | Usage |
|-------|------|-------|
| **Hero** | 56rpx | Extra large title (login page logo) |
| **Display** | 48rpx | Display title (KPI values) |
| **Headline** | 40rpx | Page title |
| **Title-1** | 36rpx | Level 1 title |
| **Title-2** | 32rpx | Level 2 title (card title) |
| **Title-3** | 28rpx | Level 3 title (list item title) |
| **Body** | 28rpx | Body text |
| **Body-Small** | 26rpx | Small body text |
| **Caption** | 24rpx | Caption text |
| **Micro** | 22rpx | Micro text (badges, labels) |

### 4.3 Font Weight

```scss
$weight-regular: 400;   // Body text
$weight-medium: 500;    // Buttons, labels
$weight-semibold: 600;  // Titles, emphasis
$weight-bold: 700;      // Large titles, values
```

### 4.4 Line Height

```scss
$leading-tight: 1.25;    // Titles
$leading-normal: 1.5;    // Body
$leading-relaxed: 1.75;  // Paragraphs
```

---

## 5. Spacing & Radius

### 5.1 Spacing System

Based on 8rpx base unit:

```scss
$space-1: 8rpx;      // Tight spacing (icon padding)
$space-2: 16rpx;     // Small spacing (component inner)
$space-3: 24rpx;     // Medium spacing (card padding)
$space-4: 32rpx;     // Large spacing (page margins)
$space-5: 40rpx;     // Extra large spacing
$space-6: 48rpx;     // Section spacing
$space-8: 64rpx;     // Large section spacing
```

### 5.2 Page Margins

```scss
$page-padding-x: 32rpx;  // Horizontal margin
$page-padding-y: 24rpx;  // Vertical margin
```

### 5.3 Border Radius System

```scss
$radius-sm: 12rpx;       // Small radius - buttons, tags
$radius-md: 16rpx;       // Medium radius - inputs, small cards
$radius-lg: 24rpx;       // Large radius - cards
$radius-xl: 32rpx;       // Extra large radius - large cards, modals
$radius-2xl: 40rpx;      // 2x radius - special cards
$radius-full: 9999rpx;   // Full radius - pill buttons
```

### 5.4 Squircle Effect

Use percentage radius for iOS-style continuous curvature:

```scss
border-radius: 30%;  // Squircle shape
```

---

## 6. Shadow System

### 6.1 Base Shadows

```scss
// Soft shadows
$shadow-sm: 0 2rpx 8rpx rgba(0, 0, 0, 0.04);
$shadow-md: 0 4rpx 16rpx rgba(0, 0, 0, 0.06);
$shadow-lg: 0 8rpx 32rpx rgba(0, 0, 0, 0.08);
$shadow-xl: 0 16rpx 48rpx rgba(0, 0, 0, 0.12);
```

### 6.2 Brand Glow

```scss
$shadow-glow-sm: 0 0 20rpx rgba(59, 130, 246, 0.3);
$shadow-glow-md: 0 0 40rpx rgba(59, 130, 246, 0.25);
```

### 6.3 Composite Shadows (Glass Cards)

```scss
$shadow-glass:
  0 4rpx 24rpx rgba(0, 0, 0, 0.05),    // Outer shadow
  inset 0 1rpx 0 rgba(255, 255, 255, 0.8);  // Inner glow
```

---

## 7. Component Specifications

### 7.1 Liquid Card

**Design Features**:
- Extra large radius (24-32rpx)
- Continuous curvature borders
- Multi-layer glass effect
- Floating shadows

**SCSS Implementation**:

```scss
@mixin liquid-card {
  background: linear-gradient(135deg,
    rgba(255, 255, 255, 0.9) 0%,
    rgba(255, 255, 255, 0.75) 100%
  );
  backdrop-filter: blur(40rpx);
  -webkit-backdrop-filter: blur(40rpx);
  border-radius: $radius-xl;
  border: 1rpx solid rgba(255, 255, 255, 0.7);
  box-shadow:
    0 4rpx 24rpx rgba(0, 0, 0, 0.05),
    inset 0 1rpx 0 rgba(255, 255, 255, 0.8);
}

.liquid-card {
  @include liquid-card;
  padding: $card-padding-lg;
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.3s ease;

  &:active {
    transform: scale(0.96);
    box-shadow: $shadow-md;
  }
}
```

### 7.2 Bubble Button

**Design Features**:
- Pill shape (fully rounded)
- Soft gradient background
- Floating glow effect
- Click ripple animation

**Variants**:

| Variant | Background | Usage |
|---------|------------|-------|
| **Primary** | Brand gradient | Primary actions |
| **Secondary** | $bg-secondary | Secondary actions |
| **Ghost** | Transparent + border | Helper actions |
| **Floating** | Brand gradient + circle | Floating action button |

**SCSS Implementation**:

```scss
.bubble-btn {
  height: 80rpx;
  padding: 0 48rpx;
  border-radius: $radius-full;
  font-weight: $weight-semibold;
  font-size: $text-body;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);

  &--primary {
    background: $gradient-brand;
    color: $text-inverse;
    box-shadow: 0 8rpx 24rpx rgba(59, 130, 246, 0.35);

    &:active {
      transform: scale(0.96);
      box-shadow: 0 4rpx 12rpx rgba(59, 130, 246, 0.25);
    }
  }

  &--floating {
    width: 112rpx;
    height: 112rpx;
    padding: 0;
    border-radius: 50%;
    box-shadow: 0 8rpx 32rpx rgba(59, 130, 246, 0.4);
  }
}
```

### 7.3 Status Badge

**Design Features**:
- Dot + text combination
- Soft background color
- Micro animation (breathing effect)

**Types**:

| Type | Background | Text Color |
|------|------------|------------|
| Success | rgba(16, 185, 129, 0.12) | #10B981 |
| Warning | rgba(245, 158, 11, 0.12) | #F59E0B |
| Error | rgba(239, 68, 68, 0.12) | #EF4444 |
| Primary | rgba(59, 130, 246, 0.12) | #3B82F6 |

**SCSS Implementation**:

```scss
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 20rpx;
  border-radius: $radius-full;
  font-size: $text-micro;
  font-weight: $weight-medium;

  &::before {
    content: '';
    width: 16rpx;
    height: 16rpx;
    border-radius: 50%;
    animation: pulse 2s ease-in-out infinite;
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.7; transform: scale(0.9); }
}
```

### 7.4 Metric Card

**Design Features**:
- Large number display
- Trend indicator
- Glass background
- Hover micro-lift

**SCSS Implementation**:

```scss
.metric-card {
  @include liquid-card;
  padding: 24rpx;
  position: relative;
  overflow: hidden;

  &__value {
    font-size: $text-display;
    font-weight: $weight-bold;
    color: var(--text-primary);
    font-family: $font-mono;
  }

  &__label {
    font-size: $text-caption;
    color: var(--text-tertiary);
    margin-top: 8rpx;
  }

  &__trend {
    position: absolute;
    top: 20rpx;
    right: 20rpx;
    font-size: $text-caption;
    font-weight: $weight-semibold;
    padding: 4rpx 12rpx;
    border-radius: 20rpx;

    &--up {
      color: var(--success);
      background: rgba(16, 185, 129, 0.1);
    }
  }
}
```

### 7.5 Todo Item Card

**Design Features**:
- Left colored indicator bar (gradient)
- Glass background
- Icon + content + badge
- Press feedback

**SCSS Implementation**:

```scss
.todo-item {
  @include liquid-card;
  border-radius: $radius-lg;
  padding: 24rpx;
  display: flex;
  align-items: center;
  gap: 16rpx;
  position: relative;
  overflow: hidden;

  &__indicator {
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 6rpx;
    border-radius: $radius-lg 0 0 $radius-lg;

    &--urgent {
      background: linear-gradient(180deg, var(--error) 0%, var(--error-light) 100%);
    }
    &--normal {
      background: linear-gradient(180deg, var(--brand-primary) 0%, var(--brand-light) 100%);
    }
  }
}
```

---

## 8. Page Layouts

### 8.1 Home Dashboard

#### Layout Structure

```
┌─────────────────────────────────────────┐
│  Liquid Glass Header (200rpx)           │
│  ├─ Deep ocean blue gradient            │
│  ├─ Decorative glow patterns            │
│  ├─ User greeting                       │
│  └─ Avatar + date                        │
├─────────────────────────────────────────┤
│  KPI Metrics Area                        │
│  ├─ 2x2 grid (negative margin overlap)  │
│  ├─ Liquid glass cards                  │
│  └─ Metrics + trends                    │
├─────────────────────────────────────────┤
│  Quick Actions Area                      │
│  ├─ 2 rows x 4 columns grid             │
│  ├─ Emoji icons + gradient bg           │
│  └─ Glass buttons                       │
├─────────────────────────────────────────┤
│  Todo Items Area                         │
│  ├─ Pill filter tabs                    │
│  ├─ Todo list (liquid cards)            │
│  └─ Left gradient indicators            │
├─────────────────────────────────────────┤
│  TabBar (Glass effect)                  │
└─────────────────────────────────────────┘
```

#### Visual Specifications

**Header Area**:
```scss
.liquid-header {
  background: linear-gradient(165deg,
    #1E3A8A 0%,
    #3B82F6 40%,
    #60A5FA 100%
  );
  border-radius: 0 0 48px 48px;
  padding: 40px 20px 80px;

  // Decorative glow
  &::before {
    content: '';
    position: absolute;
    top: -100px;
    right: -50px;
    width: 300px;
    height: 300px;
    background: radial-gradient(circle,
      rgba(255, 255, 255, 0.15) 0%,
      transparent 60%
    );
  }
}
```

**KPI Card Grid**:
```scss
.kpi-container {
  margin: -50px 16px 24px;  // Negative margin overlaps header
  position: relative;
  z-index: 10;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}
```

### 8.2 List Page

#### Layout Structure

```
┌─────────────────────────────────────────┐
│  Top Navigation Bar                      │
├─────────────────────────────────────────┤
│  Search Bar (Rounded input)             │
├─────────────────────────────────────────┤
│  Filter Tabs (Horizontal scroll)        │
├─────────────────────────────────────────┤
│  List Content Area                       │
│  ├─ Pull-to-refresh indicator           │
│  ├─ Liquid glass card list              │
│  │  ├─ Left gradient indicators         │
│  │  ├─ Status badges                    │
│  │  └─ Action buttons                   │
│  └─ Load more                           │
├─────────────────────────────────────────┤
│  TabBar                                  │
└─────────────────────────────────────────┘
```

#### Filter Tab Styles

```scss
.filter-bar {
  display: flex;
  gap: 8rpx;
  padding: 12rpx 32rpx;
  overflow-x: auto;

  &__item {
    padding: 12rpx 28rpx;
    border-radius: $radius-full;
    font-size: $text-caption;
    font-weight: $weight-medium;
    color: $text-secondary;
    background: $bg-secondary;
    white-space: nowrap;
    transition: all 0.25s ease;

    &--active {
      background: $brand-primary;
      color: $text-inverse;
      box-shadow: 0 4rpx 16rpx rgba(59, 130, 246, 0.3);
    }
  }
}
```

### 8.3 Detail Page

#### Layout Structure

```
┌─────────────────────────────────────────┐
│  Dark Gradient Header                    │
│  ├─ Navigation bar                       │
│  ├─ Status icon + status text           │
│  ├─ Title                                │
│  └─ ID number                            │
├─────────────────────────────────────────┤
│  Content Area (Negative margin overlap)  │
│  ├─ Info card (glass effect)            │
│  ├─ Description card                     │
│  ├─ Image grid                           │
│  ├─ Timeline component                   │
│  └─ Handler info                         │
├─────────────────────────────────────────┤
│  Bottom Action Bar (Glass effect)       │
│  └─ Primary/Secondary action buttons    │
└─────────────────────────────────────────┘
```

---

## 9. Animation & Interactions

### 9.1 Page Transition Animations

```scss
// Page enter
@keyframes pageEnter {
  from {
    opacity: 0;
    transform: translateY(40rpx);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.page-enter {
  animation: pageEnter 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
}

// Page exit
@keyframes pageExit {
  from {
    opacity: 1;
    transform: translateY(0);
  }
  to {
    opacity: 0;
    transform: translateY(-20rpx);
  }
}
```

### 9.2 List Item Stagger Animation

```scss
@keyframes listItemEnter {
  from {
    opacity: 0;
    transform: translateY(30rpx) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.list-item {
  animation: listItemEnter 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
  animation-delay: calc(var(--index) * 0.05s);
  opacity: 0;
}
```

### 9.3 Card Hover Effects

```scss
.card-hover {
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.3s ease;

  &:hover {
    transform: translateY(-4rpx);
    box-shadow: 0 12rpx 40rpx rgba(0, 0, 0, 0.12);
  }

  &:active {
    transform: translateY(0) scale(0.98);
  }
}
```

### 9.4 Button Ripple Effect

```scss
.ripple-btn {
  position: relative;
  overflow: hidden;

  &::after {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 0;
    height: 0;
    background: rgba(255, 255, 255, 0.3);
    border-radius: 50%;
    transform: translate(-50%, -50%);
    transition: width 0.6s, height 0.6s;
  }

  &:active::after {
    width: 300%;
    height: 300%;
  }
}
```

### 9.5 Logo Breathing Animation

```scss
@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10rpx); }
}

.logo-icon {
  animation: float 3s ease-in-out infinite;
}
```

---

## 10. Implementation Guide

### 10.1 Priority Ranking

**P0 - Core Styles (Must complete first)**:
1. Update `uni.scss` variable system
2. Refactor `GlassCard` component
3. Update home dashboard page styles
4. Unify button components

**P1 - Important Components (Second batch)**:
1. List card style updates
2. Form input components
3. Status badge components
4. TabBar style optimization

**P2 - Experience Enhancements (Third batch)**:
1. Page transition animations
2. List stagger animations
3. Skeleton screen loading
4. Micro-interaction details

### 10.2 File Change List

| File | Change Type | Priority |
|------|-------------|----------|
| `uni.scss` | Complete rewrite | P0 |
| `App.vue` | Style updates | P0 |
| `components/GlassCard/index.vue` | Refactor | P0 |
| `components/StatusTag/index.vue` | Refactor | P0 |
| `components/KpiCard.vue` | Style updates | P0 |
| `components/TodoCard.vue` | Style updates | P0 |
| `pages/home/index.vue` | Complete style rewrite | P0 |
| `pages/workorder/list.vue` | Style updates | P1 |
| `pages/message/index.vue` | Style updates | P1 |
| `pages/profile/index.vue` | Style updates | P1 |

### 10.3 Technical Implementation Notes

#### Glass Effect Compatibility

```scss
// Base glass effect
.glass {
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(40rpx);
  -webkit-backdrop-filter: blur(40rpx);  // iOS compatibility
  border: 1rpx solid rgba(255, 255, 255, 0.6);
}

// Fallback for browsers without backdrop-filter support
@supports not (backdrop-filter: blur(40rpx)) {
  .glass {
    background: rgba(255, 255, 255, 0.95);
  }
}
```

#### Safe Area Adaptation

```scss
// Bottom safe area
.safe-area-bottom {
  padding-bottom: constant(safe-area-inset-bottom);  // iOS < 11.2
  padding-bottom: env(safe-area-inset-bottom);       // iOS >= 11.2
}

// Top notch
.notch-padding {
  padding-top: constant(safe-area-inset-top);
  padding-top: env(safe-area-inset-top);
}
```

#### Performance Optimization

1. **Reduce Repaints**: Use `transform` and `opacity` for animations
2. **GPU Acceleration**: Add `will-change: transform` to animated elements
3. **Lazy Loading**: Lazy load images, use skeleton screens as placeholders
4. **Reduce Blur Layers**: backdrop-filter increases GPU load, use moderately

### 10.4 Acceptance Criteria

- [ ] All pages have unified visual style
- [ ] Glass effects display correctly on all devices
- [ ] Animations are smooth (60fps)
- [ ] Touch areas meet specifications (≥88rpx)
- [ ] Text contrast meets WCAG standards
- [ ] Compatible with all iPhone models (including notch, Dynamic Island)
- [ ] Compatible with mainstream Android devices
- [ ] Basic dark mode adaptation

---

## Appendix

### A. Reference Resources

- **Apple Design Resources** - iOS glassmorphism effects
- **Material Design 3** - Dynamic color and radius system
- **Linear App** - Exquisite cards and animations
- **Raycast** - Command palette interaction design

### B. Changelog

| Version | Date | Updates |
|---------|------|---------|
| v2.0 | 2026-03-11 | New design system, liquid glassmorphism style |

### C. Design Team

- **Design Lead**: AI Design Assistant
- **Project**: Property Management Mini Program UI Upgrade
- **Document Version**: v2.0

---

**End of Document**
