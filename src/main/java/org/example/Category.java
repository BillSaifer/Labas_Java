package org.example;

public enum Category {
    ELECTRONICS("Electronics"),
    APPLIANCES("Appliances"),
    COMPUTERS("Computers"),
    ACCESSORIES("Accessories");

    private final String displayName; //Чтоб не меняли

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
