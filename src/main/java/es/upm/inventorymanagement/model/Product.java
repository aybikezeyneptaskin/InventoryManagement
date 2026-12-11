package es.upm.inventorymanagement.model;

public class Product {

    private final String sku;
    private final String name;
    private final String category;

    public Product(String sku, String name, String category) {
        this.sku = sku;
        this.name = name;
        this.category = category;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }
}