# AGENT.md — RepKhata Project Context

> Keep this file concise and up to date as screens are built.

## 1. Project Overview
- **Name:** RepKhata (Desktop Gym Management System)
- **Target OS:** Windows, macOS, Linux
- **Language / UI:** Java 21 + JavaFX 21 (Maven)
- **Database:** MySQL / MariaDB (`mysql-connector-j`), `jbcrypt` for password hashing
- **Source of Truth:**
  - Data, fields, business rules, and payment logic: [CONTEXT.md](CONTEXT.md)
  - Visual layout, colors, typography, radii, shadows: [DESIGN_FIGMA.md](DESIGN_FIGMA.md) (Figma `UsYPh9ERhpYbWzeA0neWaI`)
  - Where Figma and `CONTEXT.md` disagree about **data or fields**, `CONTEXT.md` wins.

## 2. Core UI & Window Architecture
- **Window:** Undecorated (`StageStyle.TRANSPARENT`) with rounded outer corners, draggable top titlebar (`RepKhata` + Close/Minimize/Maximize), and edge/corner resize handles (`ResizeHelper`).
- **Responsive Layout:** Use `BorderPane`, `HBox`, `VBox`, `GridPane`, `Region`, `Priority.ALWAYS`, and scroll panes so all screens scale cleanly when resized, maximized, or fullscreened.
- **Design System:** Material You aesthetic + Material 3 Expressive springy/smooth transitions (`Timeline`, `Interpolator`), `Google Sans Flex` (static weights bundled in `src/main/resources/fonts/`), Google Material Symbols icons, placeholder avatar, and bKash/Nagad logos in `src/main/resources/images/`.
- **Navigation:** 4 main items (**Dashboard / Home**, **Members**, **Trainers**, **Membership**), plus `+` quick-add menu, **Settings**, and **Profile** (opened by clicking the profile picture in the nav bar).

## 3. Database & Business Rules Summary
- **Tables:** `users`, `members`, `trainers`, `plans`, `payments`, `settings`
- **No Forget Password email flow** in this version.
- **Plans:** `30` days = Monthly (`MONTHLY-30`), `90` = Quarterly (`QUARTERLY-90`), `180` = Half-Yearly (`HALF-YEARLY-180`), `365` = Yearly (`YEARLY-365`).
- **Trainer Fee:** Stored as monthly fee; multiplied by months (`30→1`, `90→3`, `180→6`, `365→12`).
- **Total:** `(plan_price + monthly_trainer_fee * months) + VAT`.
- **Renewal:** Active membership adds days to `current_expiry_date`; expired counts from `payment_date`. Status is derived from expiry date.
- **Payments:** Every payment is stored as its own record; updating membership + inserting payment runs in a single DB transaction. Never store full card numbers (last 4 digits only).

## 4. Build & Run
- Build: `mvn compile`
- Run: `mvn javafx:run`
- DB config: `src/main/resources/db.properties` (overridable via env/system properties). Schema auto-initializes on startup when MySQL is reachable.

## 5. Progress Tracker
- [x] Step 1: Maven + JavaFX 21 scaffold, bundled assets, MySQL schema/config, undecorated draggable/resizable window shell
- [x] Step 2: Login & Sign Up screens
- [x] Step 3: App Shell + Dashboard (Home)
- [x] Step 4: Members (table, add/edit form, Member Info) + exact Figma '+' Add overlay
- [x] Step 5: Trainers (table, add/edit form)
- [x] Step 6: Membership & Payments
- [x] Step 7: Profile & Settings + **Final Polish**: real DB-driven frequency curve graphs on Dashboard (replacing static SVG curves)
