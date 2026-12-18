package com.xhemaledinbeluli.service;

/**
 * The employee who is using the app.
 * There is no login yet, so it is always employee 2 (Blerta Hasani, Advisor). Step 7 replaces this class.
 */
final class CurrentUser {

    private CurrentUser() {
    }

    static int getEmployeeId() {
        return 2;
    }
}
