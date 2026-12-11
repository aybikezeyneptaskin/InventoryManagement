package es.upm.inventorymanagement.service;

import es.upm.inventorymanagement.model.Batch;
import es.upm.inventorymanagement.model.Inventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.*;

/** One JUnit test per documented case IS-TC01 through IS-TC30. */
class InventoryServiceTest {
    private static final String SKU = "P01";
    private static final String OTHER_SKU = "P02";
    private static final String SOURCE = "W01";
    private static final String DESTINATION = "W02";
    private static final String UNKNOWN = "UNKNOWN";
    private static final LocalDate EARLY = LocalDate.of(2020, 1, 10);
    private static final LocalDate MIDDLE = LocalDate.of(2027, 2, 15);
    private static final LocalDate LATE = LocalDate.of(2027, 3, 20);

    private InventoryService service;
    private List<Batch> sourceBatches;
    private List<Batch> destinationBatches;

    @BeforeEach
    void setUp() {
        Inventory inventory = mock(Inventory.class, RETURNS_DEEP_STUBS);
        sourceBatches = new ArrayList<>();
        destinationBatches = new ArrayList<>();
        when(inventory.getWarehouses().containsKey(SOURCE)).thenReturn(true);
        when(inventory.getWarehouses().containsKey(DESTINATION)).thenReturn(true);
        when(inventory.getWarehouses().get(SOURCE).getBatches()).thenReturn(sourceBatches);
        when(inventory.getWarehouses().get(DESTINATION).getBatches()).thenReturn(destinationBatches);
        when(inventory.getProductCatalogue().containsKey(SKU)).thenReturn(true);
        when(inventory.getProductCatalogue().containsKey(OTHER_SKU)).thenReturn(true);
        service = new InventoryService(inventory);
    }

    private static BigInteger n(long value) { return BigInteger.valueOf(value); }
    private static Batch batch(String sku, LocalDate date, long quantity) {
        return new Batch(sku, n(quantity), date);
    }
    private static Batch batch(LocalDate date, long quantity) { return batch(SKU, date, quantity); }
    private static BigInteger quantityAt(List<Batch> batches, String sku, LocalDate date) {
        return batches.stream().filter(b -> sku.equals(b.getSku()) && date.equals(b.getExpirationDate()))
                .map(Batch::getQuantity).reduce(BigInteger.ZERO, BigInteger::add);
    }
    private static BigInteger quantityAt(List<Batch> batches, LocalDate date) {
        return quantityAt(batches, SKU, date);
    }
    private static BigInteger total(List<Batch> batches, String sku) {
        return batches.stream().filter(b -> sku.equals(b.getSku()))
                .map(Batch::getQuantity).reduce(BigInteger.ZERO, BigInteger::add);
    }
    private static void assertBatch(List<Batch> batches, LocalDate date, long expected) {
        assertEquals(n(expected), quantityAt(batches, date));
    }
    private void seedThree() {
        sourceBatches.add(batch(LATE, 30));
        sourceBatches.add(batch(EARLY, 10));
        sourceBatches.add(batch(MIDDLE, 20));
    }

