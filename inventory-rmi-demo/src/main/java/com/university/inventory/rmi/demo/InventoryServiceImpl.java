package com.university.inventory.rmi.demo;

import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.enumtype.ItemStatus;
import com.university.inventory.shared.enumtype.TransactionType;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InventoryServiceImpl extends UnicastRemoteObject implements InventoryService {

    private final Map<UUID, ItemDTO> items = new ConcurrentHashMap<>();
    private final Map<UUID, List<TransactionDTO>> transactions = new ConcurrentHashMap<>();
    private final AtomicLong transactionCounter = new AtomicLong(0);

    public InventoryServiceImpl() throws RemoteException {
        super();
        initializeSampleData();
    }

    private void initializeSampleData() {
        // Create sample items
        ItemDTO item1 = ItemDTO.builder()
            .id(UUID.randomUUID())
            .itemCode("RMI-001")
            .name("RMI Demo Laptop")
            .description("Sample laptop for RMI demo")
            .categoryId(UUID.randomUUID())
            .unitOfMeasure("PCS")
            .unitPrice(new BigDecimal("1299.99"))
            .quantity(50)
            .reorderLevel(10)
            .location("Warehouse A")
            .supplier("TechSupplies Inc")
            .status(ItemStatus.ACTIVE)
            .isActive(true)
            .isAsset(true)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        item1.computeDerivedFields();

        ItemDTO item2 = ItemDTO.builder()
            .id(UUID.randomUUID())
            .itemCode("RMI-002")
            .name("RMI Demo Mouse")
            .description("Wireless mouse for RMI demo")
            .categoryId(UUID.randomUUID())
            .unitOfMeasure("PCS")
            .unitPrice(new BigDecimal("29.99"))
            .quantity(200)
            .reorderLevel(50)
            .location("Warehouse B")
            .supplier("Accessories Co")
            .status(ItemStatus.ACTIVE)
            .isActive(true)
            .isAsset(false)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        item2.computeDerivedFields();

        ItemDTO item3 = ItemDTO.builder()
            .id(UUID.randomUUID())
            .itemCode("RMI-003")
            .name("RMI Demo Monitor")
            .description("27 inch monitor for RMI demo")
            .categoryId(UUID.randomUUID())
            .unitOfMeasure("PCS")
            .unitPrice(new BigDecimal("349.99"))
            .quantity(5)
            .reorderLevel(10)
            .location("Warehouse A")
            .supplier("DisplayTech")
            .status(ItemStatus.LOW_STOCK)
            .isActive(true)
            .isAsset(true)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        item3.computeDerivedFields();

        items.put(item1.getId(), item1);
        items.put(item2.getId(), item2);
        items.put(item3.getId(), item3);

        // Initialize transaction lists
        transactions.put(item1.getId(), new ArrayList<>());
        transactions.put(item2.getId(), new ArrayList<>());
        transactions.put(item3.getId(), new ArrayList<>());
    }

    @Override
    public ItemDTO getItem(UUID itemId) throws RemoteException {
        return items.get(itemId);
    }

    @Override
    public ItemDTO getItemByCode(String itemCode) throws RemoteException {
        return items.values().stream()
            .filter(item -> itemCode.equals(item.getItemCode()))
            .findFirst()
            .orElse(null);
    }

    @Override
    public List<ItemDTO> searchItems(String keyword, int maxResults) throws RemoteException {
        String lowerKeyword = keyword != null ? keyword.toLowerCase() : "";
        return items.values().stream()
            .filter(item -> lowerKeyword.isEmpty() ||
                item.getItemCode().toLowerCase().contains(lowerKeyword) ||
                item.getName().toLowerCase().contains(lowerKeyword) ||
                (item.getDescription() != null && item.getDescription().toLowerCase().contains(lowerKeyword)))
            .limit(maxResults > 0 ? maxResults : 100)
            .toList();
    }

    @Override
    public List<ItemDTO> getLowStockItems() throws RemoteException {
        return items.values().stream()
            .filter(ItemDTO::getIsLowStock)
            .toList();
    }

    @Override
    public ItemDTO createItem(ItemDTO item) throws RemoteException {
        if (item.getId() == null) {
            item.setId(UUID.randomUUID());
        }
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        item.computeDerivedFields();

        items.put(item.getId(), item);
        transactions.put(item.getId(), new ArrayList<>());

        return item;
    }

    @Override
    public ItemDTO updateItem(ItemDTO item) throws RemoteException {
        ItemDTO existing = items.get(item.getId());
        if (existing == null) {
            throw new RemoteException("Item not found: " + item.getId());
        }

        item.setUpdatedAt(LocalDateTime.now());
        item.computeDerivedFields();
        items.put(item.getId(), item);

        return item;
    }

    @Override
    public void deleteItem(UUID itemId) throws RemoteException {
        items.remove(itemId);
        transactions.remove(itemId);
    }

    @Override
    public boolean adjustStock(UUID itemId, int quantityChange, String reason) throws RemoteException {
        ItemDTO item = items.get(itemId);
        if (item == null) {
            return false;
        }

        int newQuantity = item.getQuantity() + quantityChange;
        if (newQuantity < 0) {
            return false;
        }

        item.setQuantity(newQuantity);
        item.setUpdatedAt(LocalDateTime.now());
        item.computeDerivedFields();
        items.put(itemId, item);

        // Create transaction record
        TransactionDTO transaction = TransactionDTO.builder()
            .id(UUID.randomUUID())
            .itemId(itemId)
            .transactionType(quantityChange > 0 ? TransactionType.ADJUSTMENT_INCREASE : TransactionType.ADJUSTMENT_DECREASE)
            .quantity(Math.abs(quantityChange))
            .notes("Stock adjustment: " + reason)
            .transactionDate(LocalDateTime.now())
            .performedByName("RMI Client")
            .isApproved(true)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        transactions.computeIfAbsent(itemId, k -> new ArrayList<>()).add(transaction);

        return true;
    }

    @Override
    public int getCurrentStock(UUID itemId) throws RemoteException {
        ItemDTO item = items.get(itemId);
        return item != null ? item.getQuantity() : -1;
    }

    @Override
    public TransactionDTO createTransaction(UUID itemId, TransactionType type, int quantity, String reference) throws RemoteException {
        ItemDTO item = items.get(itemId);
        if (item == null) {
            throw new RemoteException("Item not found: " + itemId);
        }

        // Validate stock for outbound transactions
        if (type.isOutbound() && item.getQuantity() < quantity) {
            throw new RemoteException("Insufficient stock for item: " + item.getItemCode());
        }

        // Update stock
        int change = type.isInbound() ? quantity : -quantity;
        int newQuantity = item.getQuantity() + change;
        item.setQuantity(newQuantity);
        item.setUpdatedAt(LocalDateTime.now());
        item.computeDerivedFields();
        items.put(itemId, item);

        // Create transaction
        TransactionDTO transaction = TransactionDTO.builder()
            .id(UUID.randomUUID())
            .itemId(itemId)
            .transactionType(type)
            .quantity(quantity)
            .referenceNumber(reference)
            .transactionDate(LocalDateTime.now())
            .performedByName("RMI Client")
            .isApproved(true)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        transactions.computeIfAbsent(itemId, k -> new ArrayList<>()).add(0, transaction);

        return transaction;
    }

    @Override
    public List<TransactionDTO> getTransactionHistory(UUID itemId, int limit) throws RemoteException {
        List<TransactionDTO> itemTransactions = transactions.get(itemId);
        if (itemTransactions == null) {
            return List.of();
        }

        return itemTransactions.stream()
            .limit(limit > 0 ? limit : 100)
            .toList();
    }

    @Override
    public String generateInventoryReport() throws RemoteException {
        StringBuilder report = new StringBuilder();
        report.append("=== INVENTORY REPORT (RMI) ===\n");
        report.append("Generated: ").append(LocalDateTime.now()).append("\n\n");

        report.append("Total Items: ").append(items.size()).append("\n");

        long activeItems = items.values().stream().filter(ItemDTO::getIsActive).count();
        long lowStockItems = items.values().stream().filter(ItemDTO::getIsLowStock).count();
        long outOfStockItems = items.values().stream().filter(i -> i.getQuantity() == 0).count();
        long assetItems = items.values().stream().filter(ItemDTO::getIsAsset).count();

        BigDecimal totalValue = items.values().stream()
            .map(ItemDTO::getTotalValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal assetValue = items.values().stream()
            .filter(ItemDTO::getIsAsset)
            .map(ItemDTO::getTotalValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        report.append("Active Items: ").append(activeItems).append("\n");
        report.append("Low Stock Items: ").append(lowStockItems).append("\n");
        report.append("Out of Stock Items: ").append(outOfStockItems).append("\n");
        report.append("Asset Items: ").append(assetItems).append("\n");
        report.append("Total Inventory Value: $").append(totalValue).append("\n");
        report.append("Total Asset Value: $").append(assetValue).append("\n\n");

        report.append("ITEMS:\n");
        report.append("-".repeat(80)).append("\n");

        for (ItemDTO item : items.values()) {
            report.append(String.format("%-15s %-30s Qty: %5d | $%10.2f | %s\n",
                item.getItemCode(),
                item.getName().length() > 30 ? item.getName().substring(0, 27) + "..." : item.getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getStatus()));
        }

        return report.toString();
    }

    @Override
    public long getTotalItemCount() throws RemoteException {
        return items.size();
    }

    @Override
    public double getTotalInventoryValue() throws RemoteException {
        return items.values().stream()
            .map(ItemDTO::getTotalValue)
            .mapToDouble(BigDecimal::doubleValue)
            .sum();
    }

    @Override
    public String ping() throws RemoteException {
        return "RMI Inventory Service is running - " + LocalDateTime.now();
    }
}