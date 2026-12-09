package command;

import service.CatalogService;
import service.InventoryService;
import service.ReportService;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class CommandProcessor {

    private final CatalogService catalogService;
    private final InventoryService inventoryService;
    private final ReportService reportService;

    public CommandProcessor(CatalogService catalogService, InventoryService inventoryService, ReportService reportService) {

        this.catalogService = catalogService;
        this.inventoryService = inventoryService;
        this.reportService = reportService;
    }

    public void execute(String line) {

        if (line.length() > 1024) {
            throw new IllegalArgumentException(
                    "Command exceeds 1024 characters");
        }

        if (!line.matches("(?U)\\S+( \\S+)*")) {
            throw new IllegalArgumentException(
                    "Invalid command spacing");
        }

        String[] args = line.split(" ");

        int expectedLength = switch (args[0]) {
            case "help" -> 1;
            case "warehouse" -> 3;
            case "item" -> 4;
            case "stockin" -> 5;
            case "stockout" -> 4;
            case "transfer" -> 5;
            case "stock" -> 3;
            case "lowstock" -> 3;
            case "expired" -> 3;
            case "report" -> 2;
            default -> throw new IllegalArgumentException(
                    "Unknown command");
        };

        if (args.length != expectedLength) {
            throw new IllegalArgumentException(
                    "Invalid number of arguments");
        }

        try {
            switch (args[0]) {

                case "help":
                    catalogService.printHelp();
                    break;

                case "warehouse":
                    catalogService.createWarehouse(
                            args[1],
                            args[2]
                    );
                    break;

                case "item":
                    catalogService.registerProduct(
                            args[1],
                            args[2],
                            args[3]
                    );
                    break;

                case "stockin":
                    if (!args[4].matches("[0-9]{8}")) {
                        throw new IllegalArgumentException(
                                "Invalid date format");
                    }

                    inventoryService.stockIn(
                            args[1],
                            args[2],
                            new BigInteger(args[3]),
                            LocalDate.parse(
                                    args[4],
                                    DateTimeFormatter.BASIC_ISO_DATE)
                    );
                    break;

                case "stockout":
                    inventoryService.stockOut(
                            args[1],
                            args[2],
                            new BigInteger(args[3])
                    );
                    break;

                case "transfer":
                    inventoryService.transfer(
                            args[1],
                            args[2],
                            args[3],
                            new BigInteger(args[4])
                    );
                    break;

                case "stock":
                    reportService.stock(
                            args[1],
                            args[2]
                    );
                    break;

                case "lowstock":
                    reportService.lowStock(
                            args[1],
                            new BigInteger(args[2])
                    );
                    break;

                case "expired":
                    if (!args[2].matches("[0-9]{8}")) {
                        throw new IllegalArgumentException(
                                "Invalid date format");
                    }

                    reportService.expired(
                            args[1],
                            LocalDate.parse(
                                    args[2],
                                    DateTimeFormatter.BASIC_ISO_DATE)
                    );
                    break;

                case "report":
                    reportService.report(args[1]);
                    break;
            }

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date");
        }
    }
}