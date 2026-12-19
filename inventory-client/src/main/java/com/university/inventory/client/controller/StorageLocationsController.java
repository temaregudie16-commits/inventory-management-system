
package com.university.inventory.client.controller;

import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.shared.dto.StorageLocationDTO;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class StorageLocationsController {

    private final ApiService api = ApiService.getInstance();
    private final SessionManager session = SessionManager.getInstance();
    private final ObservableList<StorageLocationDTO> rows =
            FXCollections.observableArrayList();

    @FXML private TableView<StorageLocationDTO> table;
    @FXML private TableColumn<StorageLocationDTO, String> codeColumn;
    @FXML private TableColumn<StorageLocationDTO, String> nameColumn;
    @FXML private TableColumn<StorageLocationDTO, String> typeColumn;
    @FXML private TableColumn<StorageLocationDTO, String> parentColumn;
    @FXML private Label statusLabel;
    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button deactivateButton;

    @FXML
    public void initialize() {
        table.setItems(rows);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        codeColumn.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getCode()));

        nameColumn.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getName()));

        typeColumn.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getType()));

        parentColumn.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getParentName() == null
                                ? "—"
                                : c.getValue().getParentName()));

        boolean canManage = session.isManagerOrAbove();

        addButton.setDisable(!canManage);
        editButton.setDisable(!canManage);
        deactivateButton.setDisable(!session.isAdmin());

        table.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    editButton.setDisable(
                            newValue == null || !session.isManagerOrAbove());

                    deactivateButton.setDisable(
                            newValue == null || !session.isAdmin());
                });

        load();
    }

    @FXML
    public void refresh() {
        load();
    }

    @FXML
    public void add() {
        if (!session.isManagerOrAbove()) {
            statusLabel.setText(
                    "You do not have permission to add locations.");
            return;
        }

        edit(null);
    }

    @FXML
    public void editSelected() {
        StorageLocationDTO selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            statusLabel.setText(
                    "Please select a storage location to edit.");
            return;
        }

        if (!session.isManagerOrAbove()) {
            statusLabel.setText(
                    "You do not have permission to edit locations.");
            return;
        }

        edit(selected);
    }

    @FXML
    public void deactivateSelected() {
        StorageLocationDTO selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            statusLabel.setText(
                    "Please select a storage location to deactivate.");
            return;
        }

        if (!session.isAdmin()) {
            statusLabel.setText(
                    "Only administrators can deactivate locations.");
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION);

        confirm.setTitle("Deactivate Storage Location");
        confirm.setHeaderText("Confirm deactivation");
        confirm.setContentText(
                "Are you sure you want to deactivate:\n\n"
                        + selected.getCode() + " — "
                        + selected.getName()
                        + "\n\nThis action may be blocked if the location "
                        + "has active children or inventory items.");

        ButtonType yes = new ButtonType(
                "Deactivate", ButtonBar.ButtonData.OK_DONE);

        ButtonType no = new ButtonType(
                "Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);

        confirm.getButtonTypes().setAll(yes, no);

        if (confirm.showAndWait().orElse(no) != yes) {
            return;
        }

        deactivateButton.setDisable(true);
        statusLabel.setText("Deactivating location...");

        api.deactivateStorageLocation(selected.getId())
                .thenRun(() -> Platform.runLater(() -> {
                    statusLabel.setText(
                            "Location " + selected.getCode()
                                    + " deactivated successfully.");

                    load();
                }))
                .exceptionally(error -> {
                    Platform.runLater(() -> {
                        deactivateButton.setDisable(
                                !session.isAdmin()
                                        || table.getSelectionModel()
                                        .getSelectedItem() == null);

                        fail(error);
                    });

                    return null;
                });
    }

    private void load() {
        statusLabel.setText("Loading storage locations...");

        api.getStorageLocations()
                .thenAccept(result -> Platform.runLater(() -> {
                    rows.setAll(
                            result == null ? List.of() : result);

                    statusLabel.setText(
                            rows.size()
                                    + " active storage locations.");

                    if (rows.isEmpty()) {
                        statusLabel.setText(
                                "No active storage locations found.");
                    }
                }))
                .exceptionally(error -> {
                    Platform.runLater(() -> fail(error));
                    return null;
                });
    }

    private void edit(StorageLocationDTO existing) {
        Dialog<StorageLocationDTO> dialog = new Dialog<>();

        dialog.setTitle(
                existing == null
                        ? "Add Storage Location"
                        : "Edit Storage Location");

        dialog.setHeaderText(
                existing == null
                        ? "Create a new storage location"
                        : "Update storage location details");

        ButtonType save = new ButtonType(
                "Save Location", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes()
                .addAll(save, ButtonType.CANCEL);

        GridPane form = new GridPane();

        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(18));

        TextField code = new TextField(
                existing == null ? "" : existing.getCode());

        code.setPromptText("Example: WH-001");

        TextField name = new TextField(
                existing == null ? "" : existing.getName());

        name.setPromptText("Enter location name");

        ComboBox<String> type = new ComboBox<>(
                FXCollections.observableArrayList(
                        "WAREHOUSE", "ROOM", "SHELF", "RACK", "BIN"));

        type.setMaxWidth(Double.MAX_VALUE);

        type.setValue(
                existing == null
                        ? "WAREHOUSE"
                        : existing.getType());

        ComboBox<StorageLocationDTO> parent =
                new ComboBox<>();

        parent.setMaxWidth(Double.MAX_VALUE);

        parent.setItems(
                FXCollections.observableArrayList(
                        rows.stream()
                                .filter(x -> existing == null
                                        || !x.getId().equals(
                                                existing.getId()))
                                .toList()));

        parent.setCellFactory(c -> new ListCell<>() {
            @Override
            protected void updateItem(
                    StorageLocationDTO value,
                    boolean empty) {

                super.updateItem(value, empty);

                setText(empty || value == null
                        ? ""
                        : value.getCode() + " — "
                        + value.getName() + " ("
                        + value.getType() + ")");
            }
        });

        parent.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(
                    StorageLocationDTO value,
                    boolean empty) {

                super.updateItem(value, empty);

                setText(empty || value == null
                        ? "Select parent location"
                        : value.getCode() + " — "
                        + value.getName());
            }
        });

        if (existing != null && existing.getParentId() != null) {
            parent.getItems().stream()
                    .filter(x -> x.getId().equals(
                            existing.getParentId()))
                    .findFirst()
                    .ifPresent(parent::setValue);
        }

        type.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    boolean warehouse =
                            "WAREHOUSE".equals(newValue);

                    parent.setDisable(warehouse);

                    if (warehouse) {
                        parent.setValue(null);
                    }
                });

        parent.setDisable(
                "WAREHOUSE".equals(type.getValue()));

        TextArea description = new TextArea(
                existing == null
                        ? ""
                        : existing.getDescription());

        description.setPromptText(
                "Optional location description");

        description.setPrefRowCount(3);
        description.setWrapText(true);

        Label validationMessage = new Label();
        validationMessage.setWrapText(true);
        validationMessage.setStyle(
                "-fx-text-fill: #dc4545; -fx-font-size: 12px;");

        form.add(new Label("Location Code *"), 0, 0);
        form.add(code, 1, 0);

        form.add(new Label("Location Name *"), 0, 1);
        form.add(name, 1, 1);

        form.add(new Label("Location Type *"), 0, 2);
        form.add(type, 1, 2);

        form.add(new Label("Parent Location"), 0, 3);
        form.add(parent, 1, 3);

        form.add(new Label("Description"), 0, 4);
        form.add(description, 1, 4);

        form.add(validationMessage, 0, 5, 2, 1);

        GridPane.setHgrow(code,
                javafx.scene.layout.Priority.ALWAYS);

        GridPane.setHgrow(name,
                javafx.scene.layout.Priority.ALWAYS);

        GridPane.setHgrow(type,
                javafx.scene.layout.Priority.ALWAYS);

        GridPane.setHgrow(parent,
                javafx.scene.layout.Priority.ALWAYS);

        GridPane.setHgrow(description,
                javafx.scene.layout.Priority.ALWAYS);

        dialog.getDialogPane().setContent(form);

        Button saveButton =
                (Button) dialog.getDialogPane().lookupButton(save);

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION, event -> {

                    if (code.getText().isBlank()) {
                        validationMessage.setText(
                                "Location code is required.");
                        event.consume();
                        return;
                    }

                    if (name.getText().isBlank()) {
                        validationMessage.setText(
                                "Location name is required.");
                        event.consume();
                        return;
                    }

                    if (type.getValue() == null) {
                        validationMessage.setText(
                                "Please select a location type.");
                        event.consume();
                        return;
                    }

                    if (!"WAREHOUSE".equals(type.getValue())
                            && parent.getValue() == null) {
                        validationMessage.setText(
                                type.getValue()
                                        + " requires a parent location.");
                        event.consume();
                    }
                });

        dialog.setResultConverter(button -> {
            if (button != save) {
                return null;
            }

            return StorageLocationDTO.builder()
                    .code(code.getText().trim())
                    .name(name.getText().trim())
                    .type(type.getValue())
                    .parentId(
                            parent.getValue() == null
                                    ? null
                                    : parent.getValue().getId())
                    .description(
                            description.getText().trim())
                    .active(true)
                    .build();
        });

        Optional<StorageLocationDTO> result =
                dialog.showAndWait();

        result.ifPresent(dto -> {
            statusLabel.setText(
                    existing == null
                            ? "Creating location..."
                            : "Updating location...");

            addButton.setDisable(true);
            editButton.setDisable(true);

            var request = existing == null
                    ? api.createStorageLocation(dto)
                    : api.updateStorageLocation(
                            existing.getId(), dto);

            request.thenAccept(saved ->
                    Platform.runLater(() -> {
                        statusLabel.setText(
                                existing == null
                                        ? "Location created successfully."
                                        : "Location updated successfully.");

                        addButton.setDisable(
                                !session.isManagerOrAbove());

                        load();
                    }))
                    .exceptionally(error -> {
                        Platform.runLater(() -> {
                            addButton.setDisable(
                                    !session.isManagerOrAbove());

                            editButton.setDisable(
                                    !session.isManagerOrAbove()
                                            || table.getSelectionModel()
                                            .getSelectedItem() == null);

                            fail(error);
                        });

                        return null;
                    });
        });
    }

    private void fail(Throwable error) {
        Throwable cause = error;

        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        String message = cause.getMessage() == null
                ? cause.getClass().getSimpleName()
                : cause.getMessage();

        statusLabel.setText(
                "Operation failed: " + message);
    }
}
