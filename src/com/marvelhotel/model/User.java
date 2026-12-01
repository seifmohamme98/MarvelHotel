package com.marvelhotel.model;

/**
 * Base class for everyone who can sign in. Subclasses ({@link Guest},
 * {@link Admin}) decide the role, which keeps role checks polymorphic
 * instead of sprinkling instanceof through the code.
 */
public abstract class User {

    private final String id;
    private String name;
    private final String email;
    private String passwordHash; // "base64(salt):base64(hash)", never the plain password

    protected User(String id, String name, String email, String passwordHash) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public abstract Role role();

    /** Polymorphic greeting shown after sign-in. */
    public String welcomeLine() {
        if (role() == Role.ADMIN) {
            return "Suit up, commander. The hotel is yours to run.";
        }
        return "Welcome, true believer. Excelsior!";
    }

    public boolean isAdmin() {
        return role() == Role.ADMIN;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
