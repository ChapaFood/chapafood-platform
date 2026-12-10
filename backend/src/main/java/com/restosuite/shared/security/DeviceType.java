package com.restosuite.shared.security;

public enum DeviceType {
    WEB_ADMIN(false),
    MOBILE_OWNER(false),
    MOBILE_WAITER(false),
    FIXED_CASHIER(true),
    FIXED_KDS(true);

    private final boolean fixedTerminal;

    DeviceType(boolean fixedTerminal) {
        this.fixedTerminal = fixedTerminal;
    }

    public boolean isFixedTerminal() {
        return fixedTerminal;
    }
}
