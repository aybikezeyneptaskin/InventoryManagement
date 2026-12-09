package service;

import model.Inventory;

import java.math.BigInteger;
import java.time.LocalDate;

public class ReportService {

    private final Inventory inventory;

    public ReportService(Inventory inventory) {
        this.inventory = inventory;
    }

    //TODO: stock, lowstock, expired, report
    public void stock(String id, String sku) {}

    public void lowStock(String id, BigInteger threshold) {}

    public void expired(String id, LocalDate date) {}

    public void report(String id) {}
}
