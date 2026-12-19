package com.university.inventory.servlet.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@WebServlet("/api/items/*")
public class InventoryServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(InventoryServlet.class);
    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    // In-memory storage for demo
    private final Map<String, Item> items = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(0);

    @Override
    public void init() throws ServletException {
        super.init();
        initializeSampleData();
        log.info("InventoryServlet initialized with {} sample items", items.size());
    }

    private void initializeSampleData() {
        createItem("SVLET-001", "Servlet Demo Laptop", new BigDecimal("1199.99"), 25, 5, "Warehouse A", "TechCorp");
        createItem("SVLET-002", "Servlet Demo Keyboard", new BigDecimal("79.99"), 100, 20, "Warehouse B", "InputDevices Inc");
        createItem("SVLET-003", "Servlet Demo Monitor", new BigDecimal("299.99"), 8, 10, "Warehouse A", "DisplayCo");
    }

    private Item createItem(String code, String name, BigDecimal price, int qty, int reorder, String location, String supplier) {
        String id = "ITEM-" + idCounter.incrementAndGet();
        Item item = new Item(id, code, name, price, qty, reorder, location, supplier);
        items.put(id, item);
        return item;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try (PrintWriter out = resp.getWriter()) {
            if (pathInfo == null || pathInfo.equals("/")) {
                // GET /api/items - List all items
                handleListItems(req, resp, out);
            } else if (pathInfo.matches("/[^/]+")) {
                // GET /api/items/{id} - Get single item
                String id = pathInfo.substring(1);
                handleGetItem(id, resp, out);
            } else if (pathInfo.equals("/low-stock")) {
                // GET /api/items/low-stock - Get low stock items
                handleLowStockItems(resp, out);
            } else if (pathInfo.equals("/stats")) {
                // GET /api/items/stats - Get statistics
                handleStats(resp, out);
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                out.print(mapper.writeValueAsString(Map.of("error", "Not found")));
            }
        } catch (Exception e) {
            log.error("Error handling GET request", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print(mapper.writeValueAsString(Map.of("error", e.getMessage())));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try (PrintWriter out = resp.getWriter()) {
            if (pathInfo == null || pathInfo.equals("/")) {
                // POST /api/items - Create new item
                handleCreateItem(req, resp, out);
            } else if (pathInfo.equals("/import")) {
                // POST /api/items/import - Import items (simulated)
                handleImportItems(req, resp, out);
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                out.print(mapper.writeValueAsString(Map.of("error", "Not found")));
            }
        } catch (Exception e) {
            log.error("Error handling POST request", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print(mapper.writeValueAsString(Map.of("error", e.getMessage())));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try (PrintWriter out = resp.getWriter()) {
            if (pathInfo != null && pathInfo.matches("/[^/]+")) {
                // PUT /api/items/{id} - Update item
                String id = pathInfo.substring(1);
                handleUpdateItem(id, req, resp, out);
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print(mapper.writeValueAsString(Map.of("error", "Item ID required")));
            }
        } catch (Exception e) {
            log.error("Error handling PUT request", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print(mapper.writeValueAsString(Map.of("error", e.getMessage())));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try (PrintWriter out = resp.getWriter()) {
            if (pathInfo != null && pathInfo.matches("/[^/]+")) {
                // DELETE /api/items/{id} - Delete item
                String id = pathInfo.substring(1);
                handleDeleteItem(id, resp, out);
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print(mapper.writeValueAsString(Map.of("error", "Item ID required")));
            }
        } catch (Exception e) {
            log.error("Error handling DELETE request", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print(mapper.writeValueAsString(Map.of("error", e.getMessage())));
        }
    }

    private void handleListItems(HttpServletRequest req, HttpServletResponse resp, PrintWriter out) throws IOException {
        String search = req.getParameter("search");
        String status = req.getParameter("status");
        int limit = parseInt(req.getParameter("limit"), 50);
        int offset = parseInt(req.getParameter("offset"), 0);

        List<Item> result = items.values().stream()
            .filter(item -> search == null || search.isEmpty() ||
                item.getCode().toLowerCase().contains(search.toLowerCase()) ||
                item.getName().toLowerCase().contains(search.toLowerCase()))
            .filter(item -> status == null || status.isEmpty() || item.getStatus().equalsIgnoreCase(status))
            .skip(offset)
            .limit(limit)
            .toList();

        Map<String, Object> response = new HashMap<>();
        response.put("items", result);
        response.put("total", items.size());
        response.put("limit", limit);
        response.put("offset", offset);
        response.put("timestamp", LocalDateTime.now());

        out.print(mapper.writeValueAsString(response));
    }

    private void handleGetItem(String id, HttpServletResponse resp, PrintWriter out) throws IOException {
        Item item = items.get(id);
        if (item != null) {
            out.print(mapper.writeValueAsString(item));
        } else {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print(mapper.writeValueAsString(Map.of("error", "Item not found: " + id)));
        }
    }

    private void handleLowStockItems(HttpServletResponse resp, PrintWriter out) throws IOException {
        List<Item> lowStock = items.values().stream()
            .filter(Item::isLowStock)
            .toList();

        Map<String, Object> response = new HashMap<>();
        response.put("items", lowStock);
        response.put("count", lowStock.size());
        response.put("timestamp", LocalDateTime.now());

        out.print(mapper.writeValueAsString(response));
    }

    private void handleStats(HttpServletResponse resp, PrintWriter out) throws IOException {
        long totalItems = items.size();
        long lowStockCount = items.values().stream().filter(Item::isLowStock).count();
        long outOfStockCount = items.values().stream().filter(i -> i.getQuantity() == 0).count();
        BigDecimal totalValue = items.values().stream()
            .map(Item::getTotalValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalItems", totalItems);
        stats.put("lowStockCount", lowStockCount);
        stats.put("outOfStockCount", outOfStockCount);
        stats.put("totalValue", totalValue);
        stats.put("timestamp", LocalDateTime.now());

        out.print(mapper.writeValueAsString(stats));
    }

    private void handleCreateItem(HttpServletRequest req, HttpServletResponse resp, PrintWriter out) throws IOException {
        ItemRequest request = mapper.readValue(req.getReader(), ItemRequest.class);

        // Validation
        if (request.getCode() == null || request.getCode().trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print(mapper.writeValueAsString(Map.of("error", "Item code is required")));
            return;
        }
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print(mapper.writeValueAsString(Map.of("error", "Item name is required")));
            return;
        }
        if (request.getPrice() == null || request.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print(mapper.writeValueAsString(Map.of("error", "Valid price is required")));
            return;
        }

        // Check for duplicate code
        if (items.values().stream().anyMatch(i -> i.getCode().equals(request.getCode()))) {
            resp.setStatus(HttpServletResponse.SC_CONFLICT);
            out.print(mapper.writeValueAsString(Map.of("error", "Item with this code already exists")));
            return;
        }

        Item item = createItem(
            request.getCode(),
            request.getName(),
            request.getPrice(),
            request.getQuantity() != null ? request.getQuantity() : 0,
            request.getReorderLevel() != null ? request.getReorderLevel() : 10,
            request.getLocation(),
            request.getSupplier()
        );

        resp.setStatus(HttpServletResponse.SC_CREATED);
        out.print(mapper.writeValueAsString(item));
    }

    private void handleUpdateItem(String id, HttpServletRequest req, HttpServletResponse resp, PrintWriter out) throws IOException {
        Item existing = items.get(id);
        if (existing == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print(mapper.writeValueAsString(Map.of("error", "Item not found: " + id)));
            return;
        }

        ItemRequest request = mapper.readValue(req.getReader(), ItemRequest.class);

        // Update fields if provided
        if (request.getName() != null) existing.setName(request.getName());
        if (request.getPrice() != null) existing.setPrice(request.getPrice());
        if (request.getQuantity() != null) existing.setQuantity(request.getQuantity());
        if (request.getReorderLevel() != null) existing.setReorderLevel(request.getReorderLevel());
        if (request.getLocation() != null) existing.setLocation(request.getLocation());
        if (request.getSupplier() != null) existing.setSupplier(request.getSupplier());

        existing.setUpdatedAt(LocalDateTime.now());
        existing.computeDerivedFields();

        out.print(mapper.writeValueAsString(existing));
    }

    private void handleDeleteItem(String id, HttpServletResponse resp, PrintWriter out) throws IOException {
        Item removed = items.remove(id);
        if (removed != null) {
            out.print(mapper.writeValueAsString(Map.of("message", "Item deleted", "id", id)));
        } else {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print(mapper.writeValueAsString(Map.of("error", "Item not found: " + id)));
        }
    }

    private void handleImportItems(HttpServletRequest req, HttpServletResponse resp, PrintWriter out) throws IOException {
        // Simulate bulk import
        int imported = 0;
        for (int i = 1; i <= 10; i++) {
            createItem("IMP-" + String.format("%03d", i), "Imported Item " + i,
                new BigDecimal(Math.random() * 100 + 10),
                (int)(Math.random() * 50),
                5, "Import Warehouse", "Import Supplier");
            imported++;
        }

        out.print(mapper.writeValueAsString(Map.of(
            "message", "Import completed",
            "imported", imported,
            "timestamp", LocalDateTime.now()
        )));
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return value != null ? Integer.parseInt(value) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    // Inner classes for request/response
    public static class Item {
        private String id;
        private String code;
        private String name;
        private BigDecimal price;
        private int quantity;
        private int reorderLevel;
        private String location;
        private String supplier;
        private String status;
        private boolean lowStock;
        private BigDecimal totalValue;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Item(String id, String code, String name, BigDecimal price, int quantity, int reorderLevel, String location, String supplier) {
            this.id = id;
            this.code = code;
            this.name = name;
            this.price = price;
            this.quantity = quantity;
            this.reorderLevel = reorderLevel;
            this.location = location;
            this.supplier = supplier;
            this.createdAt = LocalDateTime.now();
            this.updatedAt = LocalDateTime.now();
            computeDerivedFields();
        }

        public void computeDerivedFields() {
            this.lowStock = quantity <= reorderLevel && quantity > 0;
            this.totalValue = price.multiply(BigDecimal.valueOf(quantity));
            if (quantity == 0) {
                this.status = "OUT_OF_STOCK";
            } else if (lowStock) {
                this.status = "LOW_STOCK";
            } else {
                this.status = "IN_STOCK";
            }
        }

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public int getReorderLevel() { return reorderLevel; }
        public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getSupplier() { return supplier; }
        public void setSupplier(String supplier) { this.supplier = supplier; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isLowStock() { return lowStock; }
        public void setLowStock(boolean lowStock) { this.lowStock = lowStock; }
        public BigDecimal getTotalValue() { return totalValue; }
        public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class ItemRequest {
        private String code;
        private String name;
        private BigDecimal price;
        private Integer quantity;
        private Integer reorderLevel;
        private String location;
        private String supplier;

        // Getters and setters
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Integer getReorderLevel() { return reorderLevel; }
        public void setReorderLevel(Integer reorderLevel) { this.reorderLevel = reorderLevel; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getSupplier() { return supplier; }
        public void setSupplier(String supplier) { this.supplier = supplier; }
    }
}