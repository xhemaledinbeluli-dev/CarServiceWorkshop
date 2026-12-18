package com.xhemaledinbeluli.model;

/** How a customer can pay. The same list as the CHECK constraint CK_Payments_Method. */
public enum PaymentMethod {

    CASH("Cash", "Cash"),
    CARD("Card", "Card"),
    BANK_TRANSFER("BankTransfer", "Bank transfer");

    private final String databaseValue;
    private final String text;

    PaymentMethod(String databaseValue, String text) {
        this.databaseValue = databaseValue;
        this.text = text;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    @Override
    public String toString() {
        return text; // what a ComboBox shows
    }
}
