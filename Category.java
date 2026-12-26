package com.donuttracker;

/** Every kind of money movement the mod can track. income = adds to profit, otherwise it is a cost. */
public enum Category {
    PAY_IN("Paid you", true, "Payments"),
    PAY_OUT("You paid", false, "Payments"),
    AH_SELL("Sold", true, "Auction"),
    AH_BUY("Bought", false, "Auction"),
    ORDER_FILL("Order filled", true, "Orders"),
    ORDER_PLACE("Order placed", false, "Orders"),
    ORDER_REFUND("Order refund", true, "Orders");

    public final String label;
    public final boolean income;
    public final String group;

    Category(String label, boolean income, String group) {
        this.label = label;
        this.income = income;
        this.group = group;
    }
}
