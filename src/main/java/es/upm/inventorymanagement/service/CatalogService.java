package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Inventory;
import es.upm.inventorymanagement.model.Product;
import es.upm.inventorymanagement.model.Warehouse;

public class CatalogService {

    private final Inventory inventory;

    public CatalogService(Inventory inventory) {
        this.inventory = inventory;
    }
    
    // create warehouse
    public void createWarehouse(String warehouseId, String warehouseName) {
        // warehouse ID should be unique. if ID exists print error and dont create a warehouse
        if(inventory.getWarehouses().containsKey(warehouseId)) {
            System.out.println("Warehouse with id " + warehouseId + " already exists. Warehouse creation ignored.");
            return;
        }
        // ALL is a reserved word and cannot be used as a warehouse ID. if ID is ALL print error and dont create a warehouse
        else if(warehouseId.equalsIgnoreCase("ALL")) {
            System.out.println("Warehouse ID cannot be ALL. Warehouse creation ignored.");
            return;
        }
        Warehouse warehouse = new Warehouse(warehouseId, warehouseName);
        inventory.addWarehouse(warehouse);
    }

    // register a product in the shared catalogue with no stock
    public void registerProduct(String sku, String productName, String category) {
        // if sku already exists print error and es.upm.inventorymanagement.command is ignored
        if(inventory.getProductCatalogue().containsKey(sku)) {
            System.out.println("Product with sku " + sku + " already exists. Product registration ignored.");
            return;
        }
        Product product = new Product(sku, productName, category);
        inventory.addProduct(product);
    }

    // print list of supported commands and their syntax
    public void printHelp() {
        System.out.println("Supported commands:");
        System.out.println("help");
        System.out.println("warehouse <warehouse_id> <name>");
        System.out.println("item <sku> <name> <category>");
        System.out.println("stockin <warehouse_id> <sku> <quantity> <expiration_date>");
        System.out.println("stockout <warehouse_id> <sku> <quantity>");
        System.out.println("transfer <source_id> <destination_id> <sku> <quantity>");
        System.out.println("stock <warehouse_id|ALL> <sku>");
        System.out.println("lowstock <warehouse_id|ALL> <threshold>");
        System.out.println("expired <warehouse_id|ALL> <as_of_date>");
        System.out.println("report <warehouse_id|ALL>");
    }

}