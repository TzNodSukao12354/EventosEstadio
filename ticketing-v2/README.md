# Ticketing V2

V2 is a clean, separate implementation in progress. It does not replace the
existing application or reuse its database. The current slice includes login,
JWT-protected account access, venue and physical-zone setup, draft events,
event-specific zone pricing/capacity, and publication to a public event catalog.
Purchases, payments, QR delivery, scanning, organizer approval/assignment, and
reports are not implemented yet. Venue layouts and zone details must be
confirmed with the venue; the application does not invent an official map.

## Local development

Requirements: Java 17, Maven, Node.js/npm, and MySQL.

### Quick login test (no MySQL required)

From the repository root, start the demo backend:

```powershell
powershell -ExecutionPolicy Bypass -File .\ticketing-v2\start-demo.ps1
```

The script asks you to choose a temporary administrator username and password.
It runs against an in-memory H2 database bound to this computer only; it does
not connect to MySQL or modify the existing application databases. The demo
data is discarded when the backend stops. Keep this terminal open while
testing, then sign in at `http://localhost:4300` with the credentials you
entered. Stop the backend with `Ctrl+C`.

### Backend

The local Spring profile connects only to the `ticketing_v2` schema on the
configured MySQL server. The schema is separate from the existing application's
database. The account used by MySQL must be allowed to create it, or it must
already exist. Database and bootstrap administrator credentials are supplied
through environment variables and are not stored in this repository.

From the repository root, start the MySQL backend with:

```powershell
powershell -ExecutionPolicy Bypass -File .\ticketing-v2\start-mysql.ps1
```

The script asks for the MySQL username/password and the V2 administrator
credentials without echoing passwords. It restores the environment variables
when the backend stops. On startup, Hibernate creates or updates only the V2
tables in `ticketing_v2`.

The bootstrap administrator is inserted only when its username does not
already exist; restarting does not reset its password or delete accounts.
Backend URL: `http://localhost:8081`.

### Frontend

In another PowerShell window:

```powershell
Set-Location ticketing-v2\frontend
npm start -- --port 4300
```

Open `http://localhost:4300`. The frontend runtime configuration targets
`http://localhost:8081`, keeping V2 separate from the existing app's ports.

## Automated checks

Backend tests use an in-memory H2 database and do not connect to MySQL:

```powershell
Set-Location ticketing-v2\backend
mvn test
```

Frontend checks:

```powershell
Set-Location ticketing-v2\frontend
npm test -- --watch=false
npm run build
```

## Current catalog workflow

Sign in as the local administrator and follow the four-step management wizard:
create a venue and its physical zones, create a draft event, assign zones with
prices and capacities, then review and publish. Venue type, address, city, and
capacity are entered by the organizer. While the event is a draft, its assigned
zones, prices, and capacities can be edited or removed; the event's total
capacity is calculated from those zone capacities. Zone configuration is
locked after publication to protect the future sales inventory. Published
events appear in the public catalog. These capacities are configuration only
until ticket sales and reservation logic are implemented.

Do not run the existing root project's integration tests as part of V2 checks:
some of them connect to and clear data in the old `boletos_test` database.
