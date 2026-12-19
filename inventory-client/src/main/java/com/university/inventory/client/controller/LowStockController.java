package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.enumtype.ItemStatus;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

public class LowStockController {

    private static final Logger log = LoggerFactory.getLogger(LowStockController.class);

    @FXML private TableView<ItemDTO> lowStockTable;
    @FXML private TextField searchField;
    @FXML private Label statusLabel;
    @FXML private TableColumn<ItemDTO, String> colName;
    @FXML private TableColumn<ItemDTO, String> colCategory;
    @FXML private TableColumn<ItemDTO, Integer> colQty;
    @FXML private TableColumn<ItemDTO, Integer> colReorder;
    @FXML private TableColumn<ItemDTO, String> colStatus;

    private final ApiService apiService = ApiService.getInstance();
    private final ObservableList<ItemDTO> items = FXCollections.observableArrayList();
    private List<ItemDTO> allItems = List.of();

    @FXML
    public void initialize() {
        setupTable();
        load();
    }

    private void setupTable() {
        lowStockTable.setItems(items);
        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        lowStockTable.setPlaceholder(new Label("Loading stock alerts..."));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory() == null ? "Uncategorized" : c.getValue().getCategory().getName()));
        colQty.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantity() != null ? c.getValue().getQuantity() : 0).asObject());
        colReorder.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getReorderLevel() != null ? c.getValue().getReorderLevel() : 0).asObject());
        colStatus.setCellValueFactory(c -> {
            ItemStatus s = c.getValue().getStatus();
            return new SimpleStringProperty(s != null ? s.getDisplayName() : "Unknown");
        });
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty ? null : status);
                getStyleClass().removeAll("status-low", "status-out", "status-in");
                if (!empty && status != null) {
                    String normalized = status.toLowerCase(Locale.ROOT);
                    getStyleClass().add(normalized.contains("out") ? "status-out" : normalized.contains("low") ? "status-low" : "status-in");
                }
            }
        });
    }

    @FXML
    public void handleRefresh() {
        load();
    }

    @FXML public void handleSearch() { applySearch(); }

    private void applySearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        items.setAll(allItems.stream().filter(item -> (safe(item.getName()) + " " + safe(item.getItemCode()) + " " +
                (item.getCategory() == null ? "" : safe(item.getCategory().getName())) + " " +
                (item.getStatus() == null ? "" : item.getStatus().getDisplayName())).toLowerCase(Locale.ROOT).contains(query)).toList());
        lowStockTable.setPlaceholder(new Label(items.isEmpty() ? "No stock alerts match your search." : "No stock alerts."));
    }

    private void load() {
        statusLabel.setText("Loading live stock alerts...");
        lowStockTable.setPlaceholder(new Label("Loading stock alerts..."));
        apiService.getLowStockItems().thenCombine(apiService.getOutOfStockItems(), (low, out) -> {
            java.util.LinkedHashMap<java.util.UUID, ItemDTO> byId = new java.util.LinkedHashMap<>();
            if (out != null) out.forEach(item -> byId.put(item.getId(), item));
            if (low != null) low.forEach(item -> byId.put(item.getId(), item));
            return List.copyOf(byId.values());
        }).thenAccept(list -> Platform.runLater(() -> {
            allItems = list;
            applySearch();
            long outCount = allItems.stream().filter(item -> item.getQuantity() != null && item.getQuantity() <= 0).count();
            statusLabel.setText(allItems.isEmpty() ? "No items are currently at or below their reorder threshold."
                    : allItems.size() + " active alerts · " + outCount + " out of stock · " + (allItems.size() - outCount) + " low stock.");
        })).exceptionally(ex -> {
            log.error("Failed to load low stock items", ex);
            Platform.runLater(() -> {
                lowStockTable.setPlaceholder(new Label("Could not load alerts. Check the connection and retry."));
                statusLabel.setText("Stock alerts could not be loaded: " + ex.getMessage());
            });
            return null;
        });
    }

    private String safe(String value) { return value == null ? "" : value; }
}
