package com.marvelhotel.model;

/** Hotel staff: manages rooms and can see and cancel every booking. */
public class Admin extends User {

    public Admin(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }

    @Override
    public Role role() {
        return Role.ADMIN;
    }
}
