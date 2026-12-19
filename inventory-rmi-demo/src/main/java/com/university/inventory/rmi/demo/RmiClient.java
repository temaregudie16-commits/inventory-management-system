package com.university.inventory.rmi.demo;

import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.enumtype.TransactionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.rmi.Naming;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public class RmiClient {
    private static final Logger log = LoggerFactory.getLogger(RmiClient.class);
    private static final String SERVICE_URL = "rmi://localhost:1099/InventoryService";

    private InventoryService service;

    public boolean connect() {
        try {
            service = (InventoryService) Naming.lookup(SERVICE_URL);
            String response = service.ping();
            log.info("Connected to RMI service: {}", response);
            return true;
        } catch (Exception e) {
            log.error("Failed to connect to RMI service", e);
            return false;
        }
    }

    public void runInteractive() {
        Scanner scanner = new Scanner(System.in);
        log.info("RMI Client started. Commands: ping, list, search <keyword>, get <id>, create, adjust <id> <qty>, report, quit");

        while (true) {
            System.out.print("rmi> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) continue;

            String[] parts = input.split("\\s+", 3);
            String command = parts[0].toLowerCase();

            try {
                switch (command) {
                    case "ping":
                        log.info("Server response: {}", service.ping());
                        break;

                    case "list":
                        listItems();
                        break;

                    case "search":
                        if (parts.length > 1) {
                            searchItems(parts[1]);
                        } else {
                            log.warn("Usage: search <keyword>");
                        }
                        break;

                    case "get":
                        if (parts.length > 1) {
                            getItem(UUID.fromString(parts[1]));
                        } else {
                            log.warn("Usage: get <uuid>");
                        }
                        break;

                    case "create":
                        createItem(scanner);
                        break;

                    case "adjust":
                        if (parts.length > 2) {
                            adjustStock(UUID.fromString(parts[1]), Integer.parseInt(parts[2]));
                        } else {
                            log.warn("Usage: adjust <uuid> <quantity>");
                        }
                        break;

                    case "report":
                        log.info("\n{}", service.generateInventoryReport());
                        break;

                    case "lowstock":
                        listLowStockItems();
                        break;

                    case "quit":
                    case "exit":
                        log.info("Exiting...");
                        return;

                    default:
                        log.warn("Unknown command: {}. Available: ping, list, search, get, create, adjust, report, lowstock, quit", command);
                }
            } catch (Exception e) {
                log.error("Command failed", e);
            }
        }
    }

    private void listItems() throws RemoteException {
        List<ItemDTO> items = service.searchItems("", 50);
        printItems(items);
    }

    private void searchItems(String keyword) throws RemoteException {
        List<ItemDTO> items = service.searchItems(keyword, 20);
        printItems(items);
    }

    private void getItem(UUID id) throws RemoteException {
        ItemDTO item = service.getItem(id);
        if (item != null) {
            printItemDetail(item);
        } else {
            log.warn("Item not found: {}", id);
        }
    }

    private void createItem(Scanner scanner) throws RemoteException {
        System.out.print("Item Code: ");
        String code = scanner.nextLine();
        System.out.print("Name: ");
        String name = scanner.nextLine();
        System.out.print("Price: ");
        BigDecimal price = new BigDecimal(scanner.nextLine());
        System.out.print("Quantity: ");
        int qty = Integer.parseInt(scanner.nextLine());
        System.out.print("Reorder Level: ");
        int reorder = Integer.parseInt(scanner.nextLine());

        ItemDTO item = ItemDTO.builder()
            .itemCode(code)
            .name(name)
            .unitPrice(price)
            .quantity(qty)
            .reorderLevel(reorder)
            .unitOfMeasure("PCS")
            .isActive(true)
            .isAsset(false)
            .build();

        ItemDTO created = service.createItem(item);
        log.info("Created item: {} (ID: {})", created.getName(), created.getId());
    }

    private void adjustStock(UUID itemId, int quantity) throws RemoteException {
        boolean success = service.adjustStock(itemId, quantity, "RMI Client adjustment");
        if (success) {
            log.info("Stock adjusted successfully");
            ItemDTO item = service.getItem(itemId);
            log.info("New quantity: {}", item.getQuantity());
        } else {
            log.warn("Failed to adjust stock (item not found or insufficient stock)");
        }
    }

    private void listLowStockItems() throws RemoteException {
        List<ItemDTO> items = service.getLowStockItems();
        if (items.isEmpty()) {
            log.info("No low stock items");
        } else {
            log.info("LOW STOCK ITEMS:");
            printItems(items);
        }
    }

    private void printItems(List<ItemDTO> items) {
        if (items.isEmpty()) {
            log.info("No items found");
            return;
        }

        System.out.printf("%-36s %-15s %-30s %8s %12s %s%n", "ID", "Code", "Name", "Qty", "Price", "Status");
        System.out.println("-".repeat(110));

        for (ItemDTO item : items) {
            System.out.printf("%-36s %-15s %-30s %8d $%11.2f %s%n",
                item.getId(),
                item.getItemCode(),
                item.getName().length() > 30 ? item.getName().substring(0, 27) + "..." : item.getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getStatus());
        }
    }

    private void printItemDetail(ItemDTO item) {
        System.out.println("=== Item Details ===");
        System.out.println("ID: " + item.getId());
        System.out.println("Code: " + item.getItemCode());
        System.out.println("Name: " + item.getName());
        System.out.println("Description: " + item.getDescription());
        System.out.println("Category ID: " + item.getCategoryId());
        System.out.println("Unit: " + item.getUnitOfMeasure());
        System.out.println("Price: $" + item.getUnitPrice());
        System.out.println("Quantity: " + item.getQuantity());
        System.out.println("Reorder Level: " + item.getReorderLevel());
        System.out.println("Location: " + item.getLocation());
        System.out.println("Supplier: " + item.getSupplier());
        System.out.println("Status: " + item.getStatus());
        System.out.println("Is Asset: " + item.getIsAsset());
        System.out.println("Total Value: $" + item.getTotalValue());
        System.out.println("Is Low Stock: " + item.getIsLowStock());
        System.out.println("Created: " + item.getCreatedAt());
        System.out.println("Updated: " + item.getUpdatedAt());
    }

    public static void main(String[] args) {
        RmiClient client = new RmiClient();
        if (client.connect()) {
            client.runInteractive();
        }
    }
}