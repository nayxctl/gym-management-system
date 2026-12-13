# RepKhata: project context

RepKhata is a desktop gym management system used by the gym manager. It runs on Windows, macOS and Linux, and is written in Java with JavaFX. It has a database and a login (username + password hash).

I have finished the UI in Figma, and you can read it through the Figma MCP server (read-only). Follow that design for layout, spacing, colors and components. Where this file and the design disagree about **data or fields**, this file wins.

Read the existing code before writing anything. Some of it (dashboard, membership with payment) may already be there. Reuse what works.

## Design

- Inspired by Google's Material You, using Material 3 Expressive for transitions and animations (springy, smooth, not overdone).
- Icons: Google Material Symbols.
- Font: Google Sans Flex. Bundle it inside the app so it works on every OS, even if it is installed on my machine. JavaFX handles variable fonts poorly, so use static weights.
- You may download a blank user/profile placeholder and the official bKash and Nagad logos from the web. Store them in the app resources.

## Navigation

The main navigation has four items: **Dashboard** (Home), **Members**, **Trainers** and **Membership**. Settings and the profile are also reachable as shown in the design. Clicking the profile picture in the navigation bar opens the profile.

## Dashboard

Build it as shown in Figma, using real data from the database.

## Members

Add/edit form and table fields:

- Member ID (auto-generated)
- Name
- Gender
- Date of birth
- Phone number
- Blood group
- Height
- Weight
- Shift (which shift the member wants to join)
- Joining date

The table also shows Plan ID, Trainer name, Expiry date and Status (Active/Expired).

**Fixes to the Figma table:** add a Member ID column. Remove the "Membership ID" column that shows values like "Monthly 30", and use a **Plan ID** column instead. Add Shift to the form and table.

## Trainers

Form and table fields:

- Trainer ID (auto-generated)
- Name
- Gender
- Email
- Phone number
- Date of birth
- Specialty
- Shift
- Joining date
- Trainer fee (different for each trainer)
- Status

Do not add a salary field.

## Membership

The manager selects a member, either newly added or one who already has a membership, and sees:

- Membership status (Active/Expired)
- Current expiry date
- Total amount paid so far, calculated from payment records

Then the manager:

1. Selects a duration from a dropdown. The plan name follows from it:
   - 30 days: Monthly
   - 90 days: Quarterly
   - 180 days: Half-Yearly
   - 365 days: Yearly
2. Chooses whether to add a trainer. If yes, picks one from a dropdown.
3. Enters the amount paid.
4. Selects a payment method: Cash, bKash, Nagad, or Debit/Credit card.
   - bKash/Nagad: enter the transaction ID.
   - Card: enter only the last 4 digits. Never store the full card number.
   - Cash: no extra field.
5. Confirms the payment. The app saves the payment date and shows the new expiry date.

**Plan ID** is generated from the plan name and duration. Example: plan "Monthly" with 30 days gives `MONTHLY-30`.

Payment fields go on the left. A **price overview** listing all the prices goes on the right, as in the design.

## Settings

- Company logo (upload), company name, phone number, address
- Membership fees
- VAT percentage
- Currency
- Back up data and restore data
- Change password

## Profile

Shows name, username, email, phone number, company and position in the company. Has a Log out button.

## Data

Suggested tables: users, members, trainers, plans, payments, settings. Keep every payment as its own record so history and totals stay correct. Validate inputs, and use a transaction when a payment updates a membership.

## Defaults for payment logic

- Each trainer's fee is stored as a **monthly** fee, but the member pays for the whole plan duration at once.
- Months per duration: 30 days = 1, 90 = 3, 180 = 6, 365 = 12. Use this mapping, not days divided by 30.
- Total = (plan price + monthly trainer fee × months) + VAT. The trainer part is zero if no trainer is selected.
- Example: a trainer charging 300 per month on a Quarterly plan adds 900.
- Renewing an active membership adds days to the current expiry date. Renewing an expired one counts from the payment date.
- Status is worked out from the expiry date.

## How to work

Start by checking the code and the design, then give me a short plan. Build one screen at a time and make sure the app runs after each step. Ask me if something is unclear instead of guessing.
