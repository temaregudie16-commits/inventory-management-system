package com.university.inventory.client.controller;
import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.UiIconFactory;
import com.university.inventory.shared.dto.UserDTO;
import com.university.inventory.shared.enumtype.UserRole;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class UsersController {

    private static final Logger log = LoggerFactory.getLogger(UsersController.class);

    @FXML private TableView<UserDTO> usersTable;
    @FXML private TextField searchField;
    @FXML private Label statusLabel;
    @FXML private TableColumn<UserDTO, String> colUsername;
    @FXML private TableColumn<UserDTO, String> colFullName;
    @FXML private TableColumn<UserDTO, String> colEmail;
    @FXML private TableColumn<UserDTO, String> colRole;
    @FXML private TableColumn<UserDTO, Boolean> colActive;
    @FXML private TableColumn<UserDTO, Void> colActions;
    @FXML private Button addUserButton;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ObservableList<UserDTO> users = FXCollections.observableArrayList();
    private List<UserDTO> allUsers = List.of();

    @FXML
    public void initialize() {
        setupTable();
        boolean canManage = sessionManager.isAdmin();
        addUserButton.setVisible(canManage);
        addUserButton.setManaged(canManage);
        load();
    }

    private void setupTable() {
        usersTable.setItems(users);
        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        usersTable.setPlaceholder(new Label("Loading users..."));
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        colFullName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole() != null ? c.getValue().getRole().name() : ""));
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
            private final Button remove = new Button("Delete");
            private final javafx.scene.layout.HBox actions = new javafx.scene.layout.HBox(8, edit, remove);
            {
                edit.getStyleClass().addAll("secondary-button", "table-action-button");
                remove.getStyleClass().addAll("danger-button", "table-action-button");
                edit.setOnAction(event -> {
                    UserDTO selected = getTableRow().getItem();
                    if (selected != null) showUserDialog(selected);
                });
                remove.setOnAction(event -> {
                    UserDTO selected = getTableRow().getItem();
                    if (selected != null) deleteUser(selected);
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null ? null : actions);
            }
        });
    }

    @FXML
    public void handleRefresh() {
        load();
    }

    @FXML public void handleSearch() { applySearch(); }

    @FXML public void handleAddUser() { if (sessionManager.isAdmin()) showUserDialog(null); }

    private void applySearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(java.util.Locale.ROOT);
        users.setAll(allUsers.stream().filter(user -> ((safe(user.getUsername()) + " " + safe(user.getFullName()) + " " +
                safe(user.getEmail()) + " " + (user.getRole() == null ? "" : user.getRole().getDisplayName()))
                .toLowerCase(java.util.Locale.ROOT)).contains(query)).toList());
        usersTable.setPlaceholder(new Label(users.isEmpty() ? "No users match your search." : "No active users found."));
    }

    private void load() {
        statusLabel.setText("Loading users...");
        apiService.getAllActiveUsers().thenAccept(list -> Platform.runLater(() -> {
            allUsers = List.copyOf(list != null ? list : List.of());
            applySearch();
            statusLabel.setText(allUsers.isEmpty() ? "No active users are available." : allUsers.size() + " active users.");
        })).exceptionally(ex -> {
            log.error("Failed to load users", ex);
            Platform.runLater(() -> {
                usersTable.setPlaceholder(new Label("Could not load users. Check the connection and retry."));
                statusLabel.setText("Users could not be loaded: " + ex.getMessage());
            });
            return null;
        });
    }

    private void showUserDialog(UserDTO existing) {
        Dialog<UserDTO> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Create user account" : "Edit user account");
        dialog.setHeaderText(existing == null ? "Add a user to the inventory system" : "Update account details and access role");
        ButtonType save = new ButtonType(existing == null ? "Create user" : "Save changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/com/university/inventory/client/css/app.css").toExternalForm());

        TextField username = new TextField(existing == null ? "" : safe(existing.getUsername()));
        TextField fullName = new TextField(existing == null ? "" : safe(existing.getFullName()));
        TextField email = new TextField(existing == null ? "" : safe(existing.getEmail()));
        ComboBox<UserRole> role = new ComboBox<>(FXCollections.observableArrayList(UserRole.values()));
        role.setMaxWidth(Double.MAX_VALUE);
        role.setValue(existing == null || existing.getRole() == null ? UserRole.VIEWER : existing.getRole());
        CheckBox active = new CheckBox("Account active");
        active.setSelected(existing == null || Boolean.TRUE.equals(existing.getIsActive()));
        PasswordInput password = new PasswordInput("At least 8 characters");
        PasswordInput confirmPassword = new PasswordInput("Retype the temporary password");

        GridPane form = new GridPane();
        form.setHgap(14); form.setVgap(12); form.setPadding(new javafx.geometry.Insets(18));
        form.addRow(0, new Label("Username"), username);
        form.addRow(1, new Label("Full name"), fullName);
        form.addRow(2, new Label("Email"), email);
        form.addRow(3, new Label("Role"), role);
        if (existing == null) {
            form.addRow(4, new Label("Temporary password"), password.container);
            form.addRow(5, new Label("Retype password"), confirmPassword.container);
        }
        form.add(active, 1, existing == null ? 6 : 4);
        GridPane.setHgrow(username, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(fullName, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(email, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(role, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(password.container, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(confirmPassword.container, javafx.scene.layout.Priority.ALWAYS);
        dialog.getDialogPane().setContent(form);
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String problem = validate(username.getText(), email.getText(), password.getText(), confirmPassword.getText(), existing == null);
            if (problem != null) { statusLabel.setText(problem); event.consume(); }
        });
        dialog.setResultConverter(button -> {
            if (button != save) return null;
            UserDTO dto = existing == null ? new UserDTO() : existing;
            dto.setUsername(username.getText().trim());
            dto.setFullName(fullName.getText().trim());
            dto.setEmail(email.getText().trim());
            dto.setRole(role.getValue());
            dto.setIsActive(active.isSelected());
            if (existing == null) dto.setPassword(password.getText());
            return dto;
        });
        dialog.showAndWait().ifPresent(dto -> {
            (existing == null ? apiService.createUser(dto) : apiService.updateUser(existing.getId(), dto))
                    .thenAccept(saved -> Platform.runLater(() -> {
                        statusLabel.setText(existing == null ? "User account created." : "User account updated.");
                        load();
                    })).exceptionally(error -> {
                        log.error("Could not save user", error);
                        Platform.runLater(() -> statusLabel.setText("User could not be saved: " + describe(error)));
                        return null;
                    });
        });
    }

    private String validate(String username, String email, String password, String confirmation, boolean creating) {
        if (username == null || username.trim().length() < 3 || username.trim().length() > 50) return "Username must be between 3 and 50 characters.";
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) return "Enter a valid email address.";
        if (creating && (password == null || password.length() < 8)) return "Temporary password must be at least 8 characters.";
        if (creating && !password.equals(confirmation)) return "Password and retype password do not match.";
        return null;
    }

    private static final class PasswordInput {
        private final PasswordField hidden = new PasswordField();
        private final TextField visible = new TextField();
        private final StackPane field = new StackPane(hidden, visible);
        private final Button toggle = new Button();
        private final HBox container;

        private PasswordInput(String prompt) {
            hidden.setPromptText(prompt);
            visible.setPromptText(prompt);
            hidden.textProperty().bindBidirectional(visible.textProperty());
            visible.setVisible(false);
            visible.setManaged(false);
            hidden.getStyleClass().add("user-password-field");
            visible.getStyleClass().add("user-password-field");
            toggle.getStyleClass().add("password-toggle-button");
            toggle.setGraphic(UiIconFactory.create("eye", "password-toggle-icon"));
            toggle.setAccessibleText("Show password");
            toggle.setTooltip(new Tooltip("Show password"));
            toggle.setOnAction(event -> {
                boolean show = !visible.isVisible();
                hidden.setVisible(!show); hidden.setManaged(!show);
                visible.setVisible(show); visible.setManaged(show);
                toggle.setGraphic(UiIconFactory.create(show ? "eye-off" : "eye", "password-toggle-icon"));
                toggle.setAccessibleText(show ? "Hide password" : "Show password");
                toggle.setTooltip(new Tooltip(show ? "Hide password" : "Show password"));
            });
            container = new HBox(field, toggle);
            container.getStyleClass().add("password-input-container");
            HBox.setHgrow(field, javafx.scene.layout.Priority.ALWAYS);
        }

        private String getText() { return hidden.getText(); }
    }

    private void deleteUser(UserDTO user) {
        if (user.getId() == null || (sessionManager.getCurrentUser() != null && user.getId().equals(sessionManager.getCurrentUser().getId()))) {
            statusLabel.setText("You cannot delete your own signed-in account here.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete user");
        confirm.setHeaderText("Permanently delete " + safe(user.getUsername()) + "?");
        confirm.setContentText("This uses the existing administrator-only delete operation. Historical records may prevent deletion.");
        confirm.showAndWait().filter(ButtonType.OK::equals).ifPresent(button -> apiService.deleteUser(user.getId())
                .thenRun(() -> Platform.runLater(() -> { statusLabel.setText("User deleted."); load(); }))
                .exceptionally(error -> {
                    log.error("Could not delete user", error);
                    Platform.runLater(() -> statusLabel.setText("User could not be deleted: " + describe(error)));
                    return null;
                }));
    }

    private String describe(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private String safe(String value) { return value == null ? "" : value; }
}
