package com.university.inventory.client.controller;

import com.university.inventory.client.config.AppConfig;
import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.UiIconFactory;
import com.university.inventory.client.util.ThemeManager;
import com.university.inventory.client.util.ProfileImageStore;
import com.university.inventory.shared.dto.UserDTO;
import javafx.fxml.FXML;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.io.File;

public class SettingsController {

    @FXML private Label userInfoLabel;
    @FXML private Label apiUrlLabel;
    @FXML private Label versionLabel;
    @FXML private TextField accountNameLabel;
    @FXML private TextField accountEmailLabel;
    @FXML private TextField phoneNumberField;
    @FXML private Label accountRoleLabel;
    @FXML private Button saveProfileButton;
    @FXML private Button browseProfilePhotoButton;
    @FXML private ImageView profileImageView;
    @FXML private Label profileImagePlaceholder;
    @FXML private Label passwordStatusLabel;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button changePasswordButton;
    @FXML private TextField visibleCurrentPasswordField, visibleNewPasswordField, visibleConfirmPasswordField;
    @FXML private Button currentPasswordVisibilityButton, newPasswordVisibilityButton, confirmPasswordVisibilityButton;
    @FXML private Label profileHeading, profileDescription;
    @FXML private VBox adminThemePanel;
    @FXML private ComboBox<ThemeManager.Theme> themeChoice;
    @FXML private Button applyThemeButton;

    private final SessionManager sessionManager = SessionManager.getInstance();
    private final ApiService apiService = ApiService.getInstance();
    private File selectedProfilePhoto;

    @FXML
    public void initialize() {
        profileImageView.setClip(new Circle(39, 39, 39));
        bindPassword(currentPasswordField, visibleCurrentPasswordField);
        bindPassword(newPasswordField, visibleNewPasswordField);
        bindPassword(confirmPasswordField, visibleConfirmPasswordField);
        setEye(currentPasswordVisibilityButton, false);
        setEye(newPasswordVisibilityButton, false);
        setEye(confirmPasswordVisibilityButton, false);
        UserDTO user = sessionManager.getCurrentUser();
        if (user != null) {
            String fullName = user.getFullName() == null || user.getFullName().isBlank() ? user.getUsername() : user.getFullName();
            userInfoLabel.setText("Signed in as " + fullName);
            accountNameLabel.setText(user.getFullName() == null ? "" : user.getFullName());
            accountEmailLabel.setText(user.getEmail() == null ? "" : user.getEmail());
            phoneNumberField.setText(user.getPhoneNumber() == null ? "" : user.getPhoneNumber());
            accountRoleLabel.setText(user.getRole() == null ? "User" : user.getRole().getDisplayName());
            ProfileImageStore.find(user.getId()).ifPresent(path -> showProfilePhoto(new Image(path.toUri().toString(), 78, 78, true, true)));
            profileHeading.setText(sessionManager.isAdmin() ? "Administrator profile & settings" : "My profile & settings");
            profileDescription.setText("Manage your " + (sessionManager.isAdmin() ? "administrator" : "user") + " account, security, and application preferences.");
        }
        boolean admin = sessionManager.isAdmin();
        adminThemePanel.setVisible(admin);
        adminThemePanel.setManaged(admin);
        if (admin) {
            themeChoice.getItems().setAll(ThemeManager.getThemes());
            themeChoice.setValue(ThemeManager.getCurrentTheme());
        }
        AppConfig config = new AppConfig();
        apiUrlLabel.setText("API URL: " + config.getApiBaseUrl());
        versionLabel.setText("Version: 1.0.0-SNAPSHOT");
    }

