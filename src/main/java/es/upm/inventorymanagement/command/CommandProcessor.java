package es.upm.inventorymanagement.command;

import es.upm.inventorymanagement.service.CatalogService;
import es.upm.inventorymanagement.service.InventoryService;
import es.upm.inventorymanagement.service.ReportService;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class CommandProcessor {

    private final CatalogService catalogService;
    private final InventoryService inventoryService;
    private final ReportService reportService;

    public CommandProcessor(
            CatalogService catalogService,
            InventoryService inventoryService,
            ReportService reportService) {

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
                    "Invalid es.upm.inventorymanagement.command spacing");
        }

        String[] args = line.split(" ");

        try {
            switch (args[0]) {

                case "help" -> {
                    validateArgumentCount(args, 1);
                    catalogService.printHelp();
                }

                case "warehouse" -> {
                    validateArgumentCount(args, 3);
                    catalogService.createWarehouse(
                            args[1],
                            args[2]
                    );
                }

                case "item" -> {
                    validateArgumentCount(args, 4);
                    catalogService.registerProduct(
                            args[1],
                            args[2],
                            args[3]
                    );
                }

                case "stockin" -> {
                    validateArgumentCount(args, 5);
                    validateDateFormat(args[4]);
                    inventoryService.stockIn(
                            args[1],
                            args[2],
                            new BigInteger(args[3]),
                            parseDate(args[4])
                    );
                }

                case "stockout" -> {
                    validateArgumentCount(args, 4);
                    inventoryService.stockOut(
                            args[1],
                            args[2],
                            new BigInteger(args[3])
                    );
                }

                case "transfer" -> {
                    validateArgumentCount(args, 5);
                    inventoryService.transfer(
                            args[1],
                            args[2],
                            args[3],
                            new BigInteger(args[4])
                    );
                }

                case "stock" -> {
                    validateArgumentCount(args, 3);
                    reportService.stock(
                            args[1],
                            args[2]
                    );
                }

                case "lowstock" -> {
                    validateArgumentCount(args, 3);
                    reportService.lowStock(
                            args[1],
                            new BigInteger(args[2])
                    );
                }

                case "expired" -> {
                    validateArgumentCount(args, 3);
                    validateDateFormat(args[2]);
                    reportService.expired(
                            args[1],
                            parseDate(args[2])
                    );
                }

                case "report" -> {
                    validateArgumentCount(args, 2);
                    reportService.report(args[1]);
                }

                default -> throw new IllegalArgumentException(
                        "Unknown es.upm.inventorymanagement.command");
            }

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date");
        }
    }

    private void validateArgumentCount(
            String[] args, int expectedLength) {
        if (args.length != expectedLength) {
            throw new IllegalArgumentException(
                    "Invalid number of arguments");
        }
    }

    private void validateDateFormat(String date) {

        if (!date.matches("[0-9]{8}")) {
            throw new IllegalArgumentException(
                    "Invalid date format");
        }
    }

    private LocalDate parseDate(String date) {
        return LocalDate.parse(
                date,
                DateTimeFormatter.BASIC_ISO_DATE
        );
    }

}

