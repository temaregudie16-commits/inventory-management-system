package com.university.inventory.client.controller;

import com.university.inventory.client.InventoryApplication;
import com.university.inventory.client.service.ApiService;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.client.util.UiIconFactory;
import com.university.inventory.client.util.ProfileImageStore;
import com.university.inventory.shared.dto.UserDTO;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MainController {

    private static final Logger log = LoggerFactory.getLogger(MainController.class);
    private static MainController instance;

    // Toolbar
    @FXML private Button refreshButton;
    @FXML private Label userLabel;
    @FXML private ImageView userAvatarImage;
    @FXML private Label userAvatarPlaceholder;
    @FXML private ImageView universityLogoImage;
    @FXML private Button logoutButton;
    @FXML private Label pageTitle;
    @FXML private TextField globalSearchField;
    @FXML private Label globalSearchIcon;
    @FXML private Button notificationButton;
    @FXML private Label notificationIcon;
    @FXML private Label notificationCount;
    @FXML private Label navAlertCount;
    @FXML private Label adminSectionTitle;
    @FXML private Label topUserName;
    @FXML private Label topUserRole;

    // Navigation
    @FXML private VBox navDashboard;
    @FXML private VBox navItems;
    @FXML private VBox navCategories;
    @FXML private VBox navLocations;
    @FXML private VBox navTransactions;
    @FXML private VBox navStockIn;
    @FXML private VBox navStockOut;
    @FXML private VBox navLowStock;
    @FXML private VBox navUsers;
    @FXML private VBox navReports;
    @FXML private VBox navProfile;
    @FXML private VBox navSettings;
    @FXML private Label profileNavLabel;
    @FXML private Label versionLabel;

    // Content
    @FXML private StackPane contentArea;

    // Status bar
    @FXML private Label statusLabel;

    private final ApiService apiService = ApiService.getInstance();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final Map<String, Parent> viewCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();

    // Track current active nav item
    private VBox currentActiveNav;
    private String currentViewName;
    private final ContextMenu notificationMenu = new ContextMenu();
    private List<com.university.inventory.shared.dto.ItemDTO> currentStockAlerts = java.util.List.of();
    private boolean notificationRequestInFlight;
    private boolean notificationsLoaded;

    @FXML
    public void initialize() {
        instance = this;
        setupUserInfo();
        loadUniversityLogo();
        setupHeaderIcons();
        setupNavigation();
        setupVersion();
        refreshNotificationCount();
        navigateToDashboard();
    }

    private void loadUniversityLogo() {
        var logo = getClass().getResource("/com/university/inventory/client/images/inu-portal-logo.png");
        if (logo != null) universityLogoImage.setImage(new Image(logo.toExternalForm(), 31, 31, true, true));
    }

    private void setupUserInfo() {
        UserDTO user = sessionManager.getCurrentUser();
        if (user != null) {
            String displayName = user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getUsername();
            String roleName = user.getRole() == null ? "User" : user.getRole().getDisplayName();
            userLabel.setText(displayName + "\n" + roleName);
            topUserName.setText(displayName);
            topUserRole.setText(roleName);
            profileNavLabel.setText(sessionManager.isAdmin() ? "Administrator Profile" : "My Profile");
            updateUserAvatar(user);
        }

        // Show/hide admin-only navigation
        navUsers.setVisible(sessionManager.isAdmin());
        navUsers.setManaged(sessionManager.isAdmin());
        boolean canViewReports = sessionManager.isManagerOrAbove();
        navReports.setVisible(canViewReports);
        navReports.setManaged(canViewReports);
        boolean showAdministration = sessionManager.isAdmin() || canViewReports;
        adminSectionTitle.setVisible(showAdministration);
        adminSectionTitle.setManaged(showAdministration);
    }

    private void setupNavigation() {
        // Set up click handlers for all nav items
        setupNavItem(navDashboard, "Dashboard");
        setupNavItem(navItems, "Items");
        setupNavItem(navCategories, "Categories");
        setupNavItem(navLocations, "Storage Locations");
        setupNavItem(navTransactions, "Transactions");
        setupNavItem(navStockIn, "Stock In");
        setupNavItem(navStockOut, "Stock Out");
        setupNavItem(navLowStock, "Low Stock");
        setupNavItem(navUsers, "Users");
        setupNavItem(navSettings, "Settings");
        setupNavItem(navProfile, "My Profile");
        navReports.setOnMouseClicked(e -> handleReports());
        navReports.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER || e.getCode() == javafx.scene.input.KeyCode.SPACE) {
                handleReports();
            }
        });
        navReports.setFocusTraversable(true);
        setNavigationIcon(navDashboard, "dashboard");
        setNavigationIcon(navItems, "items");
        setNavigationIcon(navCategories, "categories");
        setNavigationIcon(navLocations, "warehouse");
        setNavigationIcon(navTransactions, "transactions");
        setNavigationIcon(navStockIn, "stock-in");
        setNavigationIcon(navStockOut, "stock-out");
        setNavigationIcon(navLowStock, "alerts");
        setNavigationIcon(navUsers, "users");
        setNavigationIcon(navReports, "reports");
        setNavigationIcon(navProfile, "users");
        setNavigationIcon(navSettings, "settings");
    }

    private void setupHeaderIcons() {
        globalSearchIcon.setGraphic(UiIconFactory.create("search", "header-vector-icon"));
        notificationIcon.setGraphic(UiIconFactory.create("bell", "header-vector-icon"));
        refreshButton.setGraphic(UiIconFactory.create("refresh", "toolbar-vector-icon"));
        notificationCount.setVisible(false);
        notificationCount.setManaged(false);
        navAlertCount.setVisible(false);
        navAlertCount.setManaged(false);
        notificationButton.setTooltip(new Tooltip("View live low-stock and out-of-stock alerts"));
    }

    private void setNavigationIcon(VBox item, String iconName) {
        if (item.getChildren().isEmpty() || !(item.getChildren().getFirst() instanceof HBox row) || row.getChildren().isEmpty()) return;
        row.getChildren().set(0, UiIconFactory.create(iconName, "nav-icon"));
    }

    private void setupNavItem(VBox navItem, String viewName) {
        navItem.setOnMouseClicked(e -> navigateTo(viewName));
        navItem.setOnKeyPressed(e -> {
            if (e.getCode().toString().equals("ENTER") || e.getCode().toString().equals("SPACE")) {
                navigateTo(viewName);
            }
        });
        navItem.setFocusTraversable(true);
    }

    private void setupVersion() {
        versionLabel.setText("v1.0.0-SNAPSHOT");
    }

    public static MainController getInstance() {
        return instance;
    }

    public void refreshSignedInUserDisplay() {
        UserDTO user = sessionManager.getCurrentUser();
        if (user == null) return;
        String displayName = user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getUsername();
        String roleName = user.getRole() == null ? "User" : user.getRole().getDisplayName();
        userLabel.setText(displayName + "\n" + roleName);
        topUserName.setText(displayName);
        topUserRole.setText(roleName);
        profileNavLabel.setText(sessionManager.isAdmin() ? "Administrator Profile" : "My Profile");
        updateUserAvatar(user);
    }

    private void updateUserAvatar(UserDTO user) {
        if (userAvatarImage == null || userAvatarPlaceholder == null) return;
        userAvatarImage.setClip(new Circle(16, 16, 16));
        String source = user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername() : user.getFullName();
        userAvatarPlaceholder.setText(source == null || source.isBlank() ? "U"
                : source.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT));
        ProfileImageStore.find(user.getId()).ifPresentOrElse(path -> {
            userAvatarImage.setImage(new Image(path.toUri().toString(), 32, 32, true, true));
            userAvatarPlaceholder.setVisible(false);
        }, () -> {
            userAvatarImage.setImage(null);
            userAvatarPlaceholder.setVisible(true);
        });
    }

    private void navigateTo(String viewName) {
        // Update active nav item
        VBox navItem = getNavItemForView(viewName);
        if (navItem != null) {
            setActiveNav(navItem);
        }

        // Load view
        loadView(viewName);
    }

    private VBox getNavItemForView(String viewName) {
        return switch (viewName) {
            case "Dashboard" -> navDashboard;
            case "Items" -> navItems;
            case "Categories" -> navCategories;
            case "Storage Locations" -> navLocations;
            case "Transactions" -> navTransactions;
            case "Stock In" -> navStockIn;
            case "Stock Out" -> navStockOut;
            case "Low Stock" -> navLowStock;
            case "Users" -> navUsers;
            case "Settings" -> navSettings;
            case "Reports" -> navReports;
            case "My Profile" -> navProfile;
            default -> null;
        };
    }

    private void setActiveNav(VBox navItem) {
        if (currentActiveNav != null) {
            currentActiveNav.getStyleClass().remove("active");
        }
        navItem.getStyleClass().add("active");
        currentActiveNav = navItem;
    }

    private void loadView(String viewName) {
        try {
            Parent view = viewCache.computeIfAbsent(viewName, this::createView);
            if ("Transactions".equals(viewName) || "Stock In".equals(viewName) || "Stock Out".equals(viewName)) {
                viewCache.putIfAbsent("Transactions", view);
                viewCache.putIfAbsent("Stock In", view);
                viewCache.putIfAbsent("Stock Out", view);
            }
            contentArea.getChildren().setAll(view);
            currentViewName = viewName;
            pageTitle.setText("My Profile".equals(viewName)
                    ? (sessionManager.isAdmin() ? "Administrator Profile" : "My Profile")
                    : "Dashboard".equals(viewName) && sessionManager.getCurrentUser() != null
                    && sessionManager.getCurrentUser().getRole() != null
                    && sessionManager.isManagerOrAbove()
                    ? sessionManager.getCurrentUser().getRole().getDisplayName() + " Dashboard"
                    : viewName.equals("Low Stock") ? "Low Stock Alerts" : viewName);
            Object transactionController = controllerCache.get("Transactions");
            if (transactionController instanceof TransactionsController transactionsController) {
                transactionsController.setMovementMode("Stock In".equals(viewName) || "Stock Out".equals(viewName) ? viewName : "Transactions");
            }
            statusLabel.setText(viewName + " loaded");
        } catch (Exception e) {
            log.error("Failed to load view: " + viewName, e);
            showError("Failed to load " + viewName + ": " + e.getMessage());
        }
    }

    private Parent createView(String viewName) {
        try {
            if ("Stock In".equals(viewName) || "Stock Out".equals(viewName)) {
                Parent transactionsView = viewCache.get("Transactions");
                if (transactionsView != null) return transactionsView;
            }
            String screen = viewName.equals("Stock In") || viewName.equals("Stock Out") ? "transactions"
                    : viewName.equals("My Profile") ? "settings"
                    : viewName.equals("Storage Locations") ? "locations" : viewName.toLowerCase().replace(" ", "");
            String fxmlPath = "/com/university/inventory/client/fxml/" + screen + ".fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            controllerCache.put(viewName, loader.getController());
            if (viewName.equals("Stock In") || viewName.equals("Stock Out")) controllerCache.put("Transactions", loader.getController());
            return view;
        } catch (IOException e) {
            log.error("No screen exists for navigation destination {}", viewName, e);
            throw new IllegalStateException("The " + viewName + " screen is unavailable.", e);
        }
    }

    // Navigation handlers
    @FXML public void navigateToDashboard() { navigateTo("Dashboard"); }
    @FXML public void navigateToItems() { navigateTo("Items"); }
    @FXML public void navigateToCategories() { navigateTo("Categories"); }
    @FXML public void navigateToLocations() { navigateTo("Storage Locations"); }
    @FXML public void navigateToTransactions() { navigateTo("Transactions"); }
    @FXML public void navigateToStockIn() { navigateTo("Stock In"); }
    @FXML public void navigateToStockOut() { navigateTo("Stock Out"); }
    @FXML public void navigateToLowStock() { navigateTo("Low Stock"); }
    @FXML public void navigateToUsers() { navigateTo("Users"); }
    @FXML public void navigateToSettings() { navigateTo("Settings"); }
    @FXML public void navigateToReports() {
        if (sessionManager.isManagerOrAbove()) navigateTo("Reports");
    }
    @FXML public void navigateToProfile() { navigateTo("My Profile"); }

    @FXML public void handleGlobalSearch() {
        String query = globalSearchField.getText() == null ? "" : globalSearchField.getText().trim();
        if (query.isEmpty()) { globalSearchField.requestFocus(); return; }
        navigateTo("Items");
        Object controller = controllerCache.get("Items");
        if (controller instanceof ItemsController itemsController) itemsController.searchText(query);
    }

    @FXML public void handleNotifications() {
        rebuildNotificationMenu("Loading live stock alerts...");
        if (!notificationMenu.isShowing()) {
            notificationMenu.show(notificationButton, javafx.geometry.Side.BOTTOM, 0, 4);
        }
        if (!notificationRequestInFlight && !notificationsLoaded) refreshNotificationCount();
    }

    private void refreshNotificationCount() {
        if (notificationRequestInFlight) return;
        notificationRequestInFlight = true;
        apiService.getLowStockItems().thenCombine(apiService.getOutOfStockItems(), (low, out) -> {
            Map<java.util.UUID, com.university.inventory.shared.dto.ItemDTO> alertItems = new java.util.LinkedHashMap<>();
            if (out != null) out.forEach(item -> alertItems.put(item.getId(), item));
            if (low != null) low.forEach(item -> alertItems.put(item.getId(), item));
            return new java.util.ArrayList<>(alertItems.values());
        }).thenAccept(items -> Platform.runLater(() -> {
            notificationRequestInFlight = false;
            notificationsLoaded = true;
            currentStockAlerts = List.copyOf(items);
            int count = currentStockAlerts.size();
            String badge = count > 99 ? "99+" : Integer.toString(count);
            notificationCount.setText(badge);
            navAlertCount.setText(badge);
            boolean show = count > 0;
            notificationCount.setVisible(show);
            notificationCount.setManaged(show);
            navAlertCount.setVisible(show);
            navAlertCount.setManaged(show);
            rebuildNotificationMenu(count == 0 ? "No active stock alerts." : "Live stock alerts");
        })).exceptionally(error -> {
            Platform.runLater(() -> {
                notificationRequestInFlight = false;
                notificationsLoaded = false;
                currentStockAlerts = List.of();
                log.warn("Unable to update stock alert count", error);
                notificationCount.setVisible(false);
                notificationCount.setManaged(false);
                navAlertCount.setVisible(false);
                navAlertCount.setManaged(false);
                rebuildNotificationMenu("Stock alerts could not be loaded. Check the connection and try again.");
            });
            return null;
        });
    }

    private void rebuildNotificationMenu(String heading) {
        notificationMenu.getItems().clear();
        MenuItem title = new MenuItem(heading);
        title.setDisable(true);
        notificationMenu.getItems().add(title);
        if (currentStockAlerts.isEmpty()) {
            MenuItem empty = new MenuItem(heading.startsWith("Stock alerts could not")
                    ? "Retry stock alerts" : "No stock items to review");
            if (heading.startsWith("Stock alerts could not")) {
                empty.setDisable(false);
                empty.setOnAction(event -> refreshNotificationCount());
            } else {
                empty.setDisable(true);
            }
            notificationMenu.getItems().add(empty);
        } else {
            currentStockAlerts.stream().limit(8).forEach(item -> {
                boolean out = item.getQuantity() == null || item.getQuantity() <= 0;
                String state = out ? "OUT OF STOCK" : "LOW STOCK";
                String name = item.getName() == null ? "Unnamed item" : item.getName();
                MenuItem alert = new MenuItem(state + "  ·  " + name + "  ·  Qty " + (item.getQuantity() == null ? "—" : item.getQuantity()));
                alert.setOnAction(event -> navigateToLowStock());
                notificationMenu.getItems().add(alert);
            });
            if (currentStockAlerts.size() > 8) {
                MenuItem more = new MenuItem("View " + (currentStockAlerts.size() - 8) + " more alerts");
                more.setDisable(true);
                notificationMenu.getItems().add(more);
            }
        }
        notificationMenu.getItems().add(new javafx.scene.control.SeparatorMenuItem());
        MenuItem viewAll = new MenuItem("Open stock alerts");
        viewAll.setOnAction(event -> navigateToLowStock());
        notificationMenu.getItems().add(viewAll);
    }

    // Toolbar actions
    @FXML
    public void handleRefresh() {
        Object controller = controllerCache.get(currentViewName);
        if (controller instanceof DashboardController c) c.handleRefresh();
        else if (controller instanceof ItemsController c) c.handleSearch();
        else if (controller instanceof CategoriesController c) c.handleRefresh();
        else if (controller instanceof TransactionsController c) c.handleRefresh();
        else if (controller instanceof LowStockController c) c.handleRefresh();
        else if (controller instanceof UsersController c) c.handleRefresh();
        else if (controller instanceof ReportsController c) c.handleRefresh();
        else { statusLabel.setText("This screen has no live data to refresh."); return; }
        statusLabel.setText("Refresh requested for " + currentViewName + ".");
        refreshNotificationCount();
    }

    @FXML
    public void handleReports() {
        navigateToReports();
    }

    @FXML
    public void handleSettings() {
        navigateTo("Settings");
    }

    @FXML
    public void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Logout");
        confirm.setHeaderText("Are you sure you want to logout?");
        confirm.setContentText("You will be redirected to the login screen.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                sessionManager.clear();
                InventoryApplication.showLoginScreen();
            } catch (Exception e) {
                log.error("Logout failed", e);
                showError("Logout failed: " + e.getMessage());
            }
        }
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

}
