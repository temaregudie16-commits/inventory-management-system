package com.university.inventory.client;

import com.university.inventory.client.config.AppConfig;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.ThemeManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

public class InventoryApplication extends Application {

    private static final Logger log = LoggerFactory.getLogger(InventoryApplication.class);
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("Inventory Management System");
        Rectangle2D desktopBounds = Screen.getPrimary().getVisualBounds();
        primaryStage.setMinWidth(Math.min(800, desktopBounds.getWidth()));
        primaryStage.setMinHeight(Math.min(540, desktopBounds.getHeight()));

        // Application icon (optional)
        try (java.io.InputStream iconStream = getClass().getResourceAsStream("/com/university/inventory/client/images/icon.png")) {
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        } catch (Exception e) {
            log.debug("No application icon found", e);
        }

        // Show login screen first
        showLoginScreen();

        primaryStage.setOnCloseRequest(event -> {
            log.info("Application closing");
            SessionManager.getInstance().clear();
            Platform.exit();
        });

        primaryStage.show();
    }

    public static void showLoginScreen() throws IOException {
        FXMLLoader loader = new FXMLLoader(InventoryApplication.class.getResource("/com/university/inventory/client/fxml/login.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Objects.requireNonNull(InventoryApplication.class.getResource("/com/university/inventory/client/css/app.css")).toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.setMaximized(false);
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        primaryStage.setWidth(Math.min(1100, bounds.getWidth() * 0.92));
        primaryStage.setHeight(Math.min(760, bounds.getHeight() * 0.90));
        primaryStage.centerOnScreen();
    }

    public static void showMainScreen() throws IOException {
        FXMLLoader loader = new FXMLLoader(InventoryApplication.class.getResource("/com/university/inventory/client/fxml/main.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Objects.requireNonNull(InventoryApplication.class.getResource("/com/university/inventory/client/css/app.css")).toExternalForm());
        primaryStage.setScene(scene);
        // Keep the application within the usable desktop area instead of sizing
        // the window from the dashboard's preferred content dimensions.
        primaryStage.setMaximized(true);
        ThemeManager.apply(scene.getRoot(), ThemeManager.getCurrentTheme());
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        // Initialize logging
        System.setProperty("logback.configurationFile", "logback.xml");

        launch(args);
    }
}
