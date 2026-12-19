package com.university.inventory.rmi.demo;

import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.enumtype.TransactionType;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.UUID;

public interface InventoryService extends Remote {

    // Item operations
    ItemDTO getItem(UUID itemId) throws RemoteException;

    ItemDTO getItemByCode(String itemCode) throws RemoteException;

    List<ItemDTO> searchItems(String keyword, int maxResults) throws RemoteException;

    List<ItemDTO> getLowStockItems() throws RemoteException;

    ItemDTO createItem(ItemDTO item) throws RemoteException;

    ItemDTO updateItem(ItemDTO item) throws RemoteException;

    void deleteItem(UUID itemId) throws RemoteException;

    // Stock operations
    boolean adjustStock(UUID itemId, int quantityChange, String reason) throws RemoteException;

    int getCurrentStock(UUID itemId) throws RemoteException;

    // Transaction operations
    TransactionDTO createTransaction(UUID itemId, TransactionType type, int quantity, String reference) throws RemoteException;

    List<TransactionDTO> getTransactionHistory(UUID itemId, int limit) throws RemoteException;

    // Reporting
    String generateInventoryReport() throws RemoteException;

    long getTotalItemCount() throws RemoteException;

    double getTotalInventoryValue() throws RemoteException;

    // Health check
    String ping() throws RemoteException;
}