package es.upm.inventorymanagement.model;

import java.math.BigInteger;
import java.time.LocalDate;

public class Batch {

    private final String sku;
    private BigInteger quantity;
    private final LocalDate expirationDate;

    public Batch(String sku, BigInteger quantity,
                 LocalDate expirationDate) {
        this.sku = sku;
        this.quantity = quantity;
        this.expirationDate = expirationDate;
    }

    public String getSku() {
        return sku;
    }

    public BigInteger getQuantity() {
        return quantity;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public void setQuantity(BigInteger quantity) {
        this.quantity = quantity;
    }
}