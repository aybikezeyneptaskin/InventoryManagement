package es.upm.inventorymanagement.model;

import java.util.ArrayList;
import java.util.List;

public class Warehouse {

    private final String id;
    private final String name;
    private final List<Batch> batches;

    public Warehouse(String id, String name) {
        this.id = id;
        this.name = name;
        this.batches = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Batch> getBatches() {
        return batches;
    }
}