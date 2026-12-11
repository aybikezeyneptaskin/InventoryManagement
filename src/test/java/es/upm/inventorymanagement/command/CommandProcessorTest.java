package es.upm.inventorymanagement.command;

import es.upm.inventorymanagement.model.Inventory;
import es.upm.inventorymanagement.service.CatalogService;
import es.upm.inventorymanagement.service.InventoryService;
import es.upm.inventorymanagement.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandProcessorTest {
    private final List<List<Object>> calls = new ArrayList<>();
    private CommandProcessor processor;

    @BeforeEach
    void setUp() {
        Inventory inventory = new Inventory();
        calls.clear();
        processor = new CommandProcessor(
                new RecordingCatalog(inventory),
                new RecordingInventory(inventory),
                new RecordingReport(inventory));
    }

    @Test
    void cp01_help() {
        accepted("help", "help");
    }

    @Test
    void cp02_warehouse() {
        accepted("warehouse W01 Madrid", "warehouse", "W01", "Madrid");
    }

    @Test
    void cp03_item() {
        accepted("item P01 Whole_Milk Dairy_Products", "item", "P01", "Whole_Milk", "Dairy_Products");
    }

    @Test
    void cp04_stockInPastDate() {
        accepted("stockin W01 P01 20 20000101", "stockin", "W01", "P01", BigInteger.valueOf(20), LocalDate.of(2000, 1, 1));
    }

    @Test
    void cp05_stockOut() {
        accepted("stockout W01 P01 1", "stockout", "W01", "P01", BigInteger.ONE);
    }

    @Test
    void cp06_transfer() {
        accepted("transfer W01 W02 P01 15", "transfer", "W01", "W02", "P01", BigInteger.valueOf(15));
    }

    @Test
    void cp07_stockSelectors() {
        accepted("stock W01 P01", "stock", "W01", "P01");
        accepted("stock ALL P01", "stock", "ALL", "P01");
    }

    @Test
    void cp08_lowStockSelectorsAndZeroThreshold() {
        accepted("lowstock W01 5", "lowstock", "W01", BigInteger.valueOf(5));
        accepted("lowstock ALL 0", "lowstock", "ALL", BigInteger.ZERO);
    }

    @Test
    void cp09_expiredSelectors() {
        accepted("expired W01 20271231", "expired", "W01", LocalDate.of(2027, 12, 31));
        accepted("expired ALL 20280229", "expired", "ALL", LocalDate.of(2028, 2, 29));
    }

    @Test
    void cp10_reportSelectors() {
        accepted("report W01", "report", "W01");
        accepted("report ALL", "report", "ALL");
    }

    @Test
    void cp11_preserveCase() {
        accepted("warehouse wA1 New_York", "warehouse", "wA1", "New_York");
        accepted("item pA1 MiLk DaIrY", "item", "pA1", "MiLk", "DaIrY");
    }

    @Test
    void cp12_largeQuantity() {
        accepted("stockin W01 P01 2147483648 20271231", "stockin", "W01", "P01", new BigInteger("2147483648"), LocalDate.of(2027, 12, 31));
    }

    @Test
    void cp13_length1023() {
        String name = "A".repeat(1023 - "warehouse W01 ".length());
        accepted("warehouse W01 " + name, "warehouse", "W01", name);
    }

    @Test
    void cp14_length1024() {
        String name = "A".repeat(1024 - "warehouse W01 ".length());
        accepted("warehouse W01 " + name, "warehouse", "W01", name);
    }

    @Test
    void cp15_length1025() {
        rejected("warehouse W01 " + "A".repeat(1025 - "warehouse W01 ".length()));
    }

    @Test
    void cp16_multipleSpaces() {
        rejected("warehouse  W01 Madrid");
    }

    @Test
    void cp17_tabSeparator() {
        rejected("warehouse\tW01 Madrid");
    }

    @Test
    void cp18_leadingSpace() {
        rejected(" warehouse W01 Madrid");
    }

    @Test
    void cp19_trailingSpace() {
        rejected("warehouse W01 Madrid ");
    }

    @Test
    void cp20_otherWhitespace() {
        assertAll(
                () -> rejected("warehouse\u00A0W01 Madrid"),
                () -> rejected("warehouse W01 Mad\t rid"),
                () -> rejected("   "));
    }

    @Test
    void cp21_embeddedSpacesInNamesAndCategories() {
        assertAll(
                () -> rejected("warehouse W01 New York"),
                () -> rejected("item P01 Whole Milk Dairy"),
                () -> rejected("item P01 Milk Dairy Products"));
    }

    @Test
    void cp22_unknownCommand() {
        rejected("unknown W01");
    }

    @Test
    void cp23_missingArguments() {
        rejected("warehouse W01");
    }

    @Test
    void cp24_excessArguments() {
        rejected("help extra");
    }

    @Test
    void cp25_nonIntegerQuantitiesAndThreshold() {
        assertAll(
                () -> rejected("stockin W01 P01 abc 20271231"),
                () -> rejected("stockout W01 P01 1.5"),
                () -> rejected("transfer W01 W02 P01 abc"),
                () -> rejected("lowstock ALL 2.5"));
    }

    @Test
    void cp26_invalidStockInDateFormat() {
        assertAll(
                () -> rejected("stockin W01 P01 1 2027-12-31"),
                () -> rejected("stockin W01 P01 1 2027123"),
                () -> rejected("stockin W01 P01 1 2027AB31"));
    }

    @Test
    void cp27_invalidExpiredDateFormat() {
        assertAll(
                () -> rejected("expired ALL 2027-12-31"),
                () -> rejected("expired ALL 2027123"),
                () -> rejected("expired ALL 2027AB31"));
    }

    @Test
    void cp28_invalidCalendarDates() {
        assertAll(
                () -> rejected("stockin W01 P01 1 20270229"),
                () -> rejected("expired ALL 20271301"));
    }

    private void accepted(String line, Object... expectedCall) {
        calls.clear();
        processor.execute(line);
        assertEquals(List.of(List.of(expectedCall)), calls, "Exactly one es.upm.inventorymanagement.service call with the original/parsed arguments: " + line);
    }

    private void rejected(String line) {
        calls.clear();
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> processor.execute(line), line),
                () -> assertTrue(calls.isEmpty(), "Invalid input must not reach a es.upm.inventorymanagement.service: " + line));
    }

    // Test doubles, not additional production classes or dependencies.
    private class RecordingCatalog extends CatalogService {
        RecordingCatalog(Inventory inventory) { super(inventory); }
        @Override public void printHelp() { calls.add(List.of("help")); }
        @Override public void createWarehouse(String id, String name) { calls.add(List.of("warehouse", id, name)); }
        @Override public void registerProduct(String sku, String name, String category) { calls.add(List.of("item", sku, name, category)); }
    }

    private class RecordingInventory extends InventoryService {
        RecordingInventory(Inventory inventory) { super(inventory); }
        @Override public void stockIn(String id, String sku, BigInteger quantity, LocalDate date) { calls.add(List.of("stockin", id, sku, quantity, date)); }
        @Override public void stockOut(String id, String sku, BigInteger quantity) { calls.add(List.of("stockout", id, sku, quantity)); }
        @Override public void transfer(String source, String destination, String sku, BigInteger quantity) { calls.add(List.of("transfer", source, destination, sku, quantity)); }
    }

    private class RecordingReport extends ReportService {
        RecordingReport(Inventory inventory) { super(inventory); }
        @Override public void stock(String id, String sku) { calls.add(List.of("stock", id, sku)); }
        @Override public void lowStock(String id, BigInteger threshold) { calls.add(List.of("lowstock", id, threshold)); }
        @Override public void expired(String id, LocalDate date) { calls.add(List.of("expired", id, date)); }
        @Override public void report(String id) { calls.add(List.of("report", id)); }
    }
}
