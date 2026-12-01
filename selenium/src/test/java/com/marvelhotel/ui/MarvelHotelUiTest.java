package com.marvelhotel.ui;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Selenium WebDriver UI tests for the live Marvel Hotel site.
 *
 * Needs Google Chrome installed; WebDriverManager downloads the matching
 * ChromeDriver automatically. Run with:
 *
 *   cd selenium
 *   mvn test
 *   mvn test -Dbase.url=https://your-deployment.pages.dev/   (other deployment)
 *
 * Demo accounts used: guest@marvel.test / Hero123! and
 * admin@marvel.test / Assemble123! (both are demo-only).
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MarvelHotelUiTest {

    private static final String BASE_URL =
            System.getProperty("base.url", "https://marvelhotel.seifmohame185.workers.dev/");
    private static final LocalDate IN = LocalDate.now().plusDays(10);
    private static final LocalDate OUT = LocalDate.now().plusDays(13);

    private WebDriver driver;
    private MarvelHotelPage page;

    @BeforeAll
    static void setupDriver() {
        WebDriverManager.chromedriver().setup();
    }

    @BeforeEach
    void openSite() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1300,900");
        driver = new ChromeDriver(options);
        page = new MarvelHotelPage(driver).open(BASE_URL);
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @Order(1)
    void homePageShowsAllSevenHeroRooms() {
        assertEquals("Marvel Hotel | Stay extraordinary", driver.getTitle());
        assertEquals(7, page.roomCards().size());
        assertTrue(page.roomNames().contains("Stark Tower Suite"));
        assertTrue(page.roomNames().contains("Friendly Neighborhood Suite"));
    }

    @Test
    @Order(2)
    void typeFilterKeepsOnlySuites() {
        page.filterByType("Suite");
        assertEquals(4, page.roomCards().size()); // R101, R103, R106, R107
        assertFalse(page.roomNames().contains("Gamma Garden Room"));
    }

    @Test
    @Order(3)
    void searchingForFourGuestsLeavesOnlyAsgard() {
        page.search(IN, OUT, 4);
        assertEquals(1, page.roomCards().size()); // only Asgard Sky Suite sleeps 4
        assertTrue(page.roomNames().contains("Asgard Sky Suite"));
    }

    @Test
    @Order(4)
    void guestCanSignIn() {
        page.signIn("guest@marvel.test", "Hero123!");
        assertTrue(page.welcomeText().contains("Guest"));
    }

    @Test
    @Order(5)
    void wrongPasswordShowsAnError() {
        page.signIn("guest@marvel.test", "definitely-wrong");
        assertFalse(page.authError().isBlank());
    }

    @Test
    @Order(6)
    void bookingFlowCreatesAConfirmedBooking() {
        page.signIn("guest@marvel.test", "Hero123!");
        page.welcomeText();
        page.chooseRoom("R101");
        assertTrue(page.reservationSummary().contains("Stark Tower Suite"));
        page.confirmReservation();
        page.openMyBookings();
        String bookings = page.myBookingsText();
        assertTrue(bookings.contains("Stark Tower Suite"));
        assertTrue(bookings.toUpperCase().contains("CONFIRMED"));
    }

    @Test
    @Order(7)
    void adminSignsInAndSeesRoomControl() {
        page.signIn("admin@marvel.test", "Assemble123!");
        page.welcomeText();
        assertTrue(page.adminNavVisible());
    }
}
