# Selenium UI tests - Marvel Hotel web site

Automated UI tests for the live site
(https://marvelhotel.seifmohame185.workers.dev/), written with
Selenium WebDriver + JUnit 5, page-object style.

## What they cover

1. Home page loads and shows all 7 hero rooms
2. Type filter keeps only Suites (4 rooms)
3. Searching for 4 guests leaves only Asgard Sky Suite (the only 4-bed room)
4. Guest sign-in works (welcome message appears)
5. Wrong password shows an error
6. Full booking flow: sign in, choose Stark Tower Suite, confirm, the booking
   appears under My bookings as CONFIRMED
7. Admin sign-in reveals the Room control section

## How to run

You need: a JDK 11+, Maven (`mvn -version`) and Google Chrome.
WebDriverManager downloads the matching ChromeDriver itself.

```
cd selenium
mvn test
```

The tests run headless by default. To watch them in a real browser window,
remove the `--headless=new` line in `MarvelHotelUiTest.openSite()`.

To point the tests at another deployment:

```
mvn test -Dbase.url=https://your-project.pages.dev/
```

Record each run in Jira as a Test Execution task (see `../docs/Jira-Guide.md`)
and attach the Maven summary output.
