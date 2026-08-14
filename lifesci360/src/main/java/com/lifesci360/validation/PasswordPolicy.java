package com.lifesci360.validation;

/**
 * Shared password complexity rule used by every DTO that accepts a new password
 * (change password, OTP-based reset) and by the server-generated temporary password.
 * Rules: 8-100 characters, at least one uppercase letter, one lowercase letter,
 * one digit, and one special character from {@code @$!%*?&#^()_+-=}.
 */
public final class PasswordPolicy {

    private PasswordPolicy() {}

    public static final String REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+\\-=]).{8,100}$";

    public static final String MESSAGE =
            "Password must be 8-100 characters long and include at least one uppercase letter, "
                    + "one lowercase letter, one digit, and one special character (@$!%*?&#^()_+-=).";
}
