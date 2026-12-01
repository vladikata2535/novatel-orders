package com.vdobrev.novatel.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;

@Entity
public class Plan {

    @Id
    private String code;

    private String name;

    private BigDecimal monthlyPrice;

    private int dataGb;

    private String description;

    protected Plan() {
    }

    public Plan(String code, String name, BigDecimal monthlyPrice, int dataGb, String description) {
        this.code = code;
        this.name = name;
        this.monthlyPrice = monthlyPrice;
        this.dataGb = dataGb;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public int getDataGb() {
        return dataGb;
    }

    public String getDescription() {
        return description;
    }
}
