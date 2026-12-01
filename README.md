# Marvel Hotel - Java Hotel Booking System

A Java (console + REST API + web UI) hotel booking, cancellation and room
management system with the same Marvel theme and the same seven hero rooms
as the Marvel Hotel web site. Built for the **Project 3: Hotel Booking
System** assignment.

**New in v2: the Marvel web site is now served by the Java app itself** and
talks to the REST API instead of browser storage, so the UI, the API and the
console all share one SQLite database. Start it with `./run-api.sh` (or
`run-api.bat`) and open http://localhost:8080/ — sign in, search and book in
the browser, and the same bookings show up in the console app, the API and
the database.

## What is inside

| Requirement | Where |
|---|---|
| Java application with classes for rooms, bookings and users (OOP) | `src/com/marvelhotel/model` - `User` is abstract with `Guest`/`Admin` subclasses (inheritance + polymorphism) |
| Exception handling | `src/com/marvelhotel/exceptions` - 7 custom checked exceptions, caught and shown as friendly messages in console and API |
| File handling | `storage/CsvStorage` (CSV files) + booking export to `data/bookings-export.csv` |
| Database handling | `storage/SQLiteStorage` - SQLite over JDBC, transactions on every save (default) |
| Collections | `LinkedHashMap` for rooms and users, `ArrayList` for bookings, filtering with streams |
| Manual test cases (black-box, white-box, experience-based) | `docs/Manual-Test-Cases.md` |
| Static testing report (code review, Jira-ready) | `docs/Static-Testing-Report.md` |
| Selenium automated tests for the UI | `selenium/` - tests the web UI; point it at the Java server with `mvn test -Dbase.url=http://localhost:8080/` |
| Postman API testing | `postman/Marvel-Hotel-API.postman_collection.json` against `run-api.sh` |
| Test tracking in Jira | `docs/Jira-Guide.md` + importable `docs/jira-test-cases.csv` |

## Requirements

- Java 11 or newer (`java -version`). A full JDK is nice but not required:
  the build scripts fall back to the bundled ECJ compiler.
- Everything else (SQLite driver, JUnit) is bundled in `lib/`.

## Run it

Linux / macOS:

```
./build.sh        # compile
./run.sh          # console app (SQLite in data/marvelhotel.db)
./run.sh --storage csv   # same app, CSV files instead of the database
./run-api.sh 8080 # REST API + the web site at http://localhost:8080/
./run-tests.sh    # 43 JUnit unit tests
```

Windows: `build.bat`, `run.bat`, `run-api.bat`, `run-tests.bat`.

## Demo accounts (same as the web site)

- Guest: `guest@marvel.test` / `Hero123!`
- Admin: `admin@marvel.test` / `Assemble123!` (add rooms, change prices,
  toggle availability, see and cancel every booking, export CSV)

## The rooms (identical to the web site)

| ID | Room | Type | EGP/night | Sleeps | Hero |
|----|------|------|-----------|--------|------|
| R101 | Stark Tower Suite | Suite | 3,200 | 2 | Iron Man |
| R102 | Captain's Quarters | Deluxe | 2,400 | 2 | Captain America |
| R103 | Asgard Sky Suite | Suite | 3,800 | 4 | Thor |
| R104 | Gamma Garden Room | Standard | 1,600 | 2 | Hulk |
| R105 | Widow's Hideout | Deluxe | 2,200 | 2 | Black Widow |
| R106 | Wakanda Royal Room | Suite | 3,500 | 3 | Black Panther |
| R107 | Friendly Neighborhood Suite | Suite | 2,900 | 2 | Spider-Man |

## Architecture

```
Main
 +-- ConsoleApp            interactive menu
 +-- api/ApiServer         REST API (JDK HttpServer), for Postman
 +-- service/              business logic (collections, validation)
 |    +-- HotelService     room catalog
 |    +-- BookingService   bookings, availability, overlap rules, CSV export
 |    +-- AuthService      register/login, PBKDF2 password hashing
 +-- storage/              Storage interface
 |    +-- SQLiteStorage    database handling (default)
 |    +-- CsvStorage       file handling
 +-- model/                Room, Booking, User/Guest/Admin, enums
 +-- exceptions/           7 custom checked exceptions
```
