package com.tdb.prasadam.dto;

public final class PhoneNumbers {

    public static final String PATTERN = "(\\+91[ -]?|0)?[6-9][0-9]{9}";
    public static final String MESSAGE = "must be a 10-digit Indian mobile number";

    private PhoneNumbers() {
    }

    public static String normalise(String validPhone) {
        return validPhone.substring(validPhone.length() - 10);
    }
}