    @FXML
    public void handleBrowseProfilePhoto() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a profile photo");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Profile images (PNG, JPG, GIF)", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(profileImageView.getScene().getWindow());
        if (file == null) return;
        if (file.length() > 8L * 1024 * 1024) {
            userInfoLabel.setText("Choose a profile photo smaller than 8 MB.");
            return;
        }
        Image photo = new Image(file.toURI().toString(), 78, 78, true, true);
        if (photo.isError()) {
            userInfoLabel.setText("The selected file is not a supported image.");
            return;
        }
        selectedProfilePhoto = file;
        showProfilePhoto(photo);
        userInfoLabel.setText("Photo selected. Save your profile to keep this photo.");
    }

    private void showProfilePhoto(Image photo) {
        profileImageView.setImage(photo);
        profileImagePlaceholder.setVisible(photo == null);
    }

    @FXML
    public void handleApplyTheme() {
        if (!sessionManager.isAdmin()) return;
        ThemeManager.Theme selected = themeChoice.getValue();
        if (selected == null || themeChoice.getScene() == null) return;
        ThemeManager.apply(themeChoice.getScene().getRoot(), selected);
        userInfoLabel.setText("Saved " + selected.label() + " theme for this computer.");
    }

    @FXML
    public void handleSaveProfile() {
        UserDTO current = sessionManager.getCurrentUser();
        String fullName = accountNameLabel.getText() == null ? "" : accountNameLabel.getText().trim();
        String email = accountEmailLabel.getText() == null ? "" : accountEmailLabel.getText().trim();
        if (current == null || current.getId() == null) {
            userInfoLabel.setText("Your signed-in profile could not be identified.");
            return;
        }
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            userInfoLabel.setText("Enter a valid email address before saving.");
            return;
        }
        UserDTO update = new UserDTO();
        update.setId(current.getId());
        update.setUsername(current.getUsername());
        update.setFullName(fullName.isBlank() ? null : fullName);
        update.setEmail(email);
        update.setPhoneNumber(phoneNumberField.getText() == null || phoneNumberField.getText().isBlank()
                ? null : phoneNumberField.getText().trim());
        update.setRole(current.getRole());
        update.setIsActive(current.getIsActive());
        update.setIsLocked(current.getIsLocked());
        update.setFailedLoginAttempts(current.getFailedLoginAttempts());
        saveProfileButton.setDisable(true);
        userInfoLabel.setText("Saving profile…");
        apiService.updateUser(current.getId(), update).thenAccept(saved -> Platform.runLater(() -> {
            sessionManager.setCurrentUser(saved);
            accountNameLabel.setText(saved.getFullName() == null ? "" : saved.getFullName());
            accountEmailLabel.setText(saved.getEmail() == null ? "" : saved.getEmail());
            phoneNumberField.setText(saved.getPhoneNumber() == null ? "" : saved.getPhoneNumber());
            String status = "Profile changes saved.";
            if (selectedProfilePhoto != null) {
                try {
                    ProfileImageStore.save(saved.getId(), selectedProfilePhoto.toPath());
                    selectedProfilePhoto = null;
                } catch (Exception imageError) {
                    status = "Profile details saved, but the photo could not be saved: " + imageError.getMessage();
                }
            }
            userInfoLabel.setText(status);
            saveProfileButton.setDisable(false);
            MainController controller = MainController.getInstance();
            if (controller != null) controller.refreshSignedInUserDisplay();
        })).exceptionally(error -> {
            Throwable cause = error;
            while (cause.getCause() != null) cause = cause.getCause();
            String message = cause.getMessage() == null ? "Please try again." : cause.getMessage();
            Platform.runLater(() -> {
                userInfoLabel.setText("Profile could not be saved: " + message);
                saveProfileButton.setDisable(false);
            });
            return null;
        });
    }

    @FXML
    public void handleChangePassword() {
        String current = currentPasswordField.getText();
        String next = newPasswordField.getText();
        String confirm = confirmPasswordField.getText();
        UserDTO user = sessionManager.getCurrentUser();
        if (user == null || user.getId() == null) { setPasswordStatus("Your signed-in account could not be identified.", true); return; }
        if (current == null || current.isBlank()) { setPasswordStatus("Enter your current password.", true); return; }
        if (next == null || next.length() < 8) { setPasswordStatus("New password must be at least 8 characters.", true); return; }
        if (!next.equals(confirm)) { setPasswordStatus("The new password and confirmation do not match.", true); return; }
        changePasswordButton.setDisable(true);
        setPasswordInputsDisabled(true);
        setPasswordStatus("Updating password…", false);
        apiService.changePassword(user.getId(), current, next).thenRun(() -> Platform.runLater(() -> {
            currentPasswordField.clear(); newPasswordField.clear(); confirmPasswordField.clear();
            changePasswordButton.setDisable(false);
            setPasswordInputsDisabled(false);
            setPasswordStatus("Password updated successfully.", false);
        })).exceptionally(error -> {
            Throwable cause = error;
            while (cause.getCause() != null) cause = cause.getCause();
            String message = cause.getMessage() == null ? "Please try again." : cause.getMessage();
            Platform.runLater(() -> { changePasswordButton.setDisable(false); setPasswordInputsDisabled(false); setPasswordStatus("Password was not updated: " + message, true); });
            return null;
        });
    }

    @FXML private void toggleCurrentPasswordVisibility() { togglePassword(currentPasswordField, visibleCurrentPasswordField, currentPasswordVisibilityButton); }
    @FXML private void toggleNewPasswordVisibility() { togglePassword(newPasswordField, visibleNewPasswordField, newPasswordVisibilityButton); }
    @FXML private void toggleConfirmPasswordVisibility() { togglePassword(confirmPasswordField, visibleConfirmPasswordField, confirmPasswordVisibilityButton); }

    private void bindPassword(PasswordField hidden, TextField visible) {
        hidden.textProperty().bindBidirectional(visible.textProperty());
        visible.setVisible(false);
        visible.setManaged(false);
    }

    private void togglePassword(PasswordField hidden, TextField visible, Button button) {
        boolean show = !visible.isVisible();
        hidden.setVisible(!show); hidden.setManaged(!show);
        visible.setVisible(show); visible.setManaged(show);
        setEye(button, show);
        TextField focus = show ? visible : hidden;
        focus.requestFocus();
        focus.positionCaret(focus.getText().length());
    }

    private void setEye(Button button, boolean visible) {
        button.setGraphic(UiIconFactory.create(visible ? "eye-off" : "eye", "password-toggle-icon"));
        button.setAccessibleText(visible ? "Hide password" : "Show password");
        button.setTooltip(new Tooltip(visible ? "Hide password" : "Show password"));
    }

    private void setPasswordInputsDisabled(boolean disabled) {
        currentPasswordField.setDisable(disabled); visibleCurrentPasswordField.setDisable(disabled);
        newPasswordField.setDisable(disabled); visibleNewPasswordField.setDisable(disabled);
        confirmPasswordField.setDisable(disabled); visibleConfirmPasswordField.setDisable(disabled);
        currentPasswordVisibilityButton.setDisable(disabled); newPasswordVisibilityButton.setDisable(disabled);
        confirmPasswordVisibilityButton.setDisable(disabled);
    }

    private void setPasswordStatus(String message, boolean error) {
        passwordStatusLabel.setText(message);
        passwordStatusLabel.getStyleClass().removeAll("error-label", "success-message");
        if (error) passwordStatusLabel.getStyleClass().add("error-label");
        else if (!message.isBlank()) passwordStatusLabel.getStyleClass().add("success-message");
    }
}
