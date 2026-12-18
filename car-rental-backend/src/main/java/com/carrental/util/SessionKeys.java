package com.carrental.util;

/**
 * Attribute names stored inside the server-side Jakarta HttpSession.
 */
public final class SessionKeys {

    public static final String USER_ID = "AUTH_USER_ID";
    public static final String USER_EMAIL = "AUTH_USER_EMAIL";
    public static final String USER_ROLE = "AUTH_USER_ROLE";
    public static final String CUSTOMER_ID = "AUTH_CUSTOMER_ID";
    public static final String STAFF_ID = "AUTH_STAFF_ID";

    private SessionKeys() {
    }
}
