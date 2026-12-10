package com.restosuite.shared.security;

public enum Role {
    OWNER(true),
    MANAGER(true),
    CASHIER(false),
    KITCHEN(false),
    WAITER(false);

    private final boolean administrative;

    Role(boolean administrative) {
        this.administrative = administrative;
    }

    public boolean isAdministrative() {
        return administrative;
    }
}