    @Test @DisplayName("IS-TC01 - Create a new batch")
    void isTc01() {
        service.stockIn(SOURCE, SKU, n(20), MIDDLE);
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 20);
    }

    @Test @DisplayName("IS-TC02 - Consolidate matching SKU and expiration")
    void isTc02() {
        sourceBatches.add(batch(MIDDLE, 20));
        service.stockIn(SOURCE, SKU, n(15), MIDDLE);
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 35);
    }

    @Test @DisplayName("IS-TC03 - Separate batches with different expiration")
    void isTc03() {
        sourceBatches.add(batch(MIDDLE, 20));
        service.stockIn(SOURCE, SKU, n(15), LATE);
        assertEquals(2, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 20);
        assertBatch(sourceBatches, LATE, 15);
    }

    @Test @DisplayName("IS-TC04 - Accept past expiration dates")
    void isTc04() {
        service.stockIn(SOURCE, SKU, n(10), EARLY);
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, EARLY, 10);
    }

    @Test @DisplayName("IS-TC05 - Reject zero stock-in quantity")
    void isTc05() {
        sourceBatches.add(batch(MIDDLE, 10));
        service.stockIn(SOURCE, SKU, BigInteger.ZERO, MIDDLE);
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 10);
    }

    @Test @DisplayName("IS-TC06 - Reject negative stock-in quantity")
    void isTc06() {
        sourceBatches.add(batch(MIDDLE, 10));
        service.stockIn(SOURCE, SKU, n(-1), MIDDLE);
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 10);
    }

    @Test @DisplayName("IS-TC07 - Reject nonexistent warehouse on stock-in")
    void isTc07() {
        service.stockIn(UNKNOWN, SKU, n(10), MIDDLE);
        assertTrue(sourceBatches.isEmpty());
        assertTrue(destinationBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC08 - Reject unregistered SKU on stock-in")
    void isTc08() {
        service.stockIn(SOURCE, UNKNOWN, n(10), MIDDLE);
        assertTrue(sourceBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC09 - Reject null expiration date")
    void isTc09() {
        service.stockIn(SOURCE, SKU, n(10), null);
        assertTrue(sourceBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC10 - Support BigInteger quantities larger than long")
    void isTc10() {
        BigInteger huge = n(Long.MAX_VALUE).add(BigInteger.ONE);
        service.stockIn(SOURCE, SKU, huge, MIDDLE);
        service.stockIn(SOURCE, SKU, huge, MIDDLE);
        assertEquals(1, sourceBatches.size());
        assertEquals(huge.multiply(BigInteger.TWO), quantityAt(sourceBatches, MIDDLE));
    }

    @Test @DisplayName("IS-TC11 - Partially consume a single batch")
    void isTc11() {
        sourceBatches.add(batch(MIDDLE, 20));
        service.stockOut(SOURCE, SKU, n(5));
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, MIDDLE, 15);
    }

    @Test @DisplayName("IS-TC12 - Remove exactly consumed batch")
    void isTc12() {
        sourceBatches.add(batch(EARLY, 10));
        sourceBatches.add(batch(MIDDLE, 20));
        service.stockOut(SOURCE, SKU, n(10));
        assertEquals(1, sourceBatches.size());
        assertBatch(sourceBatches, EARLY, 0);
        assertBatch(sourceBatches, MIDDLE, 20);
    }

    @Test @DisplayName("IS-TC13 - Consume multiple batches using FEFO")
    void isTc13() {
        sourceBatches.add(batch(EARLY, 10));
        sourceBatches.add(batch(MIDDLE, 20));
        sourceBatches.add(batch(LATE, 30));
        service.stockOut(SOURCE, SKU, n(25));
        assertEquals(2, sourceBatches.size());
        assertBatch(sourceBatches, EARLY, 0);
        assertBatch(sourceBatches, MIDDLE, 5);
        assertBatch(sourceBatches, LATE, 30);
    }

    @Test @DisplayName("IS-TC14 - FEFO ignores insertion order")
    void isTc14() {
        seedThree();
        service.stockOut(SOURCE, SKU, n(15));
        assertEquals(2, sourceBatches.size());
        assertBatch(sourceBatches, EARLY, 0);
        assertBatch(sourceBatches, MIDDLE, 15);
        assertBatch(sourceBatches, LATE, 30);
    }

    @Test @DisplayName("IS-TC15 - Consume all available stock")
    void isTc15() {
        seedThree();
        service.stockOut(SOURCE, SKU, n(60));
        assertTrue(sourceBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC16 - Insufficient stock leaves every batch unchanged")
    void isTc16() {
        seedThree();
        service.stockOut(SOURCE, SKU, n(61));
        assertEquals(3, sourceBatches.size());
        assertBatch(sourceBatches, EARLY, 10);
        assertBatch(sourceBatches, MIDDLE, 20);
        assertBatch(sourceBatches, LATE, 30);
    }

    @Test @DisplayName("IS-TC17 - Reject stock-out with no stock")
    void isTc17() {
        service.stockOut(SOURCE, SKU, n(1));
        assertTrue(sourceBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC18 - Reject zero and negative stock-out quantities")
    void isTc18() {
        sourceBatches.add(batch(MIDDLE, 10));
        service.stockOut(SOURCE, SKU, BigInteger.ZERO);
        assertBatch(sourceBatches, MIDDLE, 10);
        service.stockOut(SOURCE, SKU, n(-2));
        assertBatch(sourceBatches, MIDDLE, 10);
    }

    @Test @DisplayName("IS-TC19 - Reject missing warehouse or SKU on stock-out")
    void isTc19() {
        sourceBatches.add(batch(MIDDLE, 10));
        service.stockOut(UNKNOWN, SKU, n(2));
        assertBatch(sourceBatches, MIDDLE, 10);
        service.stockOut(SOURCE, UNKNOWN, n(2));
        assertBatch(sourceBatches, MIDDLE, 10);
    }

    @Test @DisplayName("IS-TC20 - Stock-out leaves unrelated SKU and warehouse unchanged")
    void isTc20() {
        sourceBatches.add(batch(MIDDLE, 10));
        sourceBatches.add(batch(OTHER_SKU, MIDDLE, 40));
        destinationBatches.add(batch(MIDDLE, 50));
        service.stockOut(SOURCE, SKU, n(4));
        assertBatch(sourceBatches, MIDDLE, 6);
        assertEquals(n(40), quantityAt(sourceBatches, OTHER_SKU, MIDDLE));
        assertBatch(destinationBatches, MIDDLE, 50);
    }

    @Test @DisplayName("IS-TC21 - Partial transfer preserves expiration date")
    void isTc21() {
        sourceBatches.add(batch(MIDDLE, 20));
        service.transfer(SOURCE, DESTINATION, SKU, n(5));
        assertBatch(sourceBatches, MIDDLE, 15);
        assertBatch(destinationBatches, MIDDLE, 5);
        assertEquals(1, destinationBatches.size());
    }

    @Test @DisplayName("IS-TC22 - Transfer multiple batches following FEFO")
    void isTc22() {
        seedThree();
        service.transfer(SOURCE, DESTINATION, SKU, n(25));
        assertBatch(sourceBatches, EARLY, 0);
        assertBatch(sourceBatches, MIDDLE, 5);
        assertBatch(sourceBatches, LATE, 30);
        assertBatch(destinationBatches, EARLY, 10);
        assertBatch(destinationBatches, MIDDLE, 15);
        assertEquals(2, destinationBatches.size());
    }

    @Test @DisplayName("IS-TC23 - Consolidate matching destination batch")
    void isTc23() {
        sourceBatches.add(batch(MIDDLE, 20));
        destinationBatches.add(batch(MIDDLE, 15));
        service.transfer(SOURCE, DESTINATION, SKU, n(10));
        assertBatch(sourceBatches, MIDDLE, 10);
        assertBatch(destinationBatches, MIDDLE, 25);
        assertEquals(1, destinationBatches.size());
    }

    @Test @DisplayName("IS-TC24 - Create destination batch when none matches")
    void isTc24() {
        sourceBatches.add(batch(EARLY, 10));
        destinationBatches.add(batch(LATE, 7));
        service.transfer(SOURCE, DESTINATION, SKU, n(4));
        assertEquals(2, destinationBatches.size());
        assertBatch(destinationBatches, EARLY, 4);
        assertBatch(destinationBatches, LATE, 7);
        assertBatch(sourceBatches, EARLY, 6);
    }

    @Test @DisplayName("IS-TC25 - Transfer all stock and remove empty source batches")
    void isTc25() {
        sourceBatches.add(batch(EARLY, 10));
        sourceBatches.add(batch(MIDDLE, 20));
        service.transfer(SOURCE, DESTINATION, SKU, n(30));
        assertTrue(sourceBatches.isEmpty());
        assertBatch(destinationBatches, EARLY, 10);
        assertBatch(destinationBatches, MIDDLE, 20);
    }

    @Test @DisplayName("IS-TC26 - Insufficient transfer is atomic")
    void isTc26() {
        sourceBatches.add(batch(EARLY, 10));
        destinationBatches.add(batch(EARLY, 20));
        service.transfer(SOURCE, DESTINATION, SKU, n(15));
        assertEquals(1, sourceBatches.size());
        assertEquals(1, destinationBatches.size());
        assertBatch(sourceBatches, EARLY, 10);
        assertBatch(destinationBatches, EARLY, 20);
    }

    @Test @DisplayName("IS-TC27 - Reject transfer to same warehouse")
    void isTc27() {
        sourceBatches.add(batch(EARLY, 10));
        service.transfer(SOURCE, SOURCE, SKU, n(5));
        assertBatch(sourceBatches, EARLY, 10);
        assertTrue(destinationBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC28 - Reject nonexistent source or destination")
    void isTc28() {
        sourceBatches.add(batch(EARLY, 10));
        service.transfer(UNKNOWN, DESTINATION, SKU, n(5));
        assertBatch(sourceBatches, EARLY, 10);
        assertTrue(destinationBatches.isEmpty());
        service.transfer(SOURCE, UNKNOWN, SKU, n(5));
        assertBatch(sourceBatches, EARLY, 10);
        assertTrue(destinationBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC29 - Reject unknown SKU and invalid transfer quantity")
    void isTc29() {
        sourceBatches.add(batch(EARLY, 10));
        service.transfer(SOURCE, DESTINATION, UNKNOWN, n(5));
        assertBatch(sourceBatches, EARLY, 10);
        service.transfer(SOURCE, DESTINATION, SKU, BigInteger.ZERO);
        assertBatch(sourceBatches, EARLY, 10);
        service.transfer(SOURCE, DESTINATION, SKU, n(-1));
        assertBatch(sourceBatches, EARLY, 10);
        assertTrue(destinationBatches.isEmpty());
    }

    @Test @DisplayName("IS-TC30 - Successful transfer conserves total stock")
    void isTc30() {
        seedThree();
        destinationBatches.add(batch(MIDDLE, 15));
        destinationBatches.add(batch(LATE, 7));
        BigInteger before = total(sourceBatches, SKU).add(total(destinationBatches, SKU));
        service.transfer(SOURCE, DESTINATION, SKU, n(25));
        BigInteger after = total(sourceBatches, SKU).add(total(destinationBatches, SKU));
        assertEquals(n(82), before);
        assertEquals(before, after);
        assertEquals(n(35), total(sourceBatches, SKU));
        assertEquals(n(47), total(destinationBatches, SKU));
    }

    // Iteration 2: additional branch-coverage test cases.

    @Test @DisplayName("IS-TC31 - Reject null SKU without changing inventory")
    void isTc31() {
        sourceBatches.add(batch(LocalDate.of(2027, 1, 10), 10));

        service.stockOut(SOURCE, null, n(5));

        assertEquals(1, sourceBatches.size());
        assertEquals(n(10), quantityAt(sourceBatches, LocalDate.of(2027, 1, 10)));
    }

    @Test @DisplayName("IS-TC32 - Reject null warehouse ID without changing inventory")
    void isTc32() {
        sourceBatches.add(batch(LocalDate.of(2027, 1, 10), 10));

        service.stockOut(null, SKU, n(5));

        assertEquals(1, sourceBatches.size());
        assertEquals(n(10), quantityAt(sourceBatches, LocalDate.of(2027, 1, 10)));
    }

    @Test @DisplayName("IS-TC33 - Reject null quantity without changing inventory")
    void isTc33() {
        sourceBatches.add(batch(LocalDate.of(2027, 1, 10), 10));

        service.stockOut(SOURCE, SKU, null);

        assertEquals(1, sourceBatches.size());
        assertEquals(n(10), quantityAt(sourceBatches, LocalDate.of(2027, 1, 10)));
    }

    @Test @DisplayName("IS-TC34 - Skip other SKU during source batch lookup")
    void isTc34() {
        LocalDate p02Expiration = LocalDate.of(2027, 1, 10);
        LocalDate p01Expiration = LocalDate.of(2027, 2, 15);
        // Insertion order matters: the first batch fails the SKU predicate.
        sourceBatches.add(batch(OTHER_SKU, p02Expiration, 20));
        sourceBatches.add(batch(SKU, p01Expiration, 10));

        service.stockOut(SOURCE, SKU, n(5));

        assertEquals(2, sourceBatches.size());
        assertEquals(n(20), quantityAt(sourceBatches, OTHER_SKU, p02Expiration));
        assertEquals(n(5), quantityAt(sourceBatches, SKU, p01Expiration));
    }

    @Test @DisplayName("IS-TC35 - Do not consolidate different SKUs with matching expiration")
    void isTc35() {
        LocalDate expiration = LocalDate.of(2027, 1, 10);
        sourceBatches.add(batch(OTHER_SKU, expiration, 20));

        service.stockIn(SOURCE, SKU, n(10), expiration);

        assertEquals(2, sourceBatches.size());
        assertEquals(n(20), quantityAt(sourceBatches, OTHER_SKU, expiration));
        assertEquals(n(10), quantityAt(sourceBatches, SKU, expiration));
    }
}
