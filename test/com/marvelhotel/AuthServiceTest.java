package com.marvelhotel;

import com.marvelhotel.exceptions.AuthException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** White-box unit tests for AuthService: every validation branch and both login outcomes. */
class AuthServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void registerCreatesGuestAccount() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var user = f.authService.register("Peter Parker", "peter@dailybugle.test", "Spidey1!");
        assertEquals(Role.GUEST, user.role());
        assertEquals("peter@dailybugle.test", user.getEmail());
        // password is stored hashed, never in plain text
        assertFalse(user.getPasswordHash().contains("Spidey1!"));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.authService.register("Second Guest", "guest@marvel.test", "Whatever1"));
    }

    @Test
    void registerRejectsBadEmail() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.authService.register("No At Sign", "not-an-email", "Secret1!"));
    }

    @Test
    void registerRejectsShortPassword() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        ValidationException e = assertThrows(ValidationException.class, () ->
                f.authService.register("Tony", "tony@stark.test", "12345"));
        assertTrue(e.getMessage().contains("6"));
    }

    @Test
    void registerRejectsShortName() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.authService.register("X", "x@marvel.test", "Secret1!"));
    }

    @Test
    void loginSucceedsWithCorrectPassword() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var user = f.authService.login("guest@marvel.test", "Hero123!");
        assertEquals("Guest", user.getName());
    }

    @Test
    void loginIsCaseInsensitiveOnEmail() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var user = f.authService.login("GUEST@Marvel.TEST", "Hero123!");
        assertEquals("guest@marvel.test", user.getEmail());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        AuthException e = assertThrows(AuthException.class, () ->
                f.authService.login("guest@marvel.test", "wrong-password"));
        assertEquals("Wrong email or password.", e.getMessage());
    }

    @Test
    void loginRejectsUnknownEmailWithSameMessage() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        // same message as wrong password, so attackers cannot probe which emails exist
        AuthException e = assertThrows(AuthException.class, () ->
                f.authService.login("nobody@marvel.test", "whatever"));
        assertEquals("Wrong email or password.", e.getMessage());
    }

    @Test
    void adminHasAdminRoleAndPolymorphicGreeting() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var admin = f.admin();
        assertEquals(Role.ADMIN, admin.role());
        assertTrue(admin.welcomeLine().contains("commander"));
        assertTrue(f.guest().welcomeLine().contains("believer"));
    }
}
