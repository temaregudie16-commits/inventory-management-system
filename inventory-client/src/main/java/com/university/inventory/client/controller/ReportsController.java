package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;

public class ReportsController {
    private static final Logger log = LoggerFactory.getLogger(ReportsController.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ObservableList<InventorySummaryReportDTO.CategorySummaryDTO> categories = FXCollections.observableArrayList();
    private final ObservableList<TransactionReportDTO.DailyTransactionSummaryDTO> daily = FXCollections.observableArrayList();

    @FXML private Label statusLabel, totalItems, inventoryValue, transactionCount, movementValue;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private DatePicker fromDate, toDate;
    @FXML private TableView<InventorySummaryReportDTO.CategorySummaryDTO> categoryTable;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, String> categoryName;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, Integer> categoryItems, categoryLowStock;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, BigDecimal> categoryValue;
    @FXML private TableView<TransactionReportDTO.DailyTransactionSummaryDTO> dailyTable;
    @FXML private TableColumn<TransactionReportDTO.DailyTransactionSummaryDTO, String> dailyDate;
    @FXML private TableColumn<TransactionReportDTO.DailyTransactionSummaryDTO, Integer> dailyCount, dailyInbound, dailyOutbound;
    @FXML private TableColumn<TransactionReportDTO.DailyTransactionSummaryDTO, BigDecimal> dailyValue;

    @FXML public void initialize() {
        categoryTable.setItems(categories);
        dailyTable.setItems(daily);
        categoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        dailyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        categoryTable.setPlaceholder(new Label("No category report data."));
        dailyTable.setPlaceholder(new Label("No transaction activity in the report."));
        categoryName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoryName()));
        categoryItems.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getItemCount()));
        categoryLowStock.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLowStockCount()));
        categoryValue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotalValue()));
        categoryValue.setCellFactory(c -> moneyCell());
        dailyDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate() == null ? "" : c.getValue().getDate().format(DATE_FORMAT)));
        dailyCount.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTransactionCount()));
        dailyInbound.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getInboundCount()));
        dailyOutbound.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOutboundCount()));
        dailyValue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotalValue()));
        dailyValue.setCellFactory(c -> moneyCell());
        if (!sessionManager.isManagerOrAbove()) {
            statusLabel.setText("Reports are available to administrators and managers only.");
            return;
        }
        handleRefresh();
    }

    @FXML public void handleRefresh() {
        if (!sessionManager.isManagerOrAbove()) {
            statusLabel.setText("Reports are available to administrators and managers only.");
            return;
        }
        if (fromDate.getValue() != null && toDate.getValue() != null && fromDate.getValue().isAfter(toDate.getValue())) {
            statusLabel.setText("Start date must be on or before end date.");
            return;
        }
        LocalDateTime start = fromDate.getValue() == null ? null : fromDate.getValue().atStartOfDay();
        LocalDateTime end = toDate.getValue() == null ? null : toDate.getValue().atTime(LocalTime.MAX);
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        statusLabel.setText("Loading report data" + (start == null && end == null ? " for all dates..." : " for the selected date range..."));
        apiService.getInventorySummaryReport().thenCombine(apiService.getTransactionReport(start, end), (inventory, transactions) -> {
            Platform.runLater(() -> populate(inventory, transactions));
            return null;
        }).exceptionally(error -> {
            log.error("Failed to load reports", error);
            Platform.runLater(() -> {
                loadingIndicator.setVisible(false);
                loadingIndicator.setManaged(false);
                statusLabel.setText("Reports could not be loaded: " + describeFailure(error));
            });
            return null;
        });
    }

    @FXML public void clearDates() {
        fromDate.setValue(null);
        toDate.setValue(null);
        handleRefresh();
    }

    private void populate(InventorySummaryReportDTO inventory, TransactionReportDTO transactions) {
        loadingIndicator.setVisible(false);
        loadingIndicator.setManaged(false);
        if (inventory == null || transactions == null) {
            statusLabel.setText("The server returned incomplete report data.");
            return;
        }
        totalItems.setText(NumberFormat.getIntegerInstance(Locale.ENGLISH).format(inventory.getTotalItems()));
        inventoryValue.setText(money(inventory.getTotalInventoryValue()));
        transactionCount.setText(NumberFormat.getIntegerInstance(Locale.ENGLISH).format(transactions.getTotalTransactions()));
        movementValue.setText(money(transactions.getTotalInboundValue()) + " / " + money(transactions.getTotalOutboundValue()));
        List<InventorySummaryReportDTO.CategorySummaryDTO> categoryRows = inventory.getCategorySummaries() == null ? List.of() : inventory.getCategorySummaries();
        List<TransactionReportDTO.DailyTransactionSummaryDTO> dailyRows = transactions.getDailySummaries() == null ? List.of() : transactions.getDailySummaries();
        categories.setAll(categoryRows);
        daily.setAll(dailyRows);
        statusLabel.setText("Reports refreshed from the authenticated inventory API.");
    }

    private <T> TableCell<T, BigDecimal> moneyCell() {
        return new TableCell<>() {
            @Override protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : money(value));
            }
        };
    }

    private String money(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(value == null ? BigDecimal.ZERO : value);
    }

    private String describeFailure(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
