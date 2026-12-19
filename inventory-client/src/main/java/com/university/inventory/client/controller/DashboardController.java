package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.UiIconFactory;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.CategoryDTO;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import com.university.inventory.shared.enumtype.TransactionType;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.AccessibleRole;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm", Locale.ENGLISH);
    private static final int PAGE_SIZE = 100;

    @FXML private FlowPane statsContainer;
    @FXML private Label summaryStatusLabel;
    @FXML private Label dashboardSubtitle;
    @FXML private Label dashboardTitle;
    @FXML private ProgressIndicator dashboardLoading;
    @FXML private javafx.scene.control.TextField lowStockSearchField;
    @FXML private javafx.scene.control.TextField transactionSearchField;

    @FXML private TableView<ItemDTO> lowStockTable;
    @FXML private Label lowStockPlaceholder;
    @FXML private TableColumn<ItemDTO, String> alertItemNameCol;
    @FXML private TableColumn<ItemDTO, String> alertCategoryCol;
    @FXML private TableColumn<ItemDTO, Integer> alertQtyCol;
    @FXML private TableColumn<ItemDTO, Integer> alertReorderCol;
    @FXML private TableColumn<ItemDTO, String> alertStatusCol;

    @FXML private TableView<TransactionDTO> recentTxnTable;
    @FXML private Label recentTxnPlaceholder;
    @FXML private TableColumn<TransactionDTO, String> txnDateCol;
    @FXML private TableColumn<TransactionDTO, String> txnNumberCol;
    @FXML private TableColumn<TransactionDTO, String> txnItemCol;
    @FXML private TableColumn<TransactionDTO, String> txnTypeCol;
    @FXML private TableColumn<TransactionDTO, Integer> txnQtyCol;
    @FXML private TableColumn<TransactionDTO, String> txnStatusCol;

    @FXML private TableView<InventorySummaryReportDTO.CategorySummaryDTO> categoryTable;
    @FXML private Label categoryPlaceholder;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, String> catNameCol;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, Integer> catItemCountCol;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, BigDecimal> catValueCol;
    @FXML private TableColumn<InventorySummaryReportDTO.CategorySummaryDTO, Integer> catLowStockCol;

    @FXML private BarChart<String, Number> itemsByCategoryChart;
    @FXML private Label itemsByCategoryEmpty;
    @FXML private PieChart stockDistributionChart;
    @FXML private Label stockDistributionEmpty;
    @FXML private BarChart<String, Number> inventoryValueChart;
    @FXML private Label inventoryValueEmpty;
    @FXML private BarChart<String, Number> transactionChart;
    @FXML private Label transactionChartEmpty;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ObservableList<ItemDTO> lowStockItems = FXCollections.observableArrayList();
    private final ObservableList<TransactionDTO> recentTransactions = FXCollections.observableArrayList();
    private List<ItemDTO> allLowStockItems = List.of();
    private List<TransactionDTO> allRecentTransactions = List.of();
    private final ObservableList<InventorySummaryReportDTO.CategorySummaryDTO> categorySummaries = FXCollections.observableArrayList();
    private Label pendingStatValue;
    private Label activeUsersStatValue;
    private String pendingTransactionCount = "—";
    private String activeUserCount = "—";

    @FXML
    public void initialize() {
        if (sessionManager.getCurrentUser() != null && sessionManager.getCurrentUser().getRole() != null) {
            switch (sessionManager.getCurrentUser().getRole()) {
                case ADMIN -> {
                    dashboardTitle.setText("Administrator dashboard");
                    dashboardSubtitle.setText("System health, access, and inventory performance");
                }
                case MANAGER -> {
                    dashboardTitle.setText("Manager dashboard");
                    dashboardSubtitle.setText("Stock position, approvals, and operational performance");
                }
                case STAFF -> dashboardSubtitle.setText("Warehouse overview · stock availability and recent activity");
                case VIEWER -> dashboardSubtitle.setText("Inventory overview · current stock position and activity");
            }
        }
        setupLowStockTable();
        setupRecentTxnTable();
        setupCategoryTable();
        loadDashboard();
    }

    private void setupLowStockTable() {
        lowStockTable.setItems(lowStockItems);
        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        lowStockTable.setPlaceholder(lowStockPlaceholder);
        alertItemNameCol.setCellValueFactory(c -> string(c.getValue().getName()));
        alertCategoryCol.setCellValueFactory(c -> string(c.getValue().getCategory() == null
                ? "Uncategorized" : c.getValue().getCategory().getName()));
        alertQtyCol.setCellValueFactory(c -> new SimpleObjectProperty<>(value(c.getValue().getQuantity())));
        alertReorderCol.setCellValueFactory(c -> new SimpleObjectProperty<>(value(c.getValue().getReorderLevel())));
        alertStatusCol.setCellValueFactory(c -> string(stockStatus(c.getValue())));
        alertStatusCol.setCellFactory(column -> statusCell());
    }

    private void setupRecentTxnTable() {
        recentTxnTable.setItems(recentTransactions);
        recentTxnTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        recentTxnTable.setPlaceholder(recentTxnPlaceholder);
        txnDateCol.setCellValueFactory(c -> string(c.getValue().getTransactionDate() == null
                ? "—" : c.getValue().getTransactionDate().format(DATE_FMT)));
        txnNumberCol.setCellValueFactory(c -> string(transactionNumber(c.getValue())));
        txnItemCol.setCellValueFactory(c -> string(c.getValue().getItem() == null
                ? "Unknown item" : c.getValue().getItem().getName()));
        txnTypeCol.setCellValueFactory(c -> string(c.getValue().getTransactionType() == null
                ? "Unknown" : c.getValue().getTransactionType().name().replace('_', ' ')));
        txnQtyCol.setCellValueFactory(c -> new SimpleObjectProperty<>(value(c.getValue().getQuantity())));
        txnStatusCol.setCellValueFactory(c -> string(Boolean.TRUE.equals(c.getValue().getIsApproved())
                ? "Approved" : "Pending"));
        txnStatusCol.setCellFactory(column -> statusCell());
    }

    private void setupCategoryTable() {
        categoryTable.setItems(categorySummaries);
        categoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        categoryTable.setPlaceholder(categoryPlaceholder);
        catNameCol.setCellValueFactory(c -> string(c.getValue().getCategoryName()));
        catItemCountCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getItemCount()));
        catValueCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotalValue()));
        catValueCol.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatValue(item));
            }
        });
        catLowStockCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLowStockCount()));
    }

    @FXML
    public void handleRefresh() {
        loadDashboard();
    }

    @FXML
    public void handleTableSearch() {
        String stockQuery = lowStockSearchField.getText() == null ? "" : lowStockSearchField.getText().trim().toLowerCase(Locale.ROOT);
        lowStockItems.setAll(allLowStockItems.stream().filter(item -> String.join(" ",
                safeText(item.getName()), safeText(item.getItemCode()), item.getCategory() == null ? "" : safeText(item.getCategory().getName()),
                stockStatus(item)).toLowerCase(Locale.ROOT).contains(stockQuery)).toList());
        lowStockPlaceholder.setText(allLowStockItems.isEmpty() ? "No low-stock or out-of-stock items."
                : lowStockItems.isEmpty() ? "No stock alerts match your search." : "No alerts are available.");
        String transactionQuery = transactionSearchField.getText() == null ? "" : transactionSearchField.getText().trim().toLowerCase(Locale.ROOT);
        recentTransactions.setAll(allRecentTransactions.stream().filter(transaction -> String.join(" ",
                transactionNumber(transaction), transaction.getItem() == null ? "" : safeText(transaction.getItem().getName()),
                transaction.getTransactionType() == null ? "" : transaction.getTransactionType().getDisplayName(),
                transaction.getTransactionDate() == null ? "" : transaction.getTransactionDate().format(DATE_FMT),
                Boolean.TRUE.equals(transaction.getIsApproved()) ? "Approved" : "Pending").toLowerCase(Locale.ROOT).contains(transactionQuery)).toList());
        recentTxnPlaceholder.setText(allRecentTransactions.isEmpty() ? "No recent transactions are available."
                : recentTransactions.isEmpty() ? "No transactions match your search." : "No recent transactions are available.");
    }

    private String safeText(String value) { return value == null ? "" : value; }

    @FXML
    public void navigateToLowStock() {
        MainController ctrl = MainController.getInstance();
        if (ctrl != null) ctrl.navigateToLowStock();
    }

    @FXML
    public void navigateToItems() {
        MainController ctrl = MainController.getInstance();
        if (ctrl != null) ctrl.navigateToItems();
    }

    @FXML
    public void navigateToTransactions() {
        MainController ctrl = MainController.getInstance();
        if (ctrl != null) ctrl.navigateToTransactions();
    }

    private void loadDashboard() {
        dashboardLoading.setVisible(true);
        dashboardLoading.setManaged(true);
        statsContainer.getChildren().clear();
        pendingStatValue = null;
        activeUsersStatValue = null;
        pendingTransactionCount = "—";
        activeUserCount = "—";
        categorySummaries.clear();
        lowStockItems.clear();
        recentTransactions.clear();
        allLowStockItems = List.of();
        allRecentTransactions = List.of();
        setStatus(summaryStatusLabel, "Loading dashboard data...", false);
        lowStockPlaceholder.setText("Loading low-stock alerts...");
        recentTxnPlaceholder.setText("Loading recent transactions...");
        categoryPlaceholder.setText("Loading category summaries...");
        setChartEmpty(itemsByCategoryEmpty, itemsByCategoryChart, false, "No category data is available.");
        setChartEmpty(stockDistributionEmpty, stockDistributionChart, false, "No stock data is available.");
        setChartEmpty(inventoryValueEmpty, inventoryValueChart, false, "No inventory value data is available.");
        setChartEmpty(transactionChartEmpty, transactionChart, false, "No transaction data is available.");

        CompletableFuture<?> summaryFuture = sessionManager.isManagerOrAbove()
                ? loadRestrictedSummary()
                : loadPermittedSummary();
        CompletableFuture<?> lowStockFuture = loadLowStockItems();
        CompletableFuture<?> transactionFuture = loadRecentTransactions();
        CompletableFuture<?> movementFuture = sessionManager.isManagerOrAbove()
                ? loadRestrictedTransactionReport()
                : loadPermittedTransactionSummary();
        CompletableFuture<Void> pendingFuture = loadPendingTransactionCount();
        CompletableFuture<Void> adminUsersFuture = sessionManager.isAdmin() ? loadActiveUserCount() : CompletableFuture.completedFuture(null);

        CompletableFuture.allOf(summaryFuture, lowStockFuture, transactionFuture, movementFuture, pendingFuture, adminUsersFuture)
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    dashboardLoading.setVisible(false);
                    dashboardLoading.setManaged(false);
                    if (summaryStatusLabel.getText().startsWith("Loading")) {
                        setStatus(summaryStatusLabel, "", false);
                    }
                }));
    }

    private CompletableFuture<Void> loadActiveUserCount() {
        return apiService.getAllActiveUsers().thenAccept(users -> Platform.runLater(() -> {
                    activeUserCount = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(users == null ? 0 : users.size());
                    if (activeUsersStatValue != null) activeUsersStatValue.setText(activeUserCount);
                }))
                .exceptionally(error -> {
                    reportFailure("active user count", error);
                    Platform.runLater(() -> {
                        activeUserCount = "Unavailable";
                        if (activeUsersStatValue != null) activeUsersStatValue.setText(activeUserCount);
                    });
                    return null;
                });
    }

    private CompletableFuture<Void> loadPendingTransactionCount() {
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setIsApproved(false);
        PageRequestDTO request = PageRequestDTO.builder().page(0).size(1).sortBy("transactionDate").build();
        return apiService.searchTransactions(criteria, request).thenAccept(page -> Platform.runLater(() -> {
            if (pendingStatValue != null && page != null) {
                pendingTransactionCount = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(page.getTotalElements());
                pendingStatValue.setText(pendingTransactionCount);
            } else if (page != null) {
                pendingTransactionCount = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(page.getTotalElements());
            }
        })).exceptionally(error -> {
            reportFailure("pending transaction count", error);
            pendingTransactionCount = "Unavailable";
            Platform.runLater(() -> {
                if (pendingStatValue != null) pendingStatValue.setText(pendingTransactionCount);
            });
            return null;
        });
    }

    private CompletableFuture<Void> loadRestrictedSummary() {
        return apiService.getInventorySummaryReport().thenAccept(report -> Platform.runLater(() -> {
            if (report == null) {
                setStatus(summaryStatusLabel, "The server returned no inventory summary.", true);
                setAllChartEmpty("No category data is available.");
                categoryPlaceholder.setText("No category summary is available.");
                return;
            }
            populateSummary(report.getTotalItems(), report.getActiveItems(), report.getLowStockItems(),
                    report.getOutOfStockItems(), report.getTotalCategories(), report.getTotalInventoryValue());
            List<InventorySummaryReportDTO.CategorySummaryDTO> categories = safe(report.getCategorySummaries());
            setCategorySummaries(categories);
        })).exceptionally(ex -> {
            reportFailure("inventory summary", ex);
            Platform.runLater(() -> {
                setStatus(summaryStatusLabel, "Could not load the inventory summary: " + describeFailure(ex), true);
                categoryPlaceholder.setText("Could not load category summaries: " + describeFailure(ex));
                setAllChartEmpty("Category data could not be loaded.");
            });
            return null;
        });
    }

    private CompletableFuture<Void> loadPermittedSummary() {
        CompletableFuture<List<ItemDTO>> itemsFuture = loadAllItems(0, new ArrayList<>());
        CompletableFuture<List<CategoryDTO>> categoriesFuture = apiService.getAllActiveCategories();
        return itemsFuture.thenCombine(categoriesFuture, (items, categories) -> {
            Map<String, InventorySummaryReportDTO.CategorySummaryDTO> byCategory = new LinkedHashMap<>();
            for (CategoryDTO category : safe(categories)) {
                byCategory.put(category.getId().toString(), InventorySummaryReportDTO.CategorySummaryDTO.builder()
                        .categoryId(category.getId()).categoryName(category.getName()).build());
            }
            int lowCount = 0;
            int outCount = 0;
            BigDecimal totalValue = BigDecimal.ZERO;
            for (ItemDTO item : items) {
                if (item.getQuantity() != null && item.getQuantity() == 0) outCount++;
                else if (isLowStock(item)) lowCount++;
                BigDecimal value = safeDecimal(item.getUnitPrice())
                        .multiply(BigDecimal.valueOf(value(item.getQuantity())));
                totalValue = totalValue.add(value);
                String categoryId = item.getCategoryId() == null ? null : item.getCategoryId().toString();
                InventorySummaryReportDTO.CategorySummaryDTO category = categoryId == null ? null : byCategory.get(categoryId);
                if (category == null) {
                    String name = item.getCategory() == null ? "Uncategorized" : item.getCategory().getName();
                    category = byCategory.computeIfAbsent(categoryId == null ? name : categoryId,
                            key -> InventorySummaryReportDTO.CategorySummaryDTO.builder()
                                    .categoryId(item.getCategoryId()).categoryName(name).build());
                }
                category.setItemCount(category.getItemCount() + 1);
                category.setTotalValue(safeDecimal(category.getTotalValue()).add(value));
                if (isLowStock(item)) category.setLowStockCount(category.getLowStockCount() + 1);
            }
            List<InventorySummaryReportDTO.CategorySummaryDTO> summaries = byCategory.values().stream()
                    .sorted(Comparator.comparing(InventorySummaryReportDTO.CategorySummaryDTO::getCategoryName,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
            int activeCount = items.size();
            int calculatedLow = lowCount;
            int calculatedOut = outCount;
            BigDecimal calculatedValue = totalValue;
            Platform.runLater(() -> {
                populateSummary(activeCount, activeCount, calculatedLow, calculatedOut, safe(categories).size(), calculatedValue);
                setCategorySummaries(summaries);
            });
            return (Void) null;
        }).exceptionally(ex -> {
            reportFailure("dashboard inventory data", ex);
            Platform.runLater(() -> {
                setStatus(summaryStatusLabel, "Could not load dashboard inventory data: " + describeFailure(ex), true);
                categoryPlaceholder.setText("Could not load category summaries: " + describeFailure(ex));
                setAllChartEmpty("Inventory data could not be loaded.");
            });
            return null;
        });
    }

    private CompletableFuture<List<ItemDTO>> loadAllItems(int page, List<ItemDTO> accumulated) {
        // ItemRepository.searchItems supplies its own stable name ordering.
        PageRequestDTO request = PageRequestDTO.builder().page(page).size(PAGE_SIZE).build();
        return apiService.searchItems(null, request).thenCompose(result -> {
            if (result == null || result.getContent() == null) return CompletableFuture.completedFuture(accumulated);
            accumulated.addAll(result.getContent());
            return result.isLast() || result.getContent().isEmpty()
                    ? CompletableFuture.completedFuture(accumulated)
                    : loadAllItems(page + 1, accumulated);
        });
    }

    private CompletableFuture<Void> loadLowStockItems() {
        return apiService.getLowStockItems().thenCombine(apiService.getOutOfStockItems(), (low, out) -> {
            Map<java.util.UUID, ItemDTO> unique = new LinkedHashMap<>();
            safe(out).forEach(item -> unique.put(item.getId(), item));
            safe(low).forEach(item -> unique.put(item.getId(), item));
            List<ItemDTO> combined = new ArrayList<>(unique.values());
            combined.sort(Comparator.comparing(ItemDTO::getQuantity, Comparator.nullsFirst(Integer::compareTo))
                    .thenComparing(ItemDTO::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
            Platform.runLater(() -> {
                allLowStockItems = List.copyOf(combined);
                handleTableSearch();
                lowStockPlaceholder.setText(combined.isEmpty() ? "No low-stock or out-of-stock items." : "No alerts are available.");
            });
            return (Void) null;
        }).exceptionally(ex -> {
            reportFailure("low-stock alerts", ex);
            Platform.runLater(() -> lowStockPlaceholder.setText("Could not load stock alerts: " + describeFailure(ex)));
            return null;
        });
    }

    private CompletableFuture<Void> loadRecentTransactions() {
        return apiService.getRecentTransactions().thenAccept(page -> Platform.runLater(() -> {
            allRecentTransactions = List.copyOf(page != null ? safe(page.getContent()) : List.of());
            handleTableSearch();
            recentTxnPlaceholder.setText("No recent transactions are available.");
        })).exceptionally(ex -> {
            reportFailure("recent transactions", ex);
            Platform.runLater(() -> recentTxnPlaceholder.setText(
                    "Could not load recent transactions: " + describeFailure(ex)));
            return null;
        });
    }

    private CompletableFuture<Void> loadRestrictedTransactionReport() {
        return apiService.getTransactionReport(null, null).thenAccept(report -> Platform.runLater(() -> {
            int inbound = 0;
            int outbound = 0;
            if (report != null) {
                for (TransactionReportDTO.TransactionTypeSummaryDTO summary : safe(report.getTypeSummaries())) {
                    if (summary.getType() != null && summary.getType().isInbound()) inbound += summary.getTotalQuantity();
                    else if (summary.getType() != null && summary.getType().isOutbound()) outbound += summary.getTotalQuantity();
                }
            }
            renderTransactionChart(inbound, outbound);
        })).exceptionally(ex -> {
            reportFailure("transaction movement report", ex);
            Platform.runLater(() -> setChartEmpty(transactionChartEmpty, transactionChart, true,
                    "Stock movement data could not be loaded: " + describeFailure(ex)));
            return null;
        });
    }

    private CompletableFuture<Void> loadPermittedTransactionSummary() {
        return loadAllTransactions(0, new ArrayList<>()).thenAccept(transactions -> {
            int inbound = 0;
            int outbound = 0;
            for (TransactionDTO transaction : transactions) {
                if (transaction.getTransactionType() == null || transaction.getQuantity() == null) continue;
                if (transaction.getTransactionType().isInbound()) inbound += transaction.getQuantity();
                else if (transaction.getTransactionType().isOutbound()) outbound += transaction.getQuantity();
            }
            int totalInbound = inbound;
            int totalOutbound = outbound;
            Platform.runLater(() -> renderTransactionChart(totalInbound, totalOutbound));
        }).exceptionally(ex -> {
            reportFailure("stock movement data", ex);
            Platform.runLater(() -> setChartEmpty(transactionChartEmpty, transactionChart, true,
                    "Stock movement data could not be loaded: " + describeFailure(ex)));
            return null;
        });
    }

    private CompletableFuture<List<TransactionDTO>> loadAllTransactions(int page, List<TransactionDTO> accumulated) {
        // TransactionRepository.searchTransactions orders by transactionDate DESC itself.
        PageRequestDTO request = PageRequestDTO.builder().page(page).size(PAGE_SIZE).build();
        return apiService.searchTransactions(null, request).thenCompose(result -> {
            if (result == null || result.getContent() == null) return CompletableFuture.completedFuture(accumulated);
            accumulated.addAll(result.getContent());
            return result.isLast() || result.getContent().isEmpty()
                    ? CompletableFuture.completedFuture(accumulated)
                    : loadAllTransactions(page + 1, accumulated);
        });
    }

    private void populateSummary(int total, int active, int low, int out, int categories, BigDecimal inventoryValue) {
        statsContainer.getChildren().clear();
        addStatCard("Total Items", NumberFormat.getIntegerInstance(Locale.ENGLISH).format(total), "#2563a6", "items");
        addStatCard("Total Categories", NumberFormat.getIntegerInstance(Locale.ENGLISH).format(categories), "#5367a5", "categories");
        addStatCard("Total Inventory Value", formatValue(inventoryValue), "#253d5b", "value");
        addStatCard("Low Stock Items", NumberFormat.getIntegerInstance(Locale.ENGLISH).format(low), "#c27a16", "alerts");
        addStatCard("Out of Stock Items", NumberFormat.getIntegerInstance(Locale.ENGLISH).format(out), "#b54745", "stock-out");
        addStatCard("Pending Transactions", pendingTransactionCount, "#8957a4", "transactions");
        if (sessionManager.isAdmin()) addStatCard("Active Users", activeUserCount, "#315b8a", "users");
        renderStockDistribution(active, low, out);
    }

    private void setCategorySummaries(List<InventorySummaryReportDTO.CategorySummaryDTO> categories) {
        categorySummaries.setAll(categories);
        categoryPlaceholder.setText(categories.isEmpty() ? "No categories are available." : "No category summaries are available.");
        renderCategoryCharts(categories);
    }

    private void renderCategoryCharts(List<InventorySummaryReportDTO.CategorySummaryDTO> categories) {
        if (categories.isEmpty()) {
            setChartEmpty(itemsByCategoryEmpty, itemsByCategoryChart, true, "No category data is available.");
            setChartEmpty(inventoryValueEmpty, inventoryValueChart, true, "No inventory value data is available.");
            return;
        }
        XYChart.Series<String, Number> counts = new XYChart.Series<>();
        XYChart.Series<String, Number> values = new XYChart.Series<>();
        for (InventorySummaryReportDTO.CategorySummaryDTO category : categories) {
            String name = category.getCategoryName() == null ? "Uncategorized" : category.getCategoryName();
            counts.getData().add(new XYChart.Data<>(name, category.getItemCount()));
            values.getData().add(new XYChart.Data<>(name, safeDecimal(category.getTotalValue())));
        }
        itemsByCategoryChart.getData().setAll(counts);
        inventoryValueChart.getData().setAll(values);
        setChartEmpty(itemsByCategoryEmpty, itemsByCategoryChart, false, "No category data is available.");
        setChartEmpty(inventoryValueEmpty, inventoryValueChart, false, "No inventory value data is available.");
    }

    private void renderStockDistribution(int active, int low, int out) {
        if (active <= 0) {
            stockDistributionChart.setData(FXCollections.observableArrayList());
            setChartEmpty(stockDistributionEmpty, stockDistributionChart, true, "No stock data is available.");
            return;
        }
        int safeLow = Math.min(active, Math.max(0, low));
        int safeOut = Math.min(active - safeLow, Math.max(0, out));
        int inStock = active - safeLow - safeOut;
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        data.add(new PieChart.Data("In Stock", inStock));
        data.add(new PieChart.Data("Low Stock", safeLow));
        data.add(new PieChart.Data("Out of Stock", safeOut));
        stockDistributionChart.setData(data);
        setChartEmpty(stockDistributionEmpty, stockDistributionChart, false, "No stock data is available.");
    }

    private void renderTransactionChart(int inbound, int outbound) {
        if (inbound == 0 && outbound == 0) {
            transactionChart.getData().clear();
            setChartEmpty(transactionChartEmpty, transactionChart, true, "No stock movement data is available.");
            return;
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Quantity");
        series.getData().add(new XYChart.Data<>("Stock IN", inbound));
        series.getData().add(new XYChart.Data<>("Stock OUT", outbound));
        transactionChart.getData().setAll(series);
        setChartEmpty(transactionChartEmpty, transactionChart, false, "No stock movement data is available.");
    }

    private void addStatCard(String title, String value, String color, String iconName) {
        VBox card = new VBox(8);
        card.getStyleClass().addAll("card", "stat-card");
        card.setPrefWidth(195);
        card.setMinWidth(170);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox top = new HBox(10);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        StackPane icon = new StackPane(UiIconFactory.create(iconName, "stat-vector-icon"));
        icon.getStyleClass().add("stat-icon");
        icon.setStyle("-fx-background-color: " + color + ";");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        titleLabel.setWrapText(true);
        top.getChildren().addAll(icon, titleLabel);
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        valueLabel.setStyle("-fx-text-fill: " + color + ";");
        valueLabel.setWrapText(true);
        card.getChildren().addAll(top, valueLabel);
        card.setAccessibleRole(AccessibleRole.BUTTON);
        card.setAccessibleText(title + ": " + value + ". Open related records.");
        card.setFocusTraversable(true);
        Tooltip.install(card, new Tooltip("Open " + title.toLowerCase(Locale.ROOT)));
        card.setOnMouseClicked(event -> {
            if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) openMetric(title);
        });
        card.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ENTER || event.getCode() == javafx.scene.input.KeyCode.SPACE) {
                openMetric(title);
                event.consume();
            }
        });
        statsContainer.getChildren().add(card);
        if ("Pending Transactions".equals(title)) pendingStatValue = valueLabel;
        if ("Active Users".equals(title)) activeUsersStatValue = valueLabel;
    }

    private void openMetric(String title) {
        MainController controller = MainController.getInstance();
        if (controller == null) return;
        switch (title) {
            case "Low Stock Items", "Out of Stock Items" -> controller.navigateToLowStock();
            case "Pending Transactions" -> controller.navigateToTransactions();
            case "Total Categories" -> controller.navigateToCategories();
            default -> controller.navigateToItems();
        }
    }

    private void setChartEmpty(Label empty, javafx.scene.Node chart, boolean show, String message) {
        empty.setText(message);
        empty.setVisible(show);
        empty.setManaged(show);
        chart.setVisible(!show);
        chart.setManaged(!show);
    }

    private void setAllChartEmpty(String message) {
        setChartEmpty(itemsByCategoryEmpty, itemsByCategoryChart, true, message);
        setChartEmpty(stockDistributionEmpty, stockDistributionChart, true, message);
        setChartEmpty(inventoryValueEmpty, inventoryValueChart, true, message);
        setChartEmpty(transactionChartEmpty, transactionChart, true, message);
    }

    private void setStatus(Label label, String text, boolean error) {
        label.setText(text);
        boolean visible = text != null && !text.isBlank();
        label.setVisible(visible);
        label.setManaged(visible);
        label.getStyleClass().remove("error-label");
        if (error && visible && !label.getStyleClass().contains("error-label")) label.getStyleClass().add("error-label");
    }

    private void reportFailure(String operation, Throwable failure) {
        log.error("Failed to load dashboard {}", operation, failure);
        Platform.runLater(() -> {
            if (summaryStatusLabel.getText() == null || summaryStatusLabel.getText().isBlank()
                    || summaryStatusLabel.getText().startsWith("Loading")) {
                setStatus(summaryStatusLabel, "Some dashboard data could not be loaded (" + operation
                        + "). Check the connection and refresh.", true);
            }
        });
    }

    private String describeFailure(Throwable failure) {
        Throwable cause = failure;
        while (cause != null && cause.getCause() != null) cause = cause.getCause();
        if (cause == null || cause.getMessage() == null || cause.getMessage().isBlank()) {
            return "Check your connection and permissions, then try again.";
        }
        return cause.getMessage();
    }

    private String transactionNumber(TransactionDTO transaction) {
        if (transaction.getReferenceNumber() != null && !transaction.getReferenceNumber().isBlank()) {
            return transaction.getReferenceNumber();
        }
        return transaction.getId() == null ? "—" : transaction.getId().toString();
    }

    private String stockStatus(ItemDTO item) {
        if (value(item.getQuantity()) == 0) return "OUT OF STOCK";
        if (isLowStock(item)) return "LOW STOCK";
        return "IN STOCK";
    }

    private boolean isLowStock(ItemDTO item) {
        return item.getQuantity() != null && item.getReorderLevel() != null
                && item.getQuantity() > 0 && item.getReorderLevel() > 0
                && item.getQuantity() <= item.getReorderLevel();
    }

    private <T> TableCell<T, String> statusCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                getStyleClass().removeAll("status-low", "status-out", "status-in", "status-approved", "status-pending");
                if (!empty && item != null) {
                    String style = switch (item) {
                        case "LOW STOCK" -> "status-low";
                        case "OUT OF STOCK" -> "status-out";
                        case "IN STOCK", "Approved" -> item.equals("Approved") ? "status-approved" : "status-in";
                        case "Pending" -> "status-pending";
                        default -> null;
                    };
                    if (style != null) getStyleClass().add(style);
                }
            }
        };
    }

    private String formatValue(BigDecimal value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.ENGLISH);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(value == null ? BigDecimal.ZERO : value);
    }

    private int value(Integer value) { return value == null ? 0 : value; }
    private BigDecimal safeDecimal(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
    private SimpleStringProperty string(String value) { return new SimpleStringProperty(value == null ? "—" : value); }
    private <T> List<T> safe(List<T> values) { return values == null ? List.of() : values; }
}
