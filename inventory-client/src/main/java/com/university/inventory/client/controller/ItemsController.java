package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.ProductImageStore;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.CategoryDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.StorageLocationDTO;
import com.university.inventory.shared.enumtype.ItemStatus;
import com.university.inventory.shared.enumtype.UserRole;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.io.File;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ItemsController {

    private static final Logger log = LoggerFactory.getLogger(ItemsController.class);

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private ComboBox<CategoryDTO> categoryFilter;
    @FXML private TableView<ItemDTO> itemsTable;
    @FXML private TableColumn<ItemDTO, String> colItemCode;
    @FXML private TableColumn<ItemDTO, ItemDTO> colImage;
    @FXML private TableColumn<ItemDTO, String> colName;
    @FXML private TableColumn<ItemDTO, String> colCategory;
    @FXML private TableColumn<ItemDTO, String> colUnit;
    @FXML private TableColumn<ItemDTO, BigDecimal> colPrice;
    @FXML private TableColumn<ItemDTO, Integer> colQuantity;
    @FXML private TableColumn<ItemDTO, Integer> colReorder;
    @FXML private TableColumn<ItemDTO, String> colLocation;
    @FXML private TableColumn<ItemDTO, String> colStatus;
    @FXML private TableColumn<ItemDTO, Void> colActions;
    @FXML private Label paginationInfo;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;
    @FXML private ComboBox<Integer> pageSizeCombo;
    @FXML private Button addItemButton;
    @FXML private ProgressIndicator itemsLoading;
    @FXML private Label itemsStatusLabel;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();

    private final ObservableList<ItemDTO> items = FXCollections.observableArrayList();
    private final ObservableList<CategoryDTO> categories = FXCollections.observableArrayList();
    private final ObservableList<StorageLocationDTO> storageLocations = FXCollections.observableArrayList();

    private PageRequestDTO pageRequest = new PageRequestDTO();
    private SearchCriteriaDTO currentCriteria = new SearchCriteriaDTO();

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        setupPagination();
        boolean canManageItems = sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF);
        if (addItemButton != null) {
            addItemButton.setVisible(canManageItems);
            addItemButton.setManaged(canManageItems);
        }
        loadCategories();
        loadStorageLocations();
        loadItems();
    }

    private void setupTable() {
        itemsTable.setItems(items);
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        itemsTable.setPlaceholder(new Label("No items found. Adjust your filters or add an item."));
        itemsTable.setRowFactory(tv -> {
            TableRow<ItemDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    handleEditItem(row.getItem());
                }
            });
            return row;
        });

        colItemCode.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getItemCode()));
        colImage.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue()));
        colImage.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(ItemDTO item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(null);
                if (!empty && item != null) {
                    ProductImageStore.find(item.getId()).ifPresent(path -> {
                        ImageView thumbnail = new ImageView(new Image(path.toUri().toString(), 48, 38, true, true, true));
                        thumbnail.setFitWidth(48);
                        thumbnail.setFitHeight(38);
                        thumbnail.setPreserveRatio(true);
                        setGraphic(thumbnail);
                    });
                }
            }
        });
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        colCategory.setCellValueFactory(cell -> new SimpleStringProperty(
            cell.getValue().getCategory() != null ? cell.getValue().getCategory().getName() : "N/A"));
        colUnit.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getUnitOfMeasure()));
        colPrice.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getUnitPrice()));
        colQuantity.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getQuantity()));
        colReorder.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getReorderLevel()));
        colLocation.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStorageLocationName() != null ? cell.getValue().getStorageLocationName() : cell.getValue().getLocation()));

        colStatus.setCellValueFactory(cell -> {
            ItemStatus status = cell.getValue().getStatus();
            return new SimpleStringProperty(status != null ? status.getDisplayName() : "Unknown");
        });

        // Status cell styling
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    getStyleClass().removeAll("badge-success", "badge-warning", "badge-danger", "badge-info");
                } else {
                    setText(item);
                    getStyleClass().removeAll("badge-success", "badge-warning", "badge-danger", "badge-info");
                    switch (item) {
                        case "Active", "In Stock" -> getStyleClass().add("badge-success");
                        case "Low Stock" -> getStyleClass().add("badge-warning");
                        case "Out of Stock" -> getStyleClass().add("badge-danger");
                        default -> getStyleClass().add("badge-info");
                    }
                }
            }
        });

        // Price formatting
        colPrice.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("$%.2f", item));
                }
            }
        });

        // Actions column
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn);

            {
                editBtn.getStyleClass().addAll("secondary-button", "icon-button");
                deleteBtn.getStyleClass().addAll("danger-button", "icon-button");
                editBtn.setTooltip(new Tooltip("Edit item"));
                deleteBtn.setTooltip(new Tooltip("Deactivate item"));
                boolean canEdit = sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF);
                editBtn.setVisible(canEdit);
                editBtn.setManaged(canEdit);
                boolean canDeactivate = sessionManager.isAdmin();
                deleteBtn.setVisible(canDeactivate);
                deleteBtn.setManaged(canDeactivate);
                editBtn.setOnAction(e -> {
                    ItemDTO selected = getTableRow().getItem();
                    if (selected != null) handleEditItem(selected);
                });
                deleteBtn.setOnAction(e -> {
                    ItemDTO selected = getTableRow().getItem();
                    if (selected != null) handleDeleteItem(selected);
                });
                buttons.setAlignment(javafx.geometry.Pos.CENTER);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else if (getTableRow() != null && getTableRow().getItem() != null) {
                    setGraphic(buttons);
                } else {
                    setGraphic(null);
                }
            }
        });
    }

    private void setupFilters() {
        // Status filter
        statusFilter.getItems().addAll("All", "Active", "Low Stock", "Out of Stock", "Discontinued", "Pending Reorder");
        statusFilter.getSelectionModel().selectFirst();

        // Page size
        pageSizeCombo.getItems().addAll(10, 20, 50, 100);
        pageSizeCombo.getSelectionModel().select(20);
    }

    private void setupPagination() {
        pageSizeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                pageRequest.setSize(newVal);
                pageRequest.setPage(0);
                loadItems();
            }
        });
    }

    private void loadCategories() {
        Task<List<CategoryDTO>> task = new Task<>() {
            @Override
            protected List<CategoryDTO> call() throws Exception {
                return apiService.getAllActiveCategories().join();
            }
        };

        task.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                categories.setAll(task.getValue());
                categoryFilter.setItems(categories);

                // Add "All" option at the beginning
                categoryFilter.setCellFactory(cb -> new ListCell<>() {
                    @Override
                    protected void updateItem(CategoryDTO item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText("All Categories");
                        } else {
                            setText(item.getName());
                        }
                    }
                });
                categoryFilter.setButtonCell(new ListCell<>() {
                    @Override
                    protected void updateItem(CategoryDTO item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText("All Categories");
                        } else {
                            setText(item.getName());
                        }
                    }
                });

                categoryFilter.getSelectionModel().selectFirst();
            });
        });

        task.setOnFailed(e -> log.error("Failed to load categories", task.getException()));

        new Thread(task).start();
    }

    private void loadStorageLocations() {
        apiService.getStorageLocations().thenAccept(result -> Platform.runLater(() -> storageLocations.setAll(result == null ? List.of() : result)))
                .exceptionally(error -> { log.warn("Storage locations are unavailable; legacy location text remains available.", error); return null; });
    }

    private void loadItems() {
        setLoading(true);

        // Build criteria
        currentCriteria = new SearchCriteriaDTO();
        String search = searchField.getText().trim();
        if (!search.isEmpty()) {
            currentCriteria.setKeyword(search);
        }

        String status = statusFilter.getValue();
        if (status != null && !status.equals("All")) {
            try {
                currentCriteria.setStatus(ItemStatus.valueOf(status.replace(" ", "_").toUpperCase()));
            } catch (IllegalArgumentException ex) {
                // Ignore invalid status
            }
        }

        CategoryDTO category = categoryFilter.getValue();
        if (category != null) {
            currentCriteria.setCategoryId(category.getId());
        }

        Task<PageResponseDTO<ItemDTO>> task = new Task<>() {
            @Override
            protected PageResponseDTO<ItemDTO> call() throws Exception {
                return apiService.searchItems(currentCriteria, pageRequest).join();
            }
        };

        task.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                setLoading(false);
                PageResponseDTO<ItemDTO> response = task.getValue();
                if (response != null) {
                    items.setAll(response.getContent());
                    updatePaginationInfo(response);
                    itemsStatusLabel.setText(response.getTotalElements() == 0 ? "No inventory items match these filters." : "");
                } else {
                    itemsStatusLabel.setText("The inventory service returned no item data.");
                }
            });
        });

        task.setOnFailed(e -> {
            Platform.runLater(() -> {
                setLoading(false);
                log.error("Failed to load items", task.getException());
                String failure = describeFailure(task.getException());
                itemsTable.setPlaceholder(new Label("Items could not be loaded. Check the connection and try again."));
                itemsStatusLabel.setText("Items could not be loaded: " + failure);
            });
        });

        new Thread(task).start();
    }

    private void updatePaginationInfo(PageResponseDTO<ItemDTO> response) {
        long start = response.getTotalElements() == 0 ? 0 : (long) response.getPage() * response.getSize() + 1;
        long end = response.getTotalElements() == 0 ? 0
                : Math.min(start + response.getContent().size() - 1, response.getTotalElements());
        paginationInfo.setText(String.format("Showing %d-%d of %d items", start, end, response.getTotalElements()));

        prevPageBtn.setDisable(response.isFirst());
        nextPageBtn.setDisable(response.isLast());
    }

    @FXML
    public void handleSearch() {
        pageRequest.setPage(0);
        loadItems();
    }

    public void searchText(String text) {
        searchField.setText(text == null ? "" : text);
        pageRequest.setPage(0);
        loadItems();
    }

    @FXML
    public void handleResetFilters() {
        searchField.clear();
        statusFilter.getSelectionModel().selectFirst();
        categoryFilter.getSelectionModel().selectFirst();
        pageRequest.setPage(0);
        loadItems();
    }

    @FXML
    public void handlePrevPage() {
        if (pageRequest.getPage() > 0) {
            pageRequest.setPage(pageRequest.getPage() - 1);
            loadItems();
        }
    }

    @FXML
    public void handleNextPage() {
        pageRequest.setPage(pageRequest.getPage() + 1);
        loadItems();
    }

    @FXML
    public void handlePageSizeChange() {
        loadItems();
    }

    @FXML
    public void handleTableClick(javafx.scene.input.MouseEvent event) {
        if (event.getClickCount() == 2) {
            ItemDTO selected = itemsTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                handleEditItem(selected);
            }
        }
    }

    @FXML public void handleImportCsv() { importItemsFile("csv"); }
    @FXML public void handleImportExcel() { importItemsFile("xlsx"); }

    private void importItemsFile(String format) {
        if (!sessionManager.isManagerOrAbove()) { showError("Only administrators and managers can import items."); return; }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select inventory " + format.toUpperCase() + " file");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(format.toUpperCase() + " files", "*." + format));
        File file = chooser.showOpenDialog(itemsTable.getScene().getWindow());
        if (file == null) return;
        itemsStatusLabel.setText("Importing " + format.toUpperCase() + " and validating rows…");
        apiService.importItemsFile(file, format).thenAccept(result -> Platform.runLater(() -> {
            Object imported = result.getOrDefault("imported", 0);
            Object failed = result.getOrDefault("failed", 0);
            Object errors = result.getOrDefault("errors", List.of());
            itemsStatusLabel.setText(format.toUpperCase() + " import completed. Imported: " + imported + ", failed: " + failed + ". " + errors);
            loadItems();
        })).exceptionally(error -> { Platform.runLater(() -> showError(format.toUpperCase() + " import failed: " + describeFailure(error))); return null; });
    }

    @FXML public void handleExportCsv() { exportItemsFile("csv"); }
    @FXML public void handleExportExcel() { exportItemsFile("xlsx"); }

    private void exportItemsFile(String format) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export inventory");
        chooser.setInitialFileName("inventory-items." + format);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(format.toUpperCase() + " files", "*." + format));
        File destination = chooser.showSaveDialog(itemsTable.getScene().getWindow());
        if (destination == null) return;
        itemsStatusLabel.setText("Preparing " + format.toUpperCase() + " export…");
        apiService.exportItems(format).thenAccept(bytes -> Platform.runLater(() -> {
            try {
                java.nio.file.Files.write(destination.toPath(), bytes);
                itemsStatusLabel.setText("Export saved: " + destination.getAbsolutePath());
            } catch (java.io.IOException e) { showError("Could not save export: " + e.getMessage()); }
        })).exceptionally(error -> { Platform.runLater(() -> showError("Export failed: " + describeFailure(error))); return null; });
    }

    @FXML
    public void handleAddItem() {
        if (sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF)) {
            showItemDialog(null);
        }
    }

    private void handleEditItem(ItemDTO item) {
        if (sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF)) {
            showItemDialog(item);
        }
    }

    private void showItemDialog(ItemDTO item) {
        Dialog<ItemDTO> dialog = new Dialog<>();
        dialog.setTitle(item == null ? "Add New Item" : "Edit Item: " + item.getItemCode());
        dialog.setHeaderText(item == null ? "Enter item details" : "Modify item details");
        ButtonType saveItemButton = new ButtonType("Save Item", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveItemButton, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/com/university/inventory/client/css/app.css").toExternalForm());

        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20));

        TextField itemCodeField = new TextField(item != null ? item.getItemCode() : "");
        itemCodeField.setDisable(item != null);
        TextField nameField = new TextField(item != null ? item.getName() : "");
        TextArea descField = new TextArea(item != null ? item.getDescription() : "");
        descField.setPrefRowCount(3);

        ComboBox<CategoryDTO> categoryCombo = new ComboBox<>(categories);
        if (item != null && item.getCategoryId() != null) {
            categoryCombo.getSelectionModel().select(
                categories.stream().filter(c -> c.getId().equals(item.getCategoryId())).findFirst().orElse(null)
            );
        }
        categoryCombo.setCellFactory(cb -> new ListCell<>() {
            @Override
            protected void updateItem(CategoryDTO cat, boolean empty) {
                super.updateItem(cat, empty);
                setText(empty || cat == null ? "" : cat.getName());
            }
        });
        categoryCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(CategoryDTO cat, boolean empty) {
                super.updateItem(cat, empty);
                setText(empty || cat == null ? "" : cat.getName());
            }
        });

        TextField unitField = new TextField(item != null ? item.getUnitOfMeasure() : "PCS");
        TextField priceField = new TextField(item != null ? item.getUnitPrice().toString() : "0.00");
        TextField qtyField = new TextField(item != null ? String.valueOf(item.getQuantity()) : "0");
        TextField reorderField = new TextField(item != null ? String.valueOf(item.getReorderLevel()) : "10");
        TextField locationField = new TextField(item != null ? item.getLocation() : "");
        ComboBox<StorageLocationDTO> storageLocationCombo = new ComboBox<>(storageLocations);
        storageLocationCombo.setPromptText("Select structured location");
        storageLocationCombo.setMaxWidth(Double.MAX_VALUE);
        storageLocationCombo.setCellFactory(cb -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(StorageLocationDTO value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? "" : value.getCode() + " — " + value.getName());
            }
        });
        storageLocationCombo.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(StorageLocationDTO value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? "Select structured location" : value.getCode() + " — " + value.getName());
            }
        });
        if (item != null && item.getStorageLocationId() != null) {
            storageLocations.stream().filter(x -> x.getId().equals(item.getStorageLocationId())).findFirst().ifPresent(storageLocationCombo::setValue);
        }
        TextField supplierField = new TextField(item != null ? item.getSupplier() : "");
        CheckBox assetCheck = new CheckBox("Is Asset");
        assetCheck.setSelected(item != null && item.getIsAsset());
        ImageView productPreview = new ImageView();
        productPreview.setFitWidth(112);
        productPreview.setFitHeight(86);
        productPreview.setPreserveRatio(true);
        productPreview.getStyleClass().add("product-image-preview");
        Label imageSelectionLabel = new Label("No product photo selected");
        File[] selectedImage = new File[1];
        if (item != null) {
            ProductImageStore.find(item.getId()).ifPresent(path -> {
                productPreview.setImage(new Image(path.toUri().toString(), 112, 86, true, true, true));
                imageSelectionLabel.setText("Saved product photo");
            });
        }
        Button browseImageButton = new Button("Browse…");
        browseImageButton.getStyleClass().add("secondary-button");
        browseImageButton.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose a product photo");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Product images (PNG, JPG, GIF)", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File chosen = chooser.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (chosen == null) return;
            if (chosen.length() > 8L * 1024 * 1024) {
                showError("Choose an image smaller than 8 MB.");
                return;
            }
            try {
                Image preview = new Image(chosen.toURI().toString(), 112, 86, true, true, true);
                if (preview.isError()) throw new IllegalArgumentException("The selected file is not a supported image.");
                selectedImage[0] = chosen;
                productPreview.setImage(preview);
                imageSelectionLabel.setText(chosen.getName());
            } catch (RuntimeException ex) {
                showError(ex.getMessage() == null ? "Could not read the selected image." : ex.getMessage());
            }
        });
        HBox imagePicker = new HBox(10, productPreview, new VBox(8, browseImageButton, imageSelectionLabel));
        imagePicker.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        grid.addRow(0, new Label("Item Code:"), itemCodeField);
        grid.addRow(1, new Label("Name:*"), nameField);
        grid.addRow(2, new Label("Description:"), descField);
        grid.addRow(3, new Label("Category:*"), categoryCombo);
        grid.addRow(4, new Label("Unit:"), unitField);
        grid.addRow(5, new Label("Unit Price:*"), priceField);
        grid.addRow(6, new Label("Quantity:"), qtyField);
        grid.addRow(7, new Label("Reorder Level:"), reorderField);
        grid.addRow(8, new Label("Location:"), locationField);
        grid.addRow(9, new Label("Supplier:"), supplierField);
        grid.addRow(10, new Label(""), assetCheck);
        grid.addRow(11, new Label("Product photo:"), imagePicker);

        ScrollPane dialogScroll = new ScrollPane(grid);
        dialogScroll.setFitToWidth(true);
        dialogScroll.setPrefViewportHeight(560);
        dialogScroll.setMaxHeight(680);
        dialog.getDialogPane().setContent(dialogScroll);

        // Validation
        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveItemButton);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            String validationError = validateItemForm(itemCodeField.getText(), nameField.getText(),
                    categoryCombo.getValue(), priceField.getText(), qtyField.getText(), reorderField.getText());
            if (validationError != null) {
                showError(validationError);
                e.consume();
            }
        });

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveItemButton) {
                var builder = ItemDTO.builder()
                    .itemCode(itemCodeField.getText().trim())
                    .name(nameField.getText().trim())
                    .description(descField.getText().trim())
                    .categoryId(categoryCombo.getValue().getId())
                    .unitOfMeasure(unitField.getText().trim())
                    .unitPrice(new BigDecimal(priceField.getText().trim()))
                    .quantity(Integer.parseInt(qtyField.getText().trim()))
                    .reorderLevel(Integer.parseInt(reorderField.getText().trim()))
                    .location(locationField.getText().trim())
                    .supplier(supplierField.getText().trim())
                    .isAsset(assetCheck.isSelected())
                    .isActive(true);

                if (item != null) {
                    builder.id(item.getId());
                }

                return builder.build();
            }
            return null;
        });

        Optional<ItemDTO> result = dialog.showAndWait();
        result.ifPresent(dto -> saveItem(dto, selectedImage[0]));
    }

    private void saveItem(ItemDTO item, File selectedImage) {
        Task<ItemDTO> task = new Task<>() {
            @Override
            protected ItemDTO call() throws Exception {
                if (item.getId() == null) {
                    return apiService.createItem(item).join();
                } else {
                    return apiService.updateItem(item.getId(), item).join();
                }
            }
        };

        task.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                ItemDTO saved = task.getValue();
                if (selectedImage != null && saved != null && saved.getId() != null) {
                    try {
                        ProductImageStore.save(saved.getId(), selectedImage.toPath());
                    } catch (Exception imageError) {
                        log.error("Item saved but its product photo could not be stored", imageError);
                        showError("Item saved, but its photo could not be saved: " + imageError.getMessage());
                    }
                }
                loadItems();
                showInfo(item.getId() == null ? "Item created successfully" : "Item updated successfully");
            });
        });

        task.setOnFailed(e -> {
            Platform.runLater(() -> {
                log.error("Failed to save item", task.getException());
                showError("Failed to save item: " + task.getException().getMessage());
            });
        });

        new Thread(task).start();
    }

    private void handleDeleteItem(ItemDTO item) {
        if (!sessionManager.isAdmin()) {
            showError("Only administrators can deactivate items.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Deactivate Item");
        confirm.setHeaderText("Deactivate " + item.getItemCode() + " - " + item.getName() + "?");
        confirm.setContentText("The item will be hidden from active inventory. Its record and transaction history will be preserved.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Task<Void> task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    apiService.deleteItem(item.getId()).join();
                    return null;
                }
            };

            task.setOnSucceeded(e -> Platform.runLater(() -> {
                loadItems();
                showInfo("Item deactivated successfully. Its history has been preserved.");
            }));

            task.setOnFailed(e -> Platform.runLater(() -> {
                log.error("Failed to delete item", task.getException());
                showError("Failed to deactivate item: " + task.getException().getMessage());
            }));

            new Thread(task).start();
        }
    }

    private void setLoading(boolean loading) {
        itemsTable.setDisable(loading);
        itemsLoading.setVisible(loading);
        itemsLoading.setManaged(loading);
        searchField.setDisable(loading);
        statusFilter.setDisable(loading);
        categoryFilter.setDisable(loading);
        if (loading && items.isEmpty()) {
            itemsTable.setPlaceholder(new Label("Loading items…"));
            itemsStatusLabel.setText("Loading inventory items…");
        } else if (!loading) {
            itemsTable.setPlaceholder(new Label("No items found. Adjust your filters or add an item."));
            if (itemsStatusLabel.getText().startsWith("Loading")) itemsStatusLabel.setText("");
        }
    }

    private String describeFailure(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    private String validateItemForm(String itemCode, String name, CategoryDTO category,
                                    String priceText, String quantityText, String reorderText) {
        if (itemCode == null || itemCode.isBlank()) return "Item code is required.";
        if (itemCode.trim().length() > 50) return "Item code must not exceed 50 characters.";
        if (name == null || name.isBlank()) return "Item name is required.";
        if (name.trim().length() > 200) return "Item name must not exceed 200 characters.";
        if (category == null) return "Select an item category.";
        try {
            BigDecimal price = new BigDecimal(priceText.trim());
            if (price.signum() < 0) return "Unit price cannot be negative.";
            if (price.scale() > 4) return "Unit price must have no more than 4 decimal places.";
            if (Integer.parseInt(quantityText.trim()) < 0) return "Quantity cannot be negative.";
            if (Integer.parseInt(reorderText.trim()) < 0) return "Reorder level cannot be negative.";
        } catch (NumberFormatException | NullPointerException ex) {
            return "Enter a valid price, quantity, and reorder level.";
        }
        return null;
    }

    private void showError(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private void showInfo(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
