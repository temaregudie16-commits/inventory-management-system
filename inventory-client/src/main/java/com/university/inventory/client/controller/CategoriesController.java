package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.CategoryImageStore;
import com.university.inventory.shared.dto.CategoryDTO;
import com.university.inventory.shared.enumtype.UserRole;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.io.File;

public class CategoriesController {

    private static final Logger log = LoggerFactory.getLogger(CategoriesController.class);

    @FXML private TableView<CategoryDTO> categoriesTable;
    @FXML private TextField searchField;
    @FXML private Label statusLabel;
    @FXML private Button addCategoryButton;
    @FXML private TableColumn<CategoryDTO, String> colName;
    @FXML private TableColumn<CategoryDTO, CategoryDTO> colImage;
    @FXML private TableColumn<CategoryDTO, String> colDescription;
    @FXML private TableColumn<CategoryDTO, Boolean> colActive;
    @FXML private TableColumn<CategoryDTO, Void> colActions;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ObservableList<CategoryDTO> categories = FXCollections.observableArrayList();
    private List<CategoryDTO> allCategories = List.of();

    @FXML
    public void initialize() {
        setupTable();
        boolean canManage = sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER);
        addCategoryButton.setVisible(canManage);
        addCategoryButton.setManaged(canManage);
        loadCategories();
    }

    private void setupTable() {
        categoriesTable.setItems(categories);
        categoriesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        categoriesTable.setPlaceholder(new Label("Loading categories..."));
        colImage.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        colImage.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(CategoryDTO category, boolean empty) {
                super.updateItem(category, empty);
                setText(null);
                setGraphic(null);
                if (!empty && category != null) {
                    CategoryImageStore.find(category.getId()).ifPresent(path -> {
                        ImageView thumbnail = new ImageView(new Image(path.toUri().toString(), 44, 36, true, true));
                        thumbnail.setFitWidth(44);
                        thumbnail.setFitHeight(36);
                        thumbnail.setPreserveRatio(true);
                        setGraphic(thumbnail);
                    });
                }
            }
        });
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colDescription.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        colActive.setCellValueFactory(c -> new SimpleBooleanProperty(Boolean.TRUE.equals(c.getValue().getIsActive())));
        colActive.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : (Boolean.TRUE.equals(item) ? "Yes" : "No"));
            }
        });
        colActions.setCellFactory(column -> new TableCell<>() {
            private final Button edit = new Button("Edit");
            {
                edit.getStyleClass().addAll("secondary-button", "table-action-button");
                edit.setOnAction(event -> {
                    CategoryDTO category = getTableRow().getItem();
                    if (category != null) showCategoryDialog(category);
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null ? null : edit);
            }
        });
    }

    @FXML
    public void handleRefresh() {
        loadCategories();
    }

    @FXML public void handleSearch() { applySearch(); }

    private void applySearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(java.util.Locale.ROOT);
        categories.setAll(allCategories.stream().filter(category -> ((category.getName() == null ? "" : category.getName()) + " " +
                (category.getDescription() == null ? "" : category.getDescription())).toLowerCase(java.util.Locale.ROOT).contains(query)).toList());
        categoriesTable.setPlaceholder(new Label(categories.isEmpty() ? "No categories match your search." : "No categories found."));
    }

    private void loadCategories() {
        statusLabel.setText("Loading categories...");
        apiService.getAllActiveCategories().thenAccept(list -> Platform.runLater(() -> {
            allCategories = List.copyOf(list != null ? list : List.of());
            applySearch();
            statusLabel.setText(allCategories.isEmpty() ? "No active categories are available." : allCategories.size() + " active categories.");
        })).exceptionally(ex -> {
            log.error("Failed to load categories", ex);
            Platform.runLater(() -> {
                categoriesTable.setPlaceholder(new Label("Could not load categories. Check the connection and retry."));
                statusLabel.setText("Categories could not be loaded: " + ex.getMessage());
            });
            return null;
        });
    }

    @FXML
    public void handleAdd() {
        if (!sessionManager.hasRole(UserRole.ADMIN, UserRole.MANAGER)) return;
        showCategoryDialog(null);
    }

    private void showCategoryDialog(CategoryDTO existing) {
        Dialog<CategoryDTO> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Category" : "Edit Category");
        ButtonType ok = new ButtonType(existing == null ? "Create category" : "Save changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/com/university/inventory/client/css/app.css").toExternalForm());

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        TextField nameField = new TextField(existing == null ? "" : existing.getName());
        TextArea descField = new TextArea(existing == null || existing.getDescription() == null ? "" : existing.getDescription());
        descField.setPrefRowCount(3);
        CheckBox activeCheck = new CheckBox("Active");
        activeCheck.setSelected(existing == null || Boolean.TRUE.equals(existing.getIsActive()));
        ImageView preview = new ImageView();
        preview.setFitWidth(100); preview.setFitHeight(76); preview.setPreserveRatio(true);
        Label imageName = new Label("No category photo selected");
        File[] selectedImage = new File[1];
        if (existing != null) CategoryImageStore.find(existing.getId()).ifPresent(path -> {
            preview.setImage(new Image(path.toUri().toString(), 100, 76, true, true));
            imageName.setText("Saved category photo");
        });
        Button browse = new Button("Browse photo…");
        browse.getStyleClass().add("secondary-button");
        browse.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose a category photo");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Category images (PNG, JPG, GIF)", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File file = chooser.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (file == null) return;
            if (file.length() > 8L * 1024 * 1024) {
                statusLabel.setText("Choose a category photo smaller than 8 MB.");
                return;
            }
            Image image = new Image(file.toURI().toString(), 100, 76, true, true);
            if (image.isError()) {
                statusLabel.setText("The selected file is not a supported image.");
                return;
            }
            selectedImage[0] = file;
            preview.setImage(image);
            imageName.setText(file.getName());
        });
        HBox imagePicker = new HBox(10, preview, new VBox(8, browse, imageName));
        imagePicker.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Description:"), descField);
        grid.addRow(2, new Label("Photo:"), imagePicker);
        grid.addRow(3, new Label(""), activeCheck);
        dialog.getDialogPane().setContent(grid);
        Button save = (Button) dialog.getDialogPane().lookupButton(ok);
        save.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            if (name.isBlank() || name.length() > 100) {
                statusLabel.setText("Category name is required and must be 100 characters or fewer.");
                event.consume();
            } else if (descField.getText() != null && descField.getText().length() > 500) {
                statusLabel.setText("Description must be 500 characters or fewer.");
                event.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn == ok) {
                CategoryDTO dto = existing == null ? new CategoryDTO() : existing;
                dto.setName(nameField.getText().trim());
                dto.setDescription(descField.getText().trim());
                dto.setIsActive(activeCheck.isSelected());
                return dto;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(dto -> {
            (existing == null ? apiService.createCategory(dto) : apiService.updateCategory(existing.getId(), dto)).thenAccept(saved -> Platform.runLater(() -> {
                if (selectedImage[0] != null && saved != null) {
                    try {
                        CategoryImageStore.save(saved.getId(), selectedImage[0].toPath());
                    } catch (Exception imageError) {
                        log.error("Category saved but its photo could not be saved", imageError);
                        new Alert(Alert.AlertType.WARNING, "Category saved, but its photo could not be saved: " + imageError.getMessage()).showAndWait();
                    }
                }
                statusLabel.setText(existing == null ? "Category created." : "Category updated.");
                loadCategories();
            })).exceptionally(ex -> {
                log.error("Failed to save category", ex);
                Platform.runLater(() -> statusLabel.setText("Category could not be saved: " + ex.getMessage()));
                return null;
            });
        });
    }
}
