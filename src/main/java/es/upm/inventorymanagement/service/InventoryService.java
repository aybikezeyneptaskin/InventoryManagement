package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Batch;
import es.upm.inventorymanagement.model.Inventory;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class InventoryService {

    private final Inventory inventory;

    public InventoryService(Inventory inventory) {
        this.inventory = inventory;
    }

    public void stockIn(String warehouseId, String sku, BigInteger quantity, LocalDate expirationDate) {
        if (!validateStockIn(sku, warehouseId, quantity, expirationDate)) {
            return;
        }

        List<Batch> warehouseBatches = inventory.getWarehouses().get(warehouseId).getBatches();
        consolidateBatch(warehouseBatches, new Batch(sku, quantity, expirationDate));
        System.out.println("Stock in completed for sku " + sku + ": " + quantity + " units.");
    }

    public void stockOut(String warehouseId, String sku, BigInteger quantity) {
        if (!validateStockOut(sku, warehouseId, quantity)) {
            return;
        }

        List<Batch> warehouseBatches = inventory.getWarehouses().get(warehouseId).getBatches();
        if (!validateAvailableStock(warehouseBatches, sku, quantity, warehouseId)) {
            return;
        }

        consumeStock(warehouseBatches, sku, quantity);
        System.out.println("Stock out completed for sku " + sku + ": " + quantity + " units.");
    }

    public void transfer(String sourceWarehouseId, String destinationWarehouseId, String sku, BigInteger quantity) {
        if (!validateTransfer(sourceWarehouseId, destinationWarehouseId, sku, quantity)) {
            return;
        }

        List<Batch> sourceBatches = inventory.getWarehouses().get(sourceWarehouseId).getBatches();
        List<Batch> destinationBatches = inventory.getWarehouses().get(destinationWarehouseId).getBatches();

        if (!validateAvailableStock(sourceBatches, sku, quantity, sourceWarehouseId)) {
            return;
        }

        // Plan the complete FEFO transfer without modifying either warehouse.
        List<Batch> plannedBatches = planConsumption(sourceBatches, sku, quantity);

        // All validation is complete. BigInteger additions cannot overflow.
        consumeStock(sourceBatches, sku, quantity);
        for (Batch batch : plannedBatches) {
            consolidateBatch(destinationBatches, batch);
        }
        System.out.println("Transfer completed for sku " + sku + ": " + quantity + " units from "
                + sourceWarehouseId + " to " + destinationWarehouseId + ".");
    }

    private List<Batch> planConsumption(List<Batch> warehouseBatches, String sku, BigInteger quantity) {
        List<Batch> orderedBatches = warehouseBatches.stream()
                .filter(batch -> batch.getSku().equals(sku))
                .sorted(Comparator.comparing(Batch::getExpirationDate))
                .toList();

        List<Batch> consumedBatches = new ArrayList<>();
        BigInteger remainingUnits = quantity;
        for (Batch batch : orderedBatches) {
            if (remainingUnits.signum() == 0) {
                break;
            }
            BigInteger consumedQuantity = batch.getQuantity().min(remainingUnits);
            consumedBatches.add(new Batch(sku, consumedQuantity, batch.getExpirationDate()));
            remainingUnits = remainingUnits.subtract(consumedQuantity);
        }
        return consumedBatches;
    }

    private List<Batch> consumeStock(List<Batch> warehouseBatches, String sku, BigInteger quantity) {
        List<Batch> consumedBatches = planConsumption(warehouseBatches, sku, quantity);
        for (Batch consumed : consumedBatches) {
            Batch original = warehouseBatches.stream()
                    .filter(batch -> batch.getSku().equals(sku)
                            && batch.getExpirationDate().equals(consumed.getExpirationDate()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Missing source batch"));

            BigInteger remaining = original.getQuantity().subtract(consumed.getQuantity());
            if (remaining.signum() == 0) {
                warehouseBatches.remove(original);
            } else {
                original.setQuantity(remaining);
            }
        }
        return consumedBatches;
    }

    private void consolidateBatch(List<Batch> destinationBatches, Batch batch) {
        destinationBatches.stream()
                .filter(existing -> existing.getSku().equals(batch.getSku())
                        && existing.getExpirationDate().equals(batch.getExpirationDate()))
                .findFirst()
                .ifPresentOrElse(existing -> existing.setQuantity(existing.getQuantity().add(batch.getQuantity())),
                        () -> destinationBatches.add(
                                new Batch(batch.getSku(), batch.getQuantity(), batch.getExpirationDate())));
    }

    private boolean validateStockIn(String sku, String warehouseId, BigInteger quantity,
                                    LocalDate expirationDate) {
        if (!validateQuantity(quantity) || !validateSku(sku) || !validateWarehouse(warehouseId)) {
            return false;
        }
        if (expirationDate == null) {
            System.out.println("Expiration date cannot be null.");
            return false;
        }
        return true;
    }

    private boolean validateStockOut(String sku, String warehouseId, BigInteger quantity) {
        return validateQuantity(quantity) && validateSku(sku) && validateWarehouse(warehouseId);
    }

    private boolean validateTransfer(String source, String destination, String sku, BigInteger quantity) {
        if (!validateQuantity(quantity) || !validateSku(sku)
                || !validateWarehouse(source) || !validateWarehouse(destination)) {
            return false;
        }
        if (source.equals(destination)) {
            System.out.println("Source and destination warehouses must be different.");
            return false;
        }
        return true;
    }

    private boolean validateAvailableStock(List<Batch> batches, String sku, BigInteger quantity,
                                           String warehouseId) {
        BigInteger available = batches.stream()
                .filter(batch -> batch.getSku().equals(sku))
                .map(Batch::getQuantity)
                .reduce(BigInteger.ZERO, BigInteger::add);
        if (available.compareTo(quantity) < 0) {
            System.out.println("Insufficient stock for sku " + sku + " in warehouse " + warehouseId
                    + ". Operation ignored.");
            return false;
        }
        return true;
    }

    private boolean validateSku(String sku) {
        if (sku == null || !inventory.getProductCatalogue().containsKey(sku)) {
            System.out.println("Product with sku " + sku + " does not exist.");
            return false;
        }
        return true;
    }

    private boolean validateWarehouse(String warehouseId) {
        if (warehouseId == null || !inventory.getWarehouses().containsKey(warehouseId)) {
            System.out.println("Warehouse with id " + warehouseId + " does not exist.");
            return false;
        }
        return true;
    }

    private boolean validateQuantity(BigInteger quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            System.out.println("Quantity must be greater than zero.");
            return false;
        }
        return true;
    }
}
