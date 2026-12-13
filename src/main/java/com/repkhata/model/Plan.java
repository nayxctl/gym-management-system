package com.repkhata.model;

import java.math.BigDecimal;

/**
 * Represents a membership plan (e.g. MONTHLY-30, QUARTERLY-90).
 */
public class Plan {
    private String planId;
    private String name;
    private int durationDays;
    private int months;
    private BigDecimal price;

    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public int getMonths() {
        return months;
    }

    public void setMonths(int months) {
        this.months = months;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    @Override
    public String toString() {
        return durationDays + " days — " + name + " (" + planId + ")";
    }
}
