package com.marvelhotel.model;

/** A hotel guest: can browse, book and cancel their own bookings. */
public class Guest extends User {

    public Guest(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }

    @Override
    public Role role() {
        return Role.GUEST;
    }
}
