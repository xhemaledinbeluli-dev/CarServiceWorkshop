package com.xhemaledinbeluli.model;

/** One row of dbo.Makes, for example Volkswagen. */
public record Make(int makeId, String name) {

    @Override
    public String toString() {
        return name; // what a ComboBox shows
    }
}
