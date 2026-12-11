package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Batch;
import es.upm.inventorymanagement.model.Inventory;
import es.upm.inventorymanagement.model.Product;
import es.upm.inventorymanagement.model.Warehouse;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class ReportService {

    private static final String ALL = "ALL";
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final Inventory inventory;

    public ReportService(Inventory inventory) {
        this.inventory = inventory;
    }

    public void stock(String id, String sku) {
        List<Warehouse> selected = select(id);
        if (selected == null || !validateSku(sku)) {
            return;
        }
        BigInteger total = BigInteger.ZERO;
        for (Warehouse warehouse : selected) {
            BigInteger quantity = quantityOf(warehouse, sku);
            total = total.add(quantity);
            System.out.println("STOCK " + warehouse.getId() + " " + sku + " " + quantity);
        }
        if (ALL.equals(id)) {
            System.out.println("TOTAL " + sku + " " + total);
        }
    }

    public void lowStock(String id, BigInteger threshold) {
        List<Warehouse> selected = select(id);
        if (selected == null || !validateThreshold(threshold)) {
            return;
        }
        boolean found = false;
        for (Warehouse warehouse : selected) {
            for (Product product : sortedProducts()) {
                BigInteger quantity = quantityOf(warehouse, product.getSku());
                if (quantity.compareTo(threshold) <= 0) {
                    System.out.println("LOWSTOCK " + warehouse.getId() + " " + product.getSku() + " "
                            + product.getName() + " " + product.getCategory() + " " + quantity);
                    found = true;
                }
            }
        }
        if (!found) {
            System.out.println("No products at or below threshold " + threshold + ".");
        }
    }

    public void expired(String id, LocalDate date) {
        List<Warehouse> selected = select(id);
        if (selected == null) {
            return;
        }
        boolean found = false;
        for (Warehouse warehouse : selected) {
            for (Batch batch : sortedBatches(warehouse)) {
                if (batch.getExpirationDate().isBefore(date)) {
                    System.out.println("EXPIRED " + warehouse.getId() + " " + batch.getSku() + " "
                            + productOf(batch.getSku()).getName() + " " + batch.getQuantity() + " "
                            + batch.getExpirationDate().format(DATE));
                    found = true;
                }
            }
        }
        if (!found) {
            System.out.println("No expired batches before " + date.format(DATE) + ".");
        }
    }

    public void report(String id) {
        List<Warehouse> selected = select(id);
        if (selected == null) {
            return;
        }
        System.out.println("CATALOGUE " + inventory.getProductCatalogue().size());
        for (Warehouse warehouse : selected) {
            System.out.println("WAREHOUSE " + warehouse.getId() + " " + warehouse.getName());
            for (Batch batch : sortedBatches(warehouse)) {
                Product product = productOf(batch.getSku());
                System.out.println("BATCH " + warehouse.getId() + " " + batch.getSku() + " "
                        + product.getName() + " " + product.getCategory() + " " + batch.getQuantity()
                        + " " + batch.getExpirationDate().format(DATE));
            }
        }
    }

    // Returns every warehouse for ALL, the single selected one, or null after reporting an unknown ID.
    private List<Warehouse> select(String id) {
        if (ALL.equals(id)) {
            return inventory.getWarehouses().values().stream()
                    .sorted(Comparator.comparing(Warehouse::getId))
                    .toList();
        }
        Warehouse warehouse = inventory.getWarehouses().get(id);
        if (warehouse == null) {
            System.out.println("Warehouse with id " + id + " does not exist.");
            return null;
        }
        return List.of(warehouse);
    }

    private boolean validateSku(String sku) {
        if (!inventory.getProductCatalogue().containsKey(sku)) {
            System.out.println("Product with sku " + sku + " does not exist.");
            return false;
        }
        return true;
    }

    private boolean validateThreshold(BigInteger threshold) {
        if (threshold.signum() < 0) {
            System.out.println("Threshold cannot be negative.");
            return false;
        }
        return true;
    }

    private BigInteger quantityOf(Warehouse warehouse, String sku) {
        return warehouse.getBatches().stream()
                .filter(batch -> batch.getSku().equals(sku))
                .map(Batch::getQuantity)
                .reduce(BigInteger.ZERO, BigInteger::add);
    }

    private List<Batch> sortedBatches(Warehouse warehouse) {
        return warehouse.getBatches().stream()
                .sorted(Comparator.comparing(Batch::getExpirationDate).thenComparing(Batch::getSku))
                .toList();
    }

    private List<Product> sortedProducts() {
        return inventory.getProductCatalogue().values().stream()
                .sorted(Comparator.comparing(Product::getSku))
                .toList();
    }

    private Product productOf(String sku) {
        return inventory.getProductCatalogue().get(sku);
    }
}
