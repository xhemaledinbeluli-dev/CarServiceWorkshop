package com.xhemaledinbeluli.service;

/** Input checks that every service can use. The messages are shown to the user. */
final class Validation {

    private Validation() {
    }

    /** The text without spaces around it. Refuses an empty text. */
    static String required(String text, String fieldName, int maxLength) {
        String value = optional(text, fieldName, maxLength);
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value;
    }

    /** The text without spaces around it, or null if it is empty. */
    static String optional(String text, String fieldName, int maxLength) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.strip();
        // without this check SQL Server would cut the text without telling anyone
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " can have at most " + maxLength + " characters.");
        }
        return value;
    }
}
