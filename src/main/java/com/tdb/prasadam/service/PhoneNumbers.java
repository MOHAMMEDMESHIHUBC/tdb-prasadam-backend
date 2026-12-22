package com.tdb.prasadam.service;

/** Indian mobile numbers: 10 digits starting 6-9, optionally written with +91 or 0 in front. */
public final class PhoneNumbers {

    public static final String PATTERN = "(\\+91[ -]?|0)?[6-9][0-9]{9}";
    public static final String MESSAGE = "must be a 10-digit Indian mobile number";

    private PhoneNumbers() {
    }

    /** Reduces a valid number to its last 10 digits, so one devotee is always stored and found the same way. */
    public static String normalise(String validPhone) {
        return validPhone.substring(validPhone.length() - 10);
    }
}
