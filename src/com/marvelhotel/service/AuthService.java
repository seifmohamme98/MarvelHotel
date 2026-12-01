package com.marvelhotel.service;

import com.marvelhotel.exceptions.AuthException;
import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Admin;
import com.marvelhotel.model.Guest;
import com.marvelhotel.model.User;
import com.marvelhotel.storage.Storage;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Registration and sign-in. Passwords are never stored in plain text:
 * each is hashed with PBKDF2-HMAC-SHA256 (65,536 iterations) and a random
 * per-user salt, the same approach the Marvel Hotel web site uses.
 */
public class AuthService {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int ITERATIONS = 65_536;
    private static final int KEY_BITS = 256;

    private final Storage storage;
    private final Map<String, User> usersByEmail = new LinkedHashMap<>();

    public AuthService(Storage storage) {
        this.storage = storage;
    }

    public void load() throws HotelException {
        for (User u : storage.loadUsers()) {
            usersByEmail.put(u.getEmail().toLowerCase(), u);
        }
    }

    /** Seeds the demo accounts from the web site when no users exist yet. */
    public void seedIfEmpty() throws HotelException {
        if (!usersByEmail.isEmpty()) {
            return;
        }
        usersByEmail.put("guest@marvel.test",
                new Guest("U-GUEST", "Guest", "guest@marvel.test", hash("Hero123!")));
        usersByEmail.put("admin@marvel.test",
                new Admin("U-ADMIN", "Director Fury", "admin@marvel.test", hash("Assemble123!")));
        persist();
    }

    public User register(String name, String email, String password)
            throws ValidationException, HotelException {
        if (name == null || name.trim().length() < 2) {
            throw new ValidationException("Please tell us your name (at least 2 letters).");
        }
        String normalized = email == null ? "" : email.trim().toLowerCase();
        if (!EMAIL.matcher(normalized).matches()) {
            throw new ValidationException("That does not look like an email address.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password needs at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (usersByEmail.containsKey(normalized)) {
            throw new ValidationException("An account with this email already exists.");
        }
        User user = new Guest(newId(), name.trim(), normalized, hash(password));
        usersByEmail.put(normalized, user);
        persist();
        return user;
    }

    public User login(String email, String password) throws AuthException {
        User user = email == null ? null : usersByEmail.get(email.trim().toLowerCase());
        if (user == null || !verify(password, user.getPasswordHash())) {
            throw new AuthException("Wrong email or password.");
        }
        return user;
    }

    public User findByEmail(String email) {
        return email == null ? null : usersByEmail.get(email.trim().toLowerCase());
    }

    public List<User> allUsers() {
        return List.copyOf(usersByEmail.values());
    }

    private String newId() {
        return "U-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase()
                + "-" + usersByEmail.size();
    }

    private void persist() throws HotelException {
        storage.saveUsers(usersByEmail.values());
    }

    // ---------- password hashing ----------

    /** Returns "base64(salt):base64(hash)". Package-visible for tests. */
    static String hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = pbkdf2(password.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt)
                + ":" + Base64.getEncoder().encodeToString(hash);
    }

    /** Constant-time comparison so timing attacks learn nothing. */
    static boolean verify(String password, String stored) {
        if (password == null || stored == null || !stored.contains(":")) {
            return false;
        }
        String[] parts = stored.split(":");
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        byte[] actual = pbkdf2(password.toCharArray(), salt);
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("PBKDF2 not available on this JVM", e);
        }
    }
}
