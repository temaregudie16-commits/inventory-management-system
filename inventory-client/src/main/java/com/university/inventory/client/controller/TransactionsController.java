package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.enumtype.TransactionType;
import com.university.inventory.shared.enumtype.UserRole;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionsController {
    private static final Logger log = LoggerFactory.getLogger(TransactionsController.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int PAGE_SIZE = 100;

    @FXML private Label pageTitle;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> movementFilter;
    @FXML private DatePicker startDateFilter;
    @FXML private DatePicker endDateFilter;
    @FXML private Button newTransactionButton;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator transactionLoading;
    @FXML private TableView<TransactionDTO> transactionsTable;
    @FXML private TableColumn<TransactionDTO, String> colDate;
    @FXML private TableColumn<TransactionDTO, String> colReference;
    @FXML private TableColumn<TransactionDTO, String> colItem;
    @FXML private TableColumn<TransactionDTO, String> colType;
    @FXML private TableColumn<TransactionDTO, Integer> colQty;
    @FXML private TableColumn<TransactionDTO, String> colUser;
    @FXML private TableColumn<TransactionDTO, String> colApproved;
    @FXML private TableColumn<TransactionDTO, Void> colActions;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ObservableList<TransactionDTO> transactions = FXCollections.observableArrayList();
    private List<TransactionDTO> loadedTransactions = List.of();
    private String currentMovementMode = "All movements";

    @FXML
    public void initialize() {
        movementFilter.setItems(FXCollections.observableArrayList("All movements", "Stock In", "Stock Out"));
        movementFilter.getSelectionModel().selectFirst();
        movementFilter.valueProperty().addListener((observable, previous, current) -> {
            currentMovementMode = current == null ? "All movements" : current;
        });
        newTransactionButton.setVisible(sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF));
        newTransactionButton.setManaged(newTransactionButton.isVisible());
        transactionsTable.setItems(transactions);
        transactionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        transactionsTable.setPlaceholder(new Label("Loading transactions..."));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTransactionDate() == null ? "" : c.getValue().getTransactionDate().format(FMT)));
        colReference.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId() == null ? "" : c.getValue().getId().toString()));
        colItem.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getItem() == null ? "N/A" : c.getValue().getItem().getName()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTransactionType() == null ? "" : c.getValue().getTransactionType().getDisplayName()));
        colQty.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getQuantity() == null ? 0 : c.getValue().getQuantity()));
        colUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPerformedByName() == null ? "Unknown" : c.getValue().getPerformedByName()));
        colApproved.setCellValueFactory(c -> new SimpleStringProperty(Boolean.TRUE.equals(c.getValue().getIsApproved()) ? "Approved" : "Pending"));
        colApproved.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty ? null : status);
                getStyleClass().removeAll("status-approved", "status-pending");
                if (!empty && status != null) getStyleClass().add("Approved".equals(status) ? "status-approved" : "status-pending");
            }
        });
        colActions.setCellFactory(column -> new TableCell<>() {
            private final Button approve = new Button("Approve");
            private final Button reject = new Button("Reject");
            private final javafx.scene.layout.HBox actions = new javafx.scene.layout.HBox(6, approve, reject);
            {
                approve.getStyleClass().addAll("success-button", "table-action-button");
                reject.getStyleClass().addAll("danger-button", "table-action-button");
                approve.setOnAction(event -> updateApproval(getTableRow().getItem(), true));
                reject.setOnAction(event -> updateApproval(getTableRow().getItem(), false));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                TransactionDTO transaction = getTableRow() == null ? null : getTableRow().getItem();
                boolean canReview = sessionManager.isManagerOrAbove() && transaction != null
                        && !Boolean.TRUE.equals(transaction.getIsApproved());
                approve.setVisible(canReview); approve.setManaged(canReview);
                reject.setVisible(canReview); reject.setManaged(canReview);
                setGraphic(empty || !canReview ? null : actions);
            }
        });
        transactionsTable.setRowFactory(table -> {
            TableRow<TransactionDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) showDetails(row.getItem());
            });
            return row;
        });
        loadTransactions();
    }

    @FXML public void handleRefresh() { loadTransactions(); }
    @FXML public void handleSearch() { applyFilters(); }

    public void setMovementMode(String mode) {
        if (movementFilter == null) return;
        currentMovementMode = "Stock In".equals(mode) ? "Stock In" : "Stock Out".equals(mode) ? "Stock Out" : "All movements";
        movementFilter.getSelectionModel().select(currentMovementMode);
        applyFilters();
    }

    private void loadTransactions() {
        setLoading(true);
        setStatus("Loading transaction history...");
        loadTransactionPage(0, new ArrayList<>()).thenAccept(result -> Platform.runLater(() -> {
            setLoading(false);
            loadedTransactions = result;
            applyFilters();
            setStatus(result.isEmpty() ? "No transaction records found." : result.size() + " transaction records loaded.");
        })).exceptionally(ex -> {
            log.error("Failed to load transactions", ex);
            Platform.runLater(() -> {
                setLoading(false);
                transactions.clear();
                transactionsTable.setPlaceholder(new Label("Could not load transactions. Check the connection and retry."));
                setStatus("Transaction history could not be loaded: " + describeFailure(ex));
            });
            return null;
        });
    }

    private java.util.concurrent.CompletableFuture<List<TransactionDTO>> loadTransactionPage(int page, List<TransactionDTO> result) {
        PageRequestDTO request = PageRequestDTO.builder().page(page).size(PAGE_SIZE).sortBy("createdAt").sortDirection("desc").build();
        return apiService.searchTransactions(null, request).thenCompose(response -> {
            if (response == null || response.getContent() == null) return java.util.concurrent.CompletableFuture.completedFuture(result);
            result.addAll(response.getContent());
            return response.isLast() || response.getContent().isEmpty()
                    ? java.util.concurrent.CompletableFuture.completedFuture(result)
                    : loadTransactionPage(page + 1, result);
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String mode = movementFilter.getValue();
        LocalDate start = startDateFilter == null ? null : startDateFilter.getValue();
        LocalDate end = endDateFilter == null ? null : endDateFilter.getValue();
        if (start != null && end != null && end.isBefore(start)) {
            setStatus("The end date must be on or after the start date.");
            transactions.clear();
            return;
        }
        List<TransactionDTO> filtered = loadedTransactions.stream().filter(transaction -> {
            TransactionType type = transaction.getTransactionType();
            if ("Stock In".equals(mode) && (type == null || !type.isInbound())) return false;
            if ("Stock Out".equals(mode) && (type == null || !type.isOutbound())) return false;
            if (start != null || end != null) {
                if (transaction.getTransactionDate() == null) return false;
                LocalDate date = transaction.getTransactionDate().toLocalDate();
                if (start != null && date.isBefore(start)) return false;
                if (end != null && date.isAfter(end)) return false;
            }
            if (query.isEmpty()) return true;
            String searchable = String.join(" ",
                    transaction.getId() == null ? "" : transaction.getId().toString(),
                    transaction.getReferenceNumber() == null ? "" : transaction.getReferenceNumber(),
                    transaction.getItem() == null ? "" : transaction.getItem().getName(),
                    type == null ? "" : type.getDisplayName(),
                    transaction.getPerformedByName() == null ? "" : transaction.getPerformedByName()).toLowerCase(Locale.ROOT);
            return searchable.contains(query);
        }).toList();
        transactions.setAll(filtered);
        transactionsTable.setPlaceholder(new Label(filtered.isEmpty() ? "No transactions match these filters." : "No transaction records."));
        if (pageTitle != null) pageTitle.setText("Stock In".equals(mode) ? "Stock In" : "Stock Out".equals(mode) ? "Stock Out" : "Transactions");
    }

    private void updateApproval(TransactionDTO transaction, boolean approve) {
        if (transaction == null || !sessionManager.isManagerOrAbove()) return;
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle(approve ? "Approve transaction" : "Reject transaction");
        confirmation.setHeaderText((approve ? "Approve" : "Reject") + " this stock movement?");
        confirmation.setContentText("Transaction " + transaction.getId() + " · " +
                (transaction.getItem() == null ? "Inventory item" : transaction.getItem().getName()));
        confirmation.showAndWait().filter(ButtonType.OK::equals).ifPresent(button -> {
            var request = approve ? apiService.approveTransaction(transaction.getId()) : apiService.rejectTransaction(transaction.getId());
            request.thenRun(() -> Platform.runLater(() -> { setStatus(approve ? "Transaction approved." : "Transaction rejected."); loadTransactions(); }))
                    .exceptionally(error -> {
                        log.error("Could not review transaction", error);
                        Platform.runLater(() -> setStatus("Transaction could not be reviewed: " + describeFailure(error)));
                        return null;
                    });
        });
    }

    private void showDetails(TransactionDTO transaction) {
        String details = "Item: " + (transaction.getItem() == null ? "—" : transaction.getItem().getName())
                + "\nType: " + (transaction.getTransactionType() == null ? "—" : transaction.getTransactionType().getDisplayName())
                + "\nQuantity: " + transaction.getQuantity()
                + "\nDate: " + (transaction.getTransactionDate() == null ? "—" : transaction.getTransactionDate().format(FMT))
                + "\nReference: " + (transaction.getReferenceNumber() == null ? "—" : transaction.getReferenceNumber())
                + "\nPerformed by: " + (transaction.getPerformedByName() == null ? "—" : transaction.getPerformedByName())
                + "\nStatus: " + (Boolean.TRUE.equals(transaction.getIsApproved()) ? "Approved" : "Pending")
                + "\nNotes: " + (transaction.getNotes() == null ? "—" : transaction.getNotes());
        Alert detailsDialog = new Alert(Alert.AlertType.INFORMATION);
        detailsDialog.setTitle("Transaction details");
        detailsDialog.setHeaderText("Movement " + transaction.getId());
        detailsDialog.setContentText(details);
        detailsDialog.showAndWait();
    }

    @FXML
    public void handleNew() {
        if (!sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF)) {
            setStatus("Your role cannot create transactions.");
            return;
        }
        setLoading(true);
        loadItems(0, new ArrayList<>()).thenAccept(items -> Platform.runLater(() -> showCreateDialog(items)))
                .exceptionally(ex -> {
                    log.error("Could not load items for transaction form", ex);
                    Platform.runLater(() -> { setLoading(false); setStatus("Could not load items: " + describeFailure(ex)); });
                    return null;
                });
    }

    private java.util.concurrent.CompletableFuture<List<ItemDTO>> loadItems(int page, List<ItemDTO> result) {
        PageRequestDTO request = PageRequestDTO.builder().page(page).size(PAGE_SIZE).sortBy("name").sortDirection("asc").build();
        return apiService.searchItems(new SearchCriteriaDTO(), request).thenCompose(response -> {
            if (response == null || response.getContent() == null) return java.util.concurrent.CompletableFuture.completedFuture(result);
            result.addAll(response.getContent().stream().filter(item -> Boolean.TRUE.equals(item.getIsActive())).toList());
            return response.isLast() || response.getContent().isEmpty()
                    ? java.util.concurrent.CompletableFuture.completedFuture(result)
                    : loadItems(page + 1, result);
        });
    }

    private void showCreateDialog(List<ItemDTO> items) {
        setLoading(false);
        if (items.isEmpty()) { setStatus("No active items are available for a transaction."); return; }
        Dialog<TransactionDTO> dialog = new Dialog<>();
        dialog.setTitle("New Transaction");
        dialog.setHeaderText("Creating a transaction immediately updates item quantity. New entries are unapproved until reviewed.");
        ButtonType save = new ButtonType("Create Transaction", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        ComboBox<ItemDTO> itemCombo = new ComboBox<>(FXCollections.observableArrayList(items));
        itemCombo.setMaxWidth(Double.MAX_VALUE);
        itemCombo.setCellFactory(list -> itemCell());
        itemCombo.setButtonCell(itemCell());
        List<TransactionType> availableTypes = java.util.Arrays.stream(TransactionType.values())
                .filter(type -> "Stock In".equals(currentMovementMode) ? type.isInbound()
                        : "Stock Out".equals(currentMovementMode) ? type.isOutbound() : true).toList();
        ComboBox<TransactionType> typeCombo = new ComboBox<>(FXCollections.observableArrayList(availableTypes));
        typeCombo.setMaxWidth(Double.MAX_VALUE);
        typeCombo.setCellFactory(list -> typeCell());
        typeCombo.setButtonCell(typeCell());
        TextField quantity = new TextField(); quantity.setPromptText("Positive whole number");
        TextField unitCost = new TextField(); unitCost.setPromptText("Optional");
        TextField reference = new TextField(); reference.setPromptText("Optional");
        TextArea notes = new TextArea(); notes.setPromptText("Optional (up to 500 characters)"); notes.setPrefRowCount(2);
        DatePicker date = new DatePicker(LocalDate.now());
        GridPane grid = new GridPane(); grid.setHgap(12); grid.setVgap(10); grid.setPadding(new javafx.geometry.Insets(14));
        grid.addRow(0, new Label("Item*"), itemCombo);
        grid.addRow(1, new Label("Type*"), typeCombo);
        grid.addRow(2, new Label("Quantity*"), quantity);
        grid.addRow(3, new Label("Unit Cost"), unitCost);
        grid.addRow(4, new Label("Reference"), reference);
        grid.addRow(5, new Label("Date*"), date);
        grid.addRow(6, new Label("Notes"), notes);
        dialog.getDialogPane().setContent(grid);
        Button createButton = (Button) dialog.getDialogPane().lookupButton(save);
        createButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String problem = validateTransactionForm(itemCombo.getValue(), typeCombo.getValue(), quantity.getText(), unitCost.getText(), reference.getText(), notes.getText(), date.getValue());
            if (problem != null) { setStatus(problem); event.consume(); }
        });
        dialog.setResultConverter(button -> {
            if (button != save) return null;
            BigDecimal cost = unitCost.getText().isBlank() ? null : new BigDecimal(unitCost.getText().trim());
            return TransactionDTO.builder().itemId(itemCombo.getValue().getId())
                    .transactionType(typeCombo.getValue()).quantity(Integer.parseInt(quantity.getText().trim()))
                    .unitCost(cost).referenceNumber(reference.getText().trim()).notes(notes.getText().trim())
                    .transactionDate(date.getValue().atTime(LocalDateTime.now().toLocalTime())).isApproved(false).build();
        });
        dialog.showAndWait().ifPresent(dto -> apiService.createTransaction(dto).thenAccept(created -> Platform.runLater(() -> {
            setStatus("Transaction created. Stock quantity was updated by the server; approval remains pending.");
            loadTransactions();
        })).exceptionally(ex -> {
            log.error("Failed to create transaction", ex);
            Platform.runLater(() -> setStatus("Transaction was not created: " + describeFailure(ex)));
            return null;
        }));
    }

    private ListCell<ItemDTO> itemCell() {
        return new ListCell<>() { @Override protected void updateItem(ItemDTO item, boolean empty) {
            super.updateItem(item, empty); setText(empty || item == null ? "" : item.getItemCode() + " — " + item.getName());
        }};
    }

    private ListCell<TransactionType> typeCell() {
        return new ListCell<>() { @Override protected void updateItem(TransactionType type, boolean empty) {
            super.updateItem(type, empty); setText(empty || type == null ? "" : type.getDisplayName());
        }};
    }

    private String validateTransactionForm(ItemDTO item, TransactionType type, String quantity, String unitCost,
                                           String reference, String notes, LocalDate date) {
        if (item == null) return "Select an item.";
        if (type == null) return "Select a transaction type.";
        try { if (Integer.parseInt(quantity.trim()) <= 0) return "Quantity must be a positive whole number."; }
        catch (RuntimeException ex) { return "Enter a valid positive whole-number quantity."; }
        try {
            if (!unitCost.isBlank()) {
                BigDecimal cost = new BigDecimal(unitCost.trim());
                if (cost.signum() < 0 || cost.scale() > 4) return "Unit cost must be non-negative with at most 4 decimal places.";
            }
        } catch (NumberFormatException ex) { return "Enter a valid unit cost."; }
        if (reference.trim().length() > 200) return "Reference must not exceed 200 characters.";
        if (notes.trim().length() > 500) return "Notes must not exceed 500 characters.";
        if (date == null) return "Select a transaction date.";
        return null;
    }

    private void setStatus(String message) { if (statusLabel != null) statusLabel.setText(message); }
    private void setLoading(boolean loading) {
        if (transactionLoading != null) {
            transactionLoading.setVisible(loading);
            transactionLoading.setManaged(loading);
        }
    }
    private String describeFailure(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
