package com.marvelhotel.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/**
 * Page object for the Marvel Hotel web site. All selectors live here so a
 * markup change means editing one file. Selectors verified against the live
 * site markup (index.html / app.js).
 */
public class MarvelHotelPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public MarvelHotelPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public MarvelHotelPage open(String baseUrl) {
        driver.get(baseUrl);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#roomGrid .room-card")));
        return this;
    }

    // ---------- rooms ----------

    public List<WebElement> roomCards() {
        return driver.findElements(By.cssSelector("#roomGrid article.room-card"));
    }

    public List<String> roomNames() {
        return driver.findElements(By.cssSelector("#roomGrid .room-card h3"))
                .stream().map(WebElement::getText).toList();
    }

    public void filterByType(String type) {
        driver.findElement(By.cssSelector("button.chip[data-filter='" + type + "']")).click();
    }

    public void search(LocalDate checkIn, LocalDate checkOut, int guests) {
        setDate("checkIn", checkIn);
        setDate("checkOut", checkOut);
        new Select(driver.findElement(By.id("guests"))).selectByValue(String.valueOf(guests));
        driver.findElement(By.cssSelector("#searchForm button[type='submit']")).click();
    }

    /** HTML date inputs are happiest when set through the page's own JS events. */
    private void setDate(String inputId, LocalDate date) {
        ((JavascriptExecutor) driver).executeScript(
                "const el = document.getElementById(arguments[0]);"
                        + "el.value = arguments[1];"
                        + "el.dispatchEvent(new Event('input', {bubbles:true}));"
                        + "el.dispatchEvent(new Event('change', {bubbles:true}));",
                inputId, date.toString());
    }

    // ---------- auth ----------

    public MarvelHotelPage signIn(String email, String password) {
        driver.findElement(By.id("authButton")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("userEmail")));
        driver.findElement(By.id("userEmail")).sendKeys(email);
        driver.findElement(By.id("userPassword")).sendKeys(password);
        driver.findElement(By.id("authSubmit")).click();
        return this;
    }

    public String welcomeText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("welcome"))).getText();
    }

    public String authError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("authError"))).getText();
    }

    public boolean adminNavVisible() {
        WebElement adminNav = driver.findElement(By.id("adminNav"));
        return adminNav.isDisplayed();
    }

    public void signOutIfNeeded() {
        WebElement logout = driver.findElement(By.id("logoutButton"));
        if (logout.isDisplayed()) {
            logout.click();
        }
    }

    // ---------- booking ----------

    public void chooseRoom(String roomId) {
        driver.findElement(By.cssSelector("button.book-button[data-book='" + roomId + "']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("confirmBooking")));
    }

    public String reservationSummary() {
        return driver.findElement(By.id("reserveDetails")).getText();
    }

    public void confirmReservation() {
        driver.findElement(By.id("confirmBooking")).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("confirmBooking")));
    }

    public void openMyBookings() {
        driver.findElement(By.cssSelector("button.nav[data-view='bookings']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("bookingList")));
    }

    public String myBookingsText() {
        return driver.findElement(By.id("bookingList")).getText();
    }

    public void cancelFirstBooking() {
        WebElement card = driver.findElement(By.cssSelector("#bookingList > *"));
        card.findElement(By.xpath(".//button[contains(translate(.,'CANCEL','cancel'),'cancel')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("confirmCancel")));
        driver.findElement(By.id("confirmCancel")).click();
    }
}
