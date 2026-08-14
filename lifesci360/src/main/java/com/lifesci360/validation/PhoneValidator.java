package com.lifesci360.validation;

import com.lifesci360.exception.BadRequestException;

/**
 * Utility class for validating Indian mobile phone numbers.
 * Rules:
 *  - Exactly 10 digits
 *  - Only numeric (0-9), no spaces or special characters
 *  - First digit must be 6, 7, 8, or 9
 */
public class PhoneValidator {

    private PhoneValidator() {}

    public static void validatePhoneNumber(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new BadRequestException("Phone number is required.");
        }
        if (!phone.matches("[0-9]+")) {
            throw new BadRequestException("Phone number must contain only digits (0-9). No spaces or special characters allowed.");
        }
        if (phone.length() != 10) {
            throw new BadRequestException("Phone number must be exactly 10 digits. Got: " + phone.length() + " digits.");
        }
        char firstDigit = phone.charAt(0);
        if (firstDigit != '6' && firstDigit != '7' && firstDigit != '8' && firstDigit != '9') {
            throw new BadRequestException("Phone number must start with 6, 7, 8, or 9. Got: " + firstDigit);
        }
    }
}
