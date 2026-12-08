
import model.Inventory;
import service.CatalogService;
import service.InventoryService;
import service.ReportService;
import command.CommandProcessor;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.InvalidPathException;

public class Main {

    public static void main(String[] args) {

        if (args.length != 1) {
            System.out.println("ERROR: Usage: inventory <input-file>");
            System.exit(1);
        }

        Inventory inventory = new Inventory();

        CatalogService catalogService = new CatalogService(inventory);
        InventoryService inventoryService = new InventoryService(inventory);
        ReportService reportService = new ReportService(inventory);

        CommandProcessor processor = new CommandProcessor(catalogService, inventoryService, reportService);

        try (BufferedReader reader = Files.newBufferedReader(Path.of(args[0]))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    processor.execute(line);
                } catch (IllegalArgumentException e) {
                    System.out.println("ERROR: " + e.getMessage());
                }
            }

        } catch (IOException | InvalidPathException e) {
            System.out.println("ERROR: Cannot read input file");
            System.exit(1);
        }
    }
}