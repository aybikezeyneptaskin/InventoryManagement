package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Batch;
import es.upm.inventorymanagement.model.Inventory;
import es.upm.inventorymanagement.model.Product;
import es.upm.inventorymanagement.model.Warehouse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** One JUnit test per documented case RS-TC01 through RS-TC29. */
class ReportServiceTest {

    private static final LocalDate EARLY = LocalDate.of(2027, 1, 10);
    private static final LocalDate MIDDLE = LocalDate.of(2027, 2, 15);
    private static final LocalDate LATE = LocalDate.of(2027, 3, 20);

    private Inventory inventory;
    private ReportService service;
    private ByteArrayOutputStream output;
    private PrintStream originalOut;
    private PrintStream capturedOut;

    @BeforeEach
    void setUp() {
        inventory = new Inventory();
        service = new ReportService(inventory);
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

    // stock

    @Test @DisplayName("RS-TC01 - Total of a single batch at one warehouse")
    void rsTc01() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 10, MIDDLE);

        service.stock("W01", "P01");

        assertOutput("STOCK W01 P01 10");
    }

    @Test @DisplayName("RS-TC02 - Sum every batch of the SKU and ignore other SKUs")
    void rsTc02() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedProduct("P02", "Bread", "Bakery");
        seedBatch("W01", "P01", 10, EARLY);
        seedBatch("W01", "P01", 20, LATE);
        seedBatch("W01", "P02", 99, MIDDLE);

        service.stock("W01", "P01");

        assertOutput("STOCK W01 P01 30");
    }

    @Test @DisplayName("RS-TC03 - Registered product with no batch reports zero")
    void rsTc03() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");

        service.stock("W01", "P01");

        assertOutput("STOCK W01 P01 0");
    }

    @Test @DisplayName("RS-TC04 - ALL reports each warehouse by ID and the overall total")
    void rsTc04() {
        seedWarehouse("W02", "Barcelona");
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W02", "P01", 5, MIDDLE);
        seedBatch("W01", "P01", 10, MIDDLE);

        service.stock("ALL", "P01");

        assertOutput("STOCK W01 P01 10", "STOCK W02 P01 5", "TOTAL P01 15");
    }

    @Test @DisplayName("RS-TC05 - ALL with no warehouses reports a zero total")
    void rsTc05() {
        seedProduct("P01", "Milk", "Dairy");

        service.stock("ALL", "P01");

        assertOutput("TOTAL P01 0");
    }

    @Test @DisplayName("RS-TC06 - Reject nonexistent warehouse on stock")
    void rsTc06() {
        seedProduct("P01", "Milk", "Dairy");

        service.stock("W99", "P01");

        assertOutput("Warehouse with id W99 does not exist.");
    }

    @Test @DisplayName("RS-TC07 - Reject unregistered SKU on stock")
    void rsTc07() {
        seedWarehouse("W01", "Madrid");

        service.stock("W01", "P99");

        assertOutput("Product with sku P99 does not exist.");
    }

    @Test @DisplayName("RS-TC08 - Unknown warehouse is reported before the SKU is checked")
    void rsTc08() {
        service.stock("W99", "P99");

        assertOutput("Warehouse with id W99 does not exist.");
    }

    // lowstock

    @Test @DisplayName("RS-TC09 - List a product below the threshold")
    void rsTc09() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 4, MIDDLE);

        service.lowStock("W01", n(5));

        assertOutput("LOWSTOCK W01 P01 Milk Dairy 4");
    }

    @Test @DisplayName("RS-TC10 - List a product exactly at the threshold")
    void rsTc10() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 5, MIDDLE);

        service.lowStock("W01", n(5));

        assertOutput("LOWSTOCK W01 P01 Milk Dairy 5");
    }

    @Test @DisplayName("RS-TC11 - Skip a product above the threshold and print the notice")
    void rsTc11() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 6, MIDDLE);

        service.lowStock("W01", n(5));

        assertOutput("No products at or below threshold 5.");
    }

    @Test @DisplayName("RS-TC12 - Threshold zero lists a product with no stock")
    void rsTc12() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");

        service.lowStock("W01", BigInteger.ZERO);

        assertOutput("LOWSTOCK W01 P01 Milk Dairy 0");
    }

    @Test @DisplayName("RS-TC13 - List matching products ordered by SKU")
    void rsTc13() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P02", "Bread", "Bakery");
        seedProduct("P01", "Milk", "Dairy");
        seedProduct("P03", "Cheese", "Dairy");
        seedBatch("W01", "P01", 2, MIDDLE);
        seedBatch("W01", "P02", 3, MIDDLE);
        seedBatch("W01", "P03", 50, MIDDLE);

        service.lowStock("W01", n(3));

        assertOutput("LOWSTOCK W01 P01 Milk Dairy 2", "LOWSTOCK W01 P02 Bread Bakery 3");
    }

    @Test @DisplayName("RS-TC14 - ALL checks each warehouse separately, ordered by ID")
    void rsTc14() {
        seedWarehouse("W02", "Barcelona");
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 1, MIDDLE);
        seedBatch("W02", "P01", 7, MIDDLE);

        service.lowStock("ALL", n(5));

        assertOutput("LOWSTOCK W01 P01 Milk Dairy 1");
    }

    @Test @DisplayName("RS-TC15 - Reject nonexistent warehouse on lowstock")
    void rsTc15() {
        seedProduct("P01", "Milk", "Dairy");

        service.lowStock("W99", n(5));

        assertOutput("Warehouse with id W99 does not exist.");
    }

    @Test @DisplayName("RS-TC16 - Reject negative threshold")
    void rsTc16() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");

        service.lowStock("W01", n(-1));

        assertOutput("Threshold cannot be negative.");
    }

    @Test @DisplayName("RS-TC17 - Empty catalogue prints the lowstock notice")
    void rsTc17() {
        seedWarehouse("W01", "Madrid");

        service.lowStock("W01", n(5));

        assertOutput("No products at or below threshold 5.");
    }

    // expired

    @Test @DisplayName("RS-TC18 - List a batch expiring before the given date")
    void rsTc18() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 10, EARLY);

        service.expired("W01", MIDDLE);

        assertOutput("EXPIRED W01 P01 Milk 10 20270110");
    }

    @Test @DisplayName("RS-TC19 - A batch expiring on the given date is not expired")
    void rsTc19() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 10, MIDDLE);

        service.expired("W01", MIDDLE);

        assertOutput("No expired batches before 20270215.");
    }

    @Test @DisplayName("RS-TC20 - A batch expiring after the given date is not expired")
    void rsTc20() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W01", "P01", 10, LATE);

        service.expired("W01", MIDDLE);

        assertOutput("No expired batches before 20270215.");
    }

    @Test @DisplayName("RS-TC21 - ALL lists every warehouse, ordered by date then SKU")
    void rsTc21() {
        seedWarehouse("W02", "Barcelona");
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedProduct("P02", "Bread", "Bakery");
        seedBatch("W01", "P02", 3, EARLY);
        seedBatch("W01", "P01", 2, EARLY);
        seedBatch("W01", "P01", 1, MIDDLE);
        seedBatch("W02", "P01", 8, EARLY);
        seedBatch("W02", "P01", 9, LATE);

        service.expired("ALL", MIDDLE);

        assertOutput("EXPIRED W01 P01 Milk 2 20270110",
                "EXPIRED W01 P02 Bread 3 20270110",
                "EXPIRED W02 P01 Milk 8 20270110");
    }

    @Test @DisplayName("RS-TC22 - Reject nonexistent warehouse on expired")
    void rsTc22() {
        service.expired("W99", MIDDLE);

        assertOutput("Warehouse with id W99 does not exist.");
    }

    @Test @DisplayName("RS-TC23 - Warehouse without batches prints the expired notice")
    void rsTc23() {
        seedWarehouse("W01", "Madrid");

        service.expired("W01", MIDDLE);

        assertOutput("No expired batches before 20270215.");
    }

    // report

    @Test @DisplayName("RS-TC24 - Report one warehouse with its batches ordered by date then SKU")
    void rsTc24() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedProduct("P02", "Bread", "Bakery");
        seedBatch("W01", "P01", 10, LATE);
        seedBatch("W01", "P02", 5, EARLY);
        seedBatch("W01", "P01", 7, EARLY);

        service.report("W01");

        assertOutput("CATALOGUE 2",
                "WAREHOUSE W01 Madrid",
                "BATCH W01 P01 Milk Dairy 7 20270110",
                "BATCH W01 P02 Bread Bakery 5 20270110",
                "BATCH W01 P01 Milk Dairy 10 20270320");
    }

    @Test @DisplayName("RS-TC25 - Report an empty warehouse")
    void rsTc25() {
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");

        service.report("W01");

        assertOutput("CATALOGUE 1", "WAREHOUSE W01 Madrid");
    }

    @Test @DisplayName("RS-TC26 - ALL report includes empty warehouses, ordered by ID")
    void rsTc26() {
        seedWarehouse("W02", "Barcelona");
        seedWarehouse("W01", "Madrid");
        seedProduct("P01", "Milk", "Dairy");
        seedBatch("W02", "P01", 4, MIDDLE);

        service.report("ALL");

        assertOutput("CATALOGUE 1",
                "WAREHOUSE W01 Madrid",
                "WAREHOUSE W02 Barcelona",
                "BATCH W02 P01 Milk Dairy 4 20270215");
    }

    @Test @DisplayName("RS-TC27 - ALL report without warehouses prints only the catalogue size")
    void rsTc27() {
        seedProduct("P01", "Milk", "Dairy");

        service.report("ALL");

        assertOutput("CATALOGUE 1");
    }

    @Test @DisplayName("RS-TC28 - Reject nonexistent warehouse on report")
    void rsTc28() {
        service.report("W99");

        assertOutput("Warehouse with id W99 does not exist.");
    }

    @Test @DisplayName("RS-TC29 - Report an empty catalogue")
    void rsTc29() {
        seedWarehouse("W01", "Madrid");

        service.report("W01");

        assertOutput("CATALOGUE 0", "WAREHOUSE W01 Madrid");
    }

    // Test-only fixture and assertion helpers.
    // Set up the state directly, without calling the es.upm.inventorymanagement.service under test.

    private static BigInteger n(long value) {
        return BigInteger.valueOf(value);
    }

    private void seedWarehouse(String id, String name) {
        inventory.getWarehouses().put(id, new Warehouse(id, name));
    }

    private void seedProduct(String sku, String name, String category) {
        inventory.getProductCatalogue().put(sku, new Product(sku, name, category));
    }

    private void seedBatch(String warehouseId, String sku, long quantity, LocalDate expirationDate) {
        inventory.getWarehouses().get(warehouseId).getBatches()
                .add(new Batch(sku, n(quantity), expirationDate));
    }

    private void assertOutput(String... expected) {
        capturedOut.flush();
        List<String> actual = output.toString(StandardCharsets.UTF_8).lines().toList();
        assertEquals(List.of(expected), actual);
    }
}
