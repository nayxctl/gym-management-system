# RepKhata

**RepKhata** is a cross-platform desktop **Gym Management System** built with **Java 21**, **JavaFX 21**, and **MySQL / MariaDB** for Windows, macOS, and Linux.

## Features

- **Authentication:** Manager Sign Up and Login with `jBCrypt` password hashing.
- **Dashboard:** Live KPI cards (Revenue, Active Members, Trainers, Unpaid Dues), DB-driven trend curves, and an Expired Members summary list.
- **Members Management:** Searchable/filterable members table with auto-generated Member IDs (`M00001`), profile details, shift, assigned plan/trainer, expiry status, and add/edit/delete forms.
- **Trainers Management:** Trainers table with auto-generated Trainer IDs (`T00001`), specialty, shift, monthly trainer fee, and status.
- **Membership & Payments:** Assign or renew plans (`MONTHLY-30`, `QUARTERLY-90`, `HALF-YEARLY-180`, `YEARLY-365`), optional personal trainer fee calculation, VAT, price overview, and payment tracking (`Cash`, `bKash`, `Nagad`, or `Debit/Credit card` last 4 digits) with transactional updates.
- **Settings:** Configure company logo, name, phone, address, membership plan fees, VAT percentage, currency, SQL database backup/restore, and password changes.
- **Profile:** View manager account details and log out.

## Tech Stack

- **Language:** Java 21
- **UI Framework:** JavaFX 21 (`javafx-controls`, `javafx-fxml`)
- **Database:** MySQL / MariaDB (`mysql-connector-j` 8.4.0)
- **Security:** `jbcrypt` 0.4
- **Build Tool:** Apache Maven (`javafx-maven-plugin`)

## Prerequisites & Database Setup

1. Install **Java 21+** and **Apache Maven**.
2. Have a running **MySQL** or **MariaDB** server.
3. Configure your database connection in `src/main/resources/db.properties` (or override via system properties / environment):

```properties
db.host=localhost
db.port=3306
db.name=repkhata
db.user=repkhata
db.password=repkhata123
```

The application automatically initializes the database schema (`src/main/resources/schema.sql`) on startup when the database is reachable.

## Build & Run

```bash
# Compile
mvn compile

# Run the desktop app
mvn javafx:run
```

## Project Structure

```text
src/main/
├── java/com/repkhata/
│   ├── App.java              # JavaFX entry point
│   ├── db/                   # DatabaseManager & DAOs
│   ├── model/                # Domain models (User, Member, Trainer, Plan, Payment)
│   ├── ui/                   # Views, WindowChrome, ResizeHelper, Motion, SvgUtil
│   └── util/                 # SessionManager
└── resources/
    ├── db.properties         # Database configuration
    ├── schema.sql            # MySQL schema & default plans/settings
    ├── styles/app.css        # Application stylesheet
    ├── fonts/                # Bundled fonts
    └── svg/                  # Vector icons & graphics
```

## License

This project is licensed under the terms of the [LICENSE](LICENSE) file.
