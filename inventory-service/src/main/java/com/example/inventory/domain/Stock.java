package com.example.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Stock {

    @Id
    private String productId;
    private int available;

    protected Stock() {
    }

    public Stock(String productId, int available) {
        this.productId = productId;
        this.available = available;
    }

    public boolean canFulfill(int requested) {
        return available >= requested;
    }

    public void decrease(int amount) {
        this.available -= amount;
    }

    public void increase(int amount) {
        this.available += amount;
    }

    public String getProductId() {
        return productId;
    }

    public int getAvailable() {
        return available;
    }
}
