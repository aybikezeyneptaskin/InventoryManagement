package es.upm.inventorymanagement.model;

import java.util.HashMap;
import java.util.Map;

public class Inventory {

    private final Map<String, Product> productCatalogue; // key: SKU, value: Product
    private final Map<String, Warehouse> warehouses; // key: Warehouse ID, value: Warehouse

    public Inventory() {
        this.productCatalogue = new HashMap<>();
        this.warehouses = new HashMap<>();
    }

    public Map<String, Product> getProductCatalogue() {
        return productCatalogue;
    }

    public Map<String, Warehouse> getWarehouses() {
        return warehouses;
    }

    public void addProduct(Product product) {
        productCatalogue.put(product.getSku(), product);
    }

    public void addWarehouse(Warehouse warehouse) {
        warehouses.put(warehouse.getId(), warehouse);
    }
}