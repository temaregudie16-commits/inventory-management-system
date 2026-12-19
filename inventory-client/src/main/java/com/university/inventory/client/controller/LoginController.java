package com.university.inventory.client.controller;

import com.university.inventory.client.InventoryApplication;
import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.UiIconFactory;
import com.university.inventory.shared.dto.*;
import com.university.inventory.shared.exception.InventoryException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private ImageView universityLogoImage;
    @FXML private Button passwordVisibilityButton;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();

    @FXML
    public void initialize() {
        loadUniversityLogo();
        passwordField.textProperty().bindBidirectional(visiblePasswordField.textProperty());
        updatePasswordVisibilityIcon(false);
        // Set up enter key handling
        usernameField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                (passwordField.isVisible() ? passwordField : visiblePasswordField).requestFocus();
            }
        });

        passwordField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleLogin();
            }
        });
        visiblePasswordField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) handleLogin();
        });

        // Focus username field on load
        Platform.runLater(() -> usernameField.requestFocus());

        // Check for remembered credentials
        // (In a real app, you'd load from secure storage)
    }

    private void loadUniversityLogo() {
        var logo = InventoryApplication.class.getResource("/com/university/inventory/client/images/inu-portal-logo.png");
        if (logo != null) universityLogoImage.setImage(new Image(logo.toExternalForm(), 32, 32, true, true));
    }

    @FXML
    public void handleLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter both username and password");
            return;
        }

        setLoading(true);
        hideError();

        Task<LoginResponseDTO> loginTask = new Task<>() {
            @Override
            protected LoginResponseDTO call() throws Exception {
                return apiService.login(username, password).join();
            }
        };

        loginTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                setLoading(false);
                try {
                    showMainScreen();
                } catch (Exception ex) {
                    log.error("Failed to show main screen", ex);
                    showError("Login successful but failed to load main screen: " + ex.getMessage());
                }
            });
        });

        loginTask.setOnFailed(e -> {
            Platform.runLater(() -> {
                setLoading(false);
                Throwable exception = loginTask.getException();
                while (exception != null && exception.getCause() != null) exception = exception.getCause();
                if (exception instanceof InventoryException invEx) {
                    showError(invEx.getMessage());
                } else if (exception != null) {
                    log.error("Login failed", exception);
                    showError("Login failed: " + exception.getMessage());
                } else {
                    showError("Login failed. Please check your credentials and try again.");
                }
            });
        });

        new Thread(loginTask).start();
    }

    @FXML
    public void togglePasswordVisibility() {
        boolean show = !visiblePasswordField.isVisible();
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);
        visiblePasswordField.setVisible(show);
        visiblePasswordField.setManaged(show);
        updatePasswordVisibilityIcon(show);
        TextField activeField = show ? visiblePasswordField : passwordField;
        activeField.requestFocus();
        activeField.positionCaret(activeField.getText().length());
    }

    @FXML
    public void openDesignReference() {
        String url = "https://www.magnific.com/free-photo/male-entrepreneur-analyzing-stock-products-orders-doing-inventory-laptop-warehouse-young-man-using-logistics-financial-planning-send-merchandise-development-handheld-shot_43465074.htm#fromView=keyword&page=1&position=27&uuid=f98e4771-b149-4e3b-92e8-e4069783d2ba&track=ais_hybrid&query=Inventory+professional";
        try {
            if (!java.awt.Desktop.isDesktopSupported()) throw new IllegalStateException("A desktop browser is not available.");
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
        } catch (Exception ex) {
            log.warn("Could not open inventory design reference", ex);
            showError("Could not open the design reference. You can visit magnific.com in your browser.");
        }
    }

    private void updatePasswordVisibilityIcon(boolean visible) {
        passwordVisibilityButton.setGraphic(UiIconFactory.create(visible ? "eye-off" : "eye", "password-toggle-icon"));
        passwordVisibilityButton.setAccessibleText(visible ? "Hide password" : "Show password");
        passwordVisibilityButton.setTooltip(new Tooltip(visible ? "Hide password" : "Show password"));
    }

    private void showMainScreen() throws Exception {
        InventoryApplication.showMainScreen();
    }

    private void setLoading(boolean loading) {
        loginButton.setDisable(loading);
        usernameField.setDisable(loading);
        passwordField.setDisable(loading);
        visiblePasswordField.setDisable(loading);
        passwordVisibilityButton.setDisable(loading);

        if (loading) {
            loginButton.setText("Signing in...");
        } else {
            loginButton.setText("Sign In");
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);

        // Add shake animation to fields
        usernameField.getStyleClass().add("error");
        passwordField.getStyleClass().add("error");
        visiblePasswordField.getStyleClass().add("error");
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        usernameField.getStyleClass().remove("error");
        passwordField.getStyleClass().remove("error");
        visiblePasswordField.getStyleClass().remove("error");
    }
}
