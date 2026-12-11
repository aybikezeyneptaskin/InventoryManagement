package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Batch;
import es.upm.inventorymanagement.model.Inventory;
import es.upm.inventorymanagement.model.Product;
import es.upm.inventorymanagement.model.Warehouse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class CatalogServiceTest {

    private Inventory inventory;
    private CatalogService catalogService;
    private ByteArrayOutputStream output;
    private PrintStream originalOut;
    private PrintStream capturedOut;

    @BeforeEach
    void setUp() {
        inventory = new Inventory();
        catalogService = new CatalogService(inventory);
        originalOut = System.out;
        output = new ByteArrayOutputStream();
        capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8);
        System.setOut(capturedOut);
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
        capturedOut.close();
    }

    // Warehouse creation

    @Test
    void tc01_createWarehouseInEmptyInventory() {
        catalogService.createWarehouse("W01", "Madrid");

        assertEquals(1, inventory.getWarehouses().size());
        assertEmptyWarehouse("W01", "Madrid");
    }

    @Test
    void tc02_createWarehouseWithExistingWarehouse() {
        seedWarehouse("W01", "Madrid");

        catalogService.createWarehouse("W02", "Barcelona");

        assertEquals(2, inventory.getWarehouses().size());
        assertEmptyWarehouse("W02", "Barcelona");
        assertEmptyWarehouse("W01", "Madrid");
    }

    @Test
    void tc03_rejectDuplicateWarehouseId() {
        seedWarehouse("W01", "Madrid");

        catalogService.createWarehouse("W01", "Barcelona");

        assertEquals(1, inventory.getWarehouses().size());
        assertEmptyWarehouse("W01", "Madrid");
        assertDuplicateError();
    }

    @Test
    void tc04_warehouseIdsAreCaseSensitive() {
        seedWarehouse("W01", "Madrid");

        catalogService.createWarehouse("w01", "Barcelona");

        assertEquals(2, inventory.getWarehouses().size());
        assertEmptyWarehouse("W01", "Madrid");
        assertEmptyWarehouse("w01", "Barcelona");
    }

    @Test
    void tc05_rejectUppercaseReservedWarehouseId() {
        catalogService.createWarehouse("ALL", "Madrid");

        assertTrue(inventory.getWarehouses().isEmpty());
        assertReservedIdError();
    }

    @Test
    void tc06_rejectLowercaseReservedWarehouseId() {
        catalogService.createWarehouse("all", "Madrid");

        assertTrue(inventory.getWarehouses().isEmpty());
        assertReservedIdError();
    }

    @Test
    void tc07_rejectAllMixedCaseReservedWarehouseIds() {
        assertAll("Mixed-case reserved IDs",
                () -> assertReservedVariant("All"),
                () -> assertReservedVariant("aLL"),
                () -> assertReservedVariant("AlL"),
                () -> assertReservedVariant("aLl"),
                () -> assertReservedVariant("ALl"),
                () -> assertReservedVariant("alL"));
    }

    @Test
    void tc08_allowDuplicateWarehouseNames() {
        seedWarehouse("W01", "Madrid");

        catalogService.createWarehouse("W02", "Madrid");

        assertEquals(2, inventory.getWarehouses().size());
        assertEmptyWarehouse("W01", "Madrid");
        assertEmptyWarehouse("W02", "Madrid");
    }

    @Test
    void tc09_allowWarehouseIdContainingAll() {
        catalogService.createWarehouse("ALL01", "Madrid");

        assertEquals(1, inventory.getWarehouses().size());
        assertEmptyWarehouse("ALL01", "Madrid");
    }

    @Test
    void tc10_duplicateWarehouseDoesNotModifyExistingStock() {
        seedProduct("P01", "Milk", "Dairy");
        Warehouse existing = seedWarehouse("W01", "Madrid");
        seedStock(existing);

        catalogService.createWarehouse("W01", "Barcelona");

        assertEquals(1, inventory.getWarehouses().size());
        assertOriginalStock(assertWarehouse("W01", "Madrid"));
        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertDuplicateError();
    }

    // Product registration

    @Test
    void tc11_registerProductInEmptyCatalogue() {
        catalogService.registerProduct("P01", "Milk", "Dairy");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertTrue(inventory.getWarehouses().isEmpty());
    }

    @Test
    void tc12_registerProductWithExistingProduct() {
        seedProduct("P01", "Milk", "Dairy");

        catalogService.registerProduct("P02", "Bread", "Bakery");

        assertEquals(2, inventory.getProductCatalogue().size());
        assertProduct("P02", "Bread", "Bakery");
        assertProduct("P01", "Milk", "Dairy");
    }

    @Test
    void tc13_rejectDuplicateSku() {
        seedProduct("P01", "Milk", "Dairy");

        catalogService.registerProduct("P01", "Bread", "Bakery");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertDuplicateError();
    }

    @Test
    void tc14_skusAreCaseSensitive() {
        seedProduct("P01", "Milk", "Dairy");

        catalogService.registerProduct("p01", "Bread", "Bakery");

        assertEquals(2, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertProduct("p01", "Bread", "Bakery");
    }

    @Test
    void tc15_allowDuplicateProductNames() {
        seedProduct("P01", "Milk", "Dairy");

        catalogService.registerProduct("P02", "Milk", "Dairy");

        assertEquals(2, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertProduct("P02", "Milk", "Dairy");
    }

    @Test
    void tc16_allowProductsInSameCategory() {
        seedProduct("P01", "Milk", "Dairy");

        catalogService.registerProduct("P02", "Cheese", "Dairy");

        assertEquals(2, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertProduct("P02", "Cheese", "Dairy");
    }

    @Test
    void tc17_newProductHasNoStockInExistingWarehouses() {
        seedWarehouse("W01", "Madrid");
        seedWarehouse("W02", "Barcelona");

        catalogService.registerProduct("P01", "Milk", "Dairy");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertEquals(2, inventory.getWarehouses().size());
        assertEmptyWarehouse("W01", "Madrid");
        assertEmptyWarehouse("W02", "Barcelona");
    }

    @Test
    void tc18_allowAllAsProductSku() {
        catalogService.registerProduct("ALL", "Milk", "Dairy");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("ALL", "Milk", "Dairy");
    }

    @Test
    void tc19_preserveProductNameAndCategoryCapitalization() {
        catalogService.registerProduct("P01", "MiLk", "DaIrY");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "MiLk", "DaIrY");
    }

    // CS-TC20 belongs to CommandProcessorTest (input syntax).

    @Test
    void tc21_duplicateProductDoesNotModifyExistingStock() {
        seedProduct("P01", "Milk", "Dairy");
        Warehouse warehouse = seedWarehouse("W01", "Madrid");
        seedStock(warehouse);

        catalogService.registerProduct("P01", "Bread", "Bakery");

        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertEquals(1, inventory.getWarehouses().size());
        assertOriginalStock(assertWarehouse("W01", "Madrid"));
        assertDuplicateError();
    }

    // Help es.upm.inventorymanagement.command

    @Test
    void tc22_printAllSupportedCommandsAndSyntax() {
        catalogService.printHelp();

        assertPrintHelpOutput();
        assertTrue(inventory.getProductCatalogue().isEmpty());
        assertTrue(inventory.getWarehouses().isEmpty());
    }

    @Test
    void tc23_printHelpDoesNotModifyInventory() {
        seedProduct("P01", "Milk", "Dairy");
        Warehouse warehouse = seedWarehouse("W01", "Madrid");
        seedStock(warehouse);

        catalogService.printHelp();

        assertPrintHelpOutput();
        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
        assertEquals(1, inventory.getWarehouses().size());
        assertOriginalStock(assertWarehouse("W01", "Madrid"));
    }

    // Additional requirement-derived scenarios

    @Test
    void tc24_newWarehouseIsEmptyWhenStockExistsElsewhere() {
        seedProduct("P01", "Milk", "Dairy");
        Warehouse existing = seedWarehouse("W01", "Madrid");
        seedStock(existing);

        catalogService.createWarehouse("W02", "Barcelona");

        assertEquals(2, inventory.getWarehouses().size());
        assertEmptyWarehouse("W02", "Barcelona");
        assertOriginalStock(assertWarehouse("W01", "Madrid"));
        assertEquals(1, inventory.getProductCatalogue().size());
        assertProduct("P01", "Milk", "Dairy");
    }

    @Test
    void tc25_newProductDoesNotModifyExistingStock() {
        seedProduct("P01", "Milk", "Dairy");
        Warehouse warehouse = seedWarehouse("W01", "Madrid");
        seedStock(warehouse);

        catalogService.registerProduct("P02", "Bread", "Bakery");

        assertEquals(2, inventory.getProductCatalogue().size());
        assertProduct("P02", "Bread", "Bakery");
        assertProduct("P01", "Milk", "Dairy");
        assertEquals(1, inventory.getWarehouses().size());
        // Exactly the original P01 batch remains; there is no P02 stock.
        assertOriginalStock(assertWarehouse("W01", "Madrid"));
    }

    // Test-only fixture and assertion helpers.
    // Set up the state directly, without calling the es.upm.inventorymanagement.service under test.

    private void assertReservedVariant(String id) {
        // Each variation starts with an independent, empty inventory.
        inventory = new Inventory();
        catalogService = new CatalogService(inventory);
        output.reset();

        catalogService.createWarehouse(id, "Madrid");

        assertTrue(inventory.getWarehouses().isEmpty(),
                "Reserved warehouse ID was accepted: " + id);
        assertReservedIdError();
    }

    private Warehouse seedWarehouse(String id, String name) {
        Warehouse warehouse = new Warehouse(id, name);
        inventory.getWarehouses().put(id, warehouse);
        return warehouse;
    }

    private Product seedProduct(String sku, String name, String category) {
        Product product = new Product(sku, name, category);
        inventory.getProductCatalogue().put(sku, product);
        return product;
    }

    private void seedStock(Warehouse warehouse) {
        warehouse.getBatches().add(new Batch(
                "P01", BigInteger.TEN, LocalDate.of(2027, 12, 31)));
    }

    private Warehouse assertWarehouse(String id, String name) {
        Warehouse warehouse = inventory.getWarehouses().get(id);
        assertNotNull(warehouse, "Missing warehouse: " + id);
        assertEquals(id, warehouse.getId());
        assertEquals(name, warehouse.getName());
        return warehouse;
    }

    private void assertEmptyWarehouse(String id, String name) {
        assertTrue(assertWarehouse(id, name).getBatches().isEmpty(),
                "Warehouse must have no batches: " + id);
    }

    private void assertProduct(String sku, String name, String category) {
        Product product = inventory.getProductCatalogue().get(sku);
        assertNotNull(product, "Missing product: " + sku);
        assertEquals(sku, product.getSku());
        assertEquals(name, product.getName());
        assertEquals(category, product.getCategory());
    }

    private void assertOriginalStock(Warehouse warehouse) {
        assertEquals(1, warehouse.getBatches().size());
        Batch batch = warehouse.getBatches().get(0);
        assertEquals("P01", batch.getSku());
        assertEquals(BigInteger.TEN, batch.getQuantity());
        assertEquals(LocalDate.of(2027, 12, 31), batch.getExpirationDate());
    }

    private String observedOutput() {
        capturedOut.flush();
        return output.toString(StandardCharsets.UTF_8);
    }

    private void assertDuplicateError() {
        String message = observedOutput().toLowerCase(Locale.ROOT);
        assertTrue(message.contains("already exists") || message.contains("duplicate"),
                "Expected duplicate error on stdout, observed: " + observedOutput());
    }

    private void assertReservedIdError() {
        String message = observedOutput().toLowerCase(Locale.ROOT);
        assertTrue(message.contains("reserved") || message.contains("invalid")
                        || message.contains("not allowed") || message.contains("cannot be all"),
                "Expected reserved ID error on stdout, observed: " + observedOutput());
    }

    private void assertPrintHelpOutput() {
        List<String> expected = List.of(
                "help",
                "warehouse <warehouse_id> <name>",
                "item <sku> <name> <category>",
                "stockin <warehouse_id> <sku> <quantity> <expiration_date>",
                "stockout <warehouse_id> <sku> <quantity>",
                "transfer <source_id> <destination_id> <sku> <quantity>",
                "stock <warehouse_id|ALL> <sku>",
                "lowstock <warehouse_id|ALL> <threshold>",
                "expired <warehouse_id|ALL> <as_of_date>",
                "report <warehouse_id|ALL>"
        );
        List<String> actual = observedOutput().lines()
                .map(line -> line.strip().replaceAll("\\s+", " "))
                .toList();
        for (String syntax : expected) {
            assertTrue(actual.contains(syntax), "Missing help syntax: " + syntax);
        }
    }
}
