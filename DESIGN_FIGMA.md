# DESIGN_FIGMA.md — RepKhata Figma Design Reference

Source Figma file: `UsYPh9ERhpYbWzeA0neWaI` (`RepKhata`, `Page 1`)

## 1. Color Palette
| Token | Hex | Usage |
|---|---|---|
| `bg-canvas` | `#EDEDED` | Main window / page background |
| `surface-card` | `#F2F2F2` | Cards, panels, nav bar surface |
| `surface-white` | `#FFFFFF` | Inputs, elevated inner cards, text on accent |
| `surface-muted` | `#E6E6E6` | Secondary containers, chips, table headers |
| `surface-subtle` | `#DEDEDE` / `#DADADA` | Hover states, dividers, inactive pills |
| `accent-primary` | `#00C8FF` | Primary CTA buttons (Login, Sign Up, Save) |
| `accent-link` | `#00AAFF` / `#00B2FF` / `#0998FF` | Links, active nav highlights, focus states |
| `text-primary` | `#000000` / `#161716` | Headings, primary values, body text |
| `text-secondary` | `#5C5C5C` / `#7C7C7C` | Labels, placeholders, subtitles |
| `text-muted` | `#AFAFAF` / `#BCBCBC` | Captions, disabled text, borders |
| `status-warning` | `#FF9D00` | Unpaid dues / warning badges |
| `status-danger` | `#FF0000` | Expired status / danger / close hover |
| `brand-bkash` | `#DE166E` | bKash payment accent |
| `brand-nagad` | `#EA1D25` | Nagad payment accent |

## 2. Typography
- **Font Family:** `Google Sans Flex` (bundle static weights: Thin 100, ExtraLight 200, Light 300, Regular 400, SemiBold 600, Bold 700).
- **Scale:**
  - `64px` Bold/ExtraLight — Large KPI numbers on Dashboard cards
  - `48px` Bold — Secondary KPI numbers
  - `32px` SemiBold — Section/page titles
  - `24px` Bold — Card headers / sub-headings
  - `20px` Regular — Auth screen headings (`Sign in with your account`, `Create a new account`)
  - `16px` Light / `15px` Regular — Nav labels, prominent body
  - `14px` Regular/Light — Buttons, form labels, table cells
  - `13px` Bold/Thin/Regular — Top bar title, card sub-labels
  - `12px` / `11px` / `10px` — Links, input placeholders, helper/terms text

## 3. Elevation & Corner Radii
- **Shadows:**
  - Card/Container shadow: `0px 0px 10.3px 0px rgba(0, 0, 0, 0.25)` (`effect_db82328c`)
  - Floating Nav / Modal shadow: `0px 0px 12px 0px rgba(0, 0, 0, 0.25)` (`effect_99fddc56`)
- **Radii:**
  - Auth inputs: `5px`
  - Auth primary buttons: `17px` (pill-like)
  - Checkboxes: `7px`
  - Cards / panels: `16px–24px`
  - Nav bar & active pill: pill (`999px` / `24px–30px`)

## 4. Window & Screen Dimensions (Baseline)
- **Login (`#2:2`):** `348 × 531` (undecorated, `#EDEDED`)
- **Sign Up (`#2:32`):** `348 × 685` (undecorated, `#EDEDED`)
- **Main App (`EL-aa3740b5`):** `1450 × 878` baseline (must be **resizable + fullscreen-responsive**)
  - Top Bar (`EL-b37dfd5f`): App title/subtitle on left, Minimize & Close (plus Maximize for resizable desktop UX) on right.

## 5. Screens Overview
1. **Login (`#2:2`):** Titlebar (`Close`, `Minimize`), heading `"Sign in with your account"`, `Username` input, `Password` input, `"Login"` pill button (`#00C8FF`), `"No account? Create a new account"` link, `"Terms and Condition"` / `"Privacy Policy"`. *(Per user: no Forget Password email flow in this version.)*
2. **Sign Up (`#2:32`):** Titlebar, `"Create a new account"`, fields: Username, Password, Confirm Password, Full Name, Date of birth, Email, Address, Phone Number, Terms & Privacy checkbox, `"Sign up"` button.
3. **Home / Dashboard (`#2:81`):**
   - Greeting / header + 5 cards:
     - **Active Member** (count + icon + action)
     - **Unpaid Dues** (totals / breakdown)
     - **Num of Trainer** (count)
     - **Trainers** (trainer summary list)
     - **Expired Member** (scrollable list of expired members with avatar, name, plan/expiry)
   - **Nav Bar:** Left pill group (`Home`, `User/Members`, `Plan/Trainers`, `Summary/Membership`), center `+` Add button, right group (`Settings`, `Profile Picture` avatar).
4. **Home IF add button pressed (`#28:168`):** Quick-action popover/menu triggered from the `+` button in the Nav Bar (e.g., Add Member, Add Trainer, New Membership/Payment).
5. **Member (`#19:29`):** Search/filter + Members table + Add/Edit member form. *(Per `CONTEXT.md`: add `Member ID` column, replace `Membership ID` with `Plan ID`, add `Shift` to form and table.)*
6. **Trainer (`#19:512`):** Trainers table + Add/Edit trainer form (`Trainer ID`, `Name`, `Gender`, `Email`, `Phone`, `DOB`, `Specialty`, `Shift`, `Joining date`, `Trainer fee`, `Status`; no salary field).
7. **membership (`#21:754`):** Left side: member selector, status/expiry/total paid, duration dropdown (`30/90/180/365`), trainer toggle & dropdown, amount paid, payment method (`Cash`, `bKash`, `Nagad`, `Card` last 4 digits), confirm button. Right side: **Price Overview** card.
8. **Member Info (`#28:751`, `#30:1112`):** Detailed view/modal for an individual member's profile, membership, and payment info.
9. **Profile (`#28:320`):** User avatar, name, username, email, phone number, company, position, and **Log out** button.
10. **Settings (`#31:1290`):** Company logo upload, company name, phone, address, membership fees, VAT %, currency, backup & restore data, change password.
