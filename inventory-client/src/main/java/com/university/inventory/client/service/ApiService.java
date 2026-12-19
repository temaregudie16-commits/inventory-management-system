package com.university.inventory.client.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.university.inventory.client.config.AppConfig;
import com.university.inventory.client.util.SessionManager;
import com.university.inventory.shared.api.ApiErrorResponseDTO;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.*;
import org.apache.hc.client5.http.classic.methods.*;
import com.university.inventory.shared.exception.InventoryException;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDateTime;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ApiService {

    private static final Logger log = LoggerFactory.getLogger(ApiService.class);
    private static final ApiService INSTANCE = new ApiService();

    private final CloseableHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AppConfig config;
    private final SessionManager sessionManager;

    private ApiService() {
        this.httpClient = HttpClients.createDefault();
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.config = new AppConfig();
        this.sessionManager = SessionManager.getInstance();
    }

    public static ApiService getInstance() {
        return INSTANCE;
    }

    // Authentication
    public CompletableFuture<LoginResponseDTO> login(String username, String password) {
        return executeAsync(() -> {
            LoginRequestDTO request = new LoginRequestDTO();
            request.setUsername(username);
            request.setPassword(password);

            HttpPost post = new HttpPost(config.getApiBaseUrl() + "/auth/login");
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(request), ContentType.APPLICATION_JSON));

            try (CloseableHttpResponse response = httpClient.execute(post)) {
                String responseBody = EntityUtils.toString(response.getEntity());

                if (response.getCode() == HttpStatus.SC_OK) {
                    LoginResponseDTO loginResponse = objectMapper.readValue(responseBody, LoginResponseDTO.class);
                    sessionManager.setSession(
                        loginResponse.getAccessToken(),
                        loginResponse.getRefreshToken(),
                        loginResponse.getUser(),
                        3600 // 1 hour
                    );
                    return loginResponse;
                } else {
                    ApiErrorResponseDTO error = objectMapper.readValue(responseBody, ApiErrorResponseDTO.class);
                    throw new InventoryException(error.getErrorCode(), error.getMessage());
                }
            }
        });
    }

    public CompletableFuture<Void> logout() {
        return executeAsync(() -> {
            sessionManager.clear();
            return null;
        });
    }

    public CompletableFuture<TokenRefreshResponseDTO> refreshToken() {
        return executeAsync(() -> {
            TokenRefreshRequestDTO request = new TokenRefreshRequestDTO();
            request.setRefreshToken(sessionManager.getRefreshToken());

            HttpPost post = new HttpPost(config.getApiBaseUrl() + "/auth/refresh");
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(request), ContentType.APPLICATION_JSON));

            try (CloseableHttpResponse response = httpClient.execute(post)) {
                String responseBody = EntityUtils.toString(response.getEntity());

                if (response.getCode() == HttpStatus.SC_OK) {
                    TokenRefreshResponseDTO tokenResponse = objectMapper.readValue(responseBody, TokenRefreshResponseDTO.class);
                    sessionManager.updateAccessToken(tokenResponse.getAccessToken(), 3600);
                    return tokenResponse;
                } else {
                    throw new InventoryException("TOKEN_REFRESH_FAILED", "Failed to refresh token");
                }
            }
        });
    }

    public CompletableFuture<UserDTO> getCurrentUser() {
        return executeGet("/auth/me", UserDTO.class);
    }

    // Category operations
    public CompletableFuture<PageResponseDTO<CategoryDTO>> searchCategories(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        return executeGet(buildSearchPath("/categories", criteria, pageRequest),
                new TypeReference<PageResponseDTO<CategoryDTO>>() {});
    }

    public CompletableFuture<List<CategoryDTO>> getAllActiveCategories() {
        return executeGet("/categories/active", new TypeReference<List<CategoryDTO>>() {});
    }

    public CompletableFuture<CategoryDTO> getCategory(UUID id) {
        return executeGet("/categories/" + id, CategoryDTO.class);
    }

    public CompletableFuture<CategoryDTO> createCategory(CategoryDTO dto) {
        return executePost("/categories", dto, CategoryDTO.class);
    }

    public CompletableFuture<CategoryDTO> updateCategory(UUID id, CategoryDTO dto) {
        return executePut("/categories/" + id, dto, CategoryDTO.class);
    }

    public CompletableFuture<Void> deleteCategory(UUID id) {
        return executeDelete("/categories/" + id);
    }

    // Storage location operations
    public CompletableFuture<List<StorageLocationDTO>> getStorageLocations() {
        return executeGet("/locations", new TypeReference<List<StorageLocationDTO>>() {});
    }

    public CompletableFuture<StorageLocationDTO> createStorageLocation(StorageLocationDTO dto) {
        return executePost("/locations", dto, StorageLocationDTO.class);
    }

    public CompletableFuture<StorageLocationDTO> updateStorageLocation(UUID id, StorageLocationDTO dto) {
        return executePut("/locations/" + id, dto, StorageLocationDTO.class);
    }

    public CompletableFuture<Void> deactivateStorageLocation(UUID id) {
        return executeDelete("/locations/" + id);
    }

    // Item operations
    public CompletableFuture<PageResponseDTO<ItemDTO>> searchItems(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        return executeGet(buildSearchPath("/items", criteria, pageRequest),
                new TypeReference<PageResponseDTO<ItemDTO>>() {});
    }

    public CompletableFuture<List<ItemDTO>> getLowStockItems() {
        return executeGet("/items/low-stock", new TypeReference<List<ItemDTO>>() {});
    }

    public CompletableFuture<List<ItemDTO>> getOutOfStockItems() {
        return executeGet("/items/out-of-stock", new TypeReference<List<ItemDTO>>() {});
    }

    public CompletableFuture<List<ItemDTO>> getItemsByCategory(UUID categoryId) {
        return executeGet("/items/category/" + categoryId, new TypeReference<List<ItemDTO>>() {});
    }

    public CompletableFuture<ItemDTO> getItem(UUID id) {
        return executeGet("/items/" + id, ItemDTO.class);
    }

    public CompletableFuture<ItemDTO> getItemByCode(String code) {
        return executeGet("/items/code/" + URLEncoder.encode(code, StandardCharsets.UTF_8), ItemDTO.class);
    }

    public CompletableFuture<ItemDTO> getItemByBarcode(String barcode) {
        return executeGet("/items/barcode/" + URLEncoder.encode(barcode, StandardCharsets.UTF_8), ItemDTO.class);
    }

    public CompletableFuture<ItemDTO> createItem(ItemDTO dto) {
        return executePost("/items", dto, ItemDTO.class);
    }

    public CompletableFuture<ItemDTO> updateItem(UUID id, ItemDTO dto) {
        return executePut("/items/" + id, dto, ItemDTO.class);
    }

    public CompletableFuture<Void> deleteItem(UUID id) {
        return executeDelete("/items/" + id);
    }

    public CompletableFuture<InventorySummaryReportDTO> getInventorySummaryReport() {
        return executeGet("/items/reports/summary", InventorySummaryReportDTO.class);
    }

    public CompletableFuture<Map<String, Object>> importItemsCsv(File file) {
        return importItemsFile(file, "csv");
    }

    public CompletableFuture<Map<String, Object>> importItemsFile(File file, String format) {
        return executeAsync(() -> {
            String endpoint = "xlsx".equalsIgnoreCase(format) ? "/items/import/xlsx" : "/items/import/csv";
            HttpPost post = new HttpPost(config.getApiBaseUrl() + endpoint);
            addAuthHeader(post);
            ContentType partType = "xlsx".equalsIgnoreCase(format)
                    ? ContentType.APPLICATION_OCTET_STREAM : ContentType.TEXT_PLAIN;
            post.setEntity(MultipartEntityBuilder.create()
                    .addBinaryBody("file", file, partType, file.getName())
                    .build());
            try (CloseableHttpResponse response = httpClient.execute(post)) {
                String body = EntityUtils.toString(response.getEntity());
                if (response.getCode() >= 200 && response.getCode() < 300) {
                    return objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {});
                }
                throw new InventoryException("IMPORT_FAILED", body);
            }
        });
    }

    public CompletableFuture<byte[]> exportItems(String format) {
        return executeAsync(() -> {
            String endpoint = "xlsx".equalsIgnoreCase(format) ? "/items/export/xlsx" : "/items/export/csv";
            HttpGet get = new HttpGet(config.getApiBaseUrl() + endpoint);
            addAuthHeader(get);
            try (CloseableHttpResponse response = httpClient.execute(get)) {
                byte[] body = EntityUtils.toByteArray(response.getEntity());
                if (response.getCode() >= 200 && response.getCode() < 300) return body;
                throw new InventoryException("EXPORT_FAILED", new String(body, StandardCharsets.UTF_8));
            }
        });
    }

    public CompletableFuture<Void> adjustStock(UUID itemId, int quantityChange, String reason) {
        String url = "/items/" + itemId + "/adjust-stock?quantityChange=" + quantityChange + "&reason=" + URLEncoder.encode(reason, StandardCharsets.UTF_8);
        return executePost(url, null, Void.class);
    }

    // Transaction operations
    public CompletableFuture<PageResponseDTO<TransactionDTO>> searchTransactions(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        return executeGet(buildSearchPath("/transactions", criteria, pageRequest),
                new TypeReference<PageResponseDTO<TransactionDTO>>() {});
    }

    public CompletableFuture<PageResponseDTO<TransactionDTO>> getRecentTransactions() {
        // TransactionRepository.searchTransactions already orders by transactionDate DESC.
        // Avoid adding a second pageable sort to that explicitly ordered query.
        return executeGet("/transactions?page=0&size=10",
                new TypeReference<PageResponseDTO<TransactionDTO>>() {});
    }

    public CompletableFuture<List<TransactionDTO>> getTransactionsByItem(UUID itemId) {
        return executeGet("/transactions/item/" + itemId, new TypeReference<List<TransactionDTO>>() {});
    }

    public CompletableFuture<TransactionDTO> getTransaction(UUID id) {
        return executeGet("/transactions/" + id, TransactionDTO.class);
    }

    public CompletableFuture<TransactionDTO> createTransaction(TransactionDTO dto) {
        return executePost("/transactions", dto, TransactionDTO.class);
    }

    public CompletableFuture<TransactionDTO> updateTransaction(UUID id, TransactionDTO dto) {
        return executePut("/transactions/" + id, dto, TransactionDTO.class);
    }

    public CompletableFuture<Void> deleteTransaction(UUID id) {
        return executeDelete("/transactions/" + id);
    }

    public CompletableFuture<Void> approveTransaction(UUID id) {
        return executePost("/transactions/" + id + "/approve", null, Void.class);
    }

    public CompletableFuture<Void> rejectTransaction(UUID id) {
        return executePost("/transactions/" + id + "/reject", null, Void.class);
    }

    public CompletableFuture<TransactionReportDTO> getTransactionReport(LocalDateTime startDate, LocalDateTime endDate) {
        StringBuilder url = new StringBuilder("/transactions/reports/transactions?");
        if (startDate != null) url.append("startDate=").append(URLEncoder.encode(startDate.toString(), StandardCharsets.UTF_8)).append("&");
        if (endDate != null) url.append("endDate=").append(URLEncoder.encode(endDate.toString(), StandardCharsets.UTF_8));
        return executeGet(url.toString(), TransactionReportDTO.class);
    }

    // User operations
    public CompletableFuture<PageResponseDTO<UserDTO>> searchUsers(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        return executeGet(buildSearchPath("/users", criteria, pageRequest),
                new TypeReference<PageResponseDTO<UserDTO>>() {});
    }

    public CompletableFuture<List<UserDTO>> getAllActiveUsers() {
        return executeGet("/users/active", new TypeReference<List<UserDTO>>() {});
    }

    public CompletableFuture<UserDTO> getUser(UUID id) {
        return executeGet("/users/" + id, UserDTO.class);
    }

    public CompletableFuture<UserDTO> createUser(UserDTO dto) {
        return executePost("/users", dto, UserDTO.class);
    }

    public CompletableFuture<UserDTO> updateUser(UUID id, UserDTO dto) {
        return executePut("/users/" + id, dto, UserDTO.class);
    }

    public CompletableFuture<Void> deleteUser(UUID id) {
        return executeDelete("/users/" + id);
    }

    public CompletableFuture<Void> resetUserPassword(UUID id, String newPassword) {
        String url = "/users/" + id + "/reset-password?newPassword="
                + URLEncoder.encode(newPassword, StandardCharsets.UTF_8);
        return executePost(url, null, Void.class);
    }

    public CompletableFuture<Void> lockUser(UUID id) {
        return executePost("/users/" + id + "/lock", null, Void.class);
    }

    public CompletableFuture<Void> unlockUser(UUID id) {
        return executePost("/users/" + id + "/unlock", null, Void.class);
    }

    public CompletableFuture<Void> changePassword(UUID id, String oldPassword, String newPassword) {
        String url = "/users/" + id + "/change-password?oldPassword=" + URLEncoder.encode(oldPassword, StandardCharsets.UTF_8) +
                     "&newPassword=" + URLEncoder.encode(newPassword, StandardCharsets.UTF_8);
        return executePost(url, null, Void.class);
    }

    // Generic HTTP methods
    private String buildSearchPath(String path, SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        List<String> parameters = new ArrayList<>();
        if (criteria != null) {
            addQueryParameter(parameters, "keyword", criteria.getKeyword());
            addQueryParameter(parameters, "categoryId", criteria.getCategoryId());
            addQueryParameter(parameters, "status", criteria.getStatus());
            addQueryParameter(parameters, "isLowStock", criteria.getIsLowStock());
            addQueryParameter(parameters, "isAsset", criteria.getIsAsset());
            addQueryParameter(parameters, "minPrice", criteria.getMinPrice());
            addQueryParameter(parameters, "maxPrice", criteria.getMaxPrice());
            addQueryParameter(parameters, "minQuantity", criteria.getMinQuantity());
            addQueryParameter(parameters, "maxQuantity", criteria.getMaxQuantity());
            addQueryParameter(parameters, "location", criteria.getLocation());
            addQueryParameter(parameters, "storageLocationId", criteria.getStorageLocationId());
            addQueryParameter(parameters, "supplier", criteria.getSupplier());
            addQueryParameter(parameters, "itemId", criteria.getItemId());
            addQueryParameter(parameters, "performedById", criteria.getPerformedById());
            addQueryParameter(parameters, "transactionType", criteria.getTransactionType());
            addQueryParameter(parameters, "isApproved", criteria.getIsApproved());
            addQueryParameter(parameters, "startDate", criteria.getStartDate());
            addQueryParameter(parameters, "endDate", criteria.getEndDate());
        }
        if (pageRequest != null) {
            addQueryParameter(parameters, "page", pageRequest.getPage());
            addQueryParameter(parameters, "size", pageRequest.getSize());
            addQueryParameter(parameters, "sortBy", pageRequest.getSortBy());
            addQueryParameter(parameters, "sortDirection", pageRequest.getSortDirection());
        }
        return parameters.isEmpty() ? path : path + "?" + String.join("&", parameters);
    }

    private void addQueryParameter(List<String> parameters, String name, Object value) {
        if (value == null || (value instanceof String text && text.isBlank())) {
            return;
        }
        String encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8);
        String encodedValue = URLEncoder.encode(value.toString(), StandardCharsets.UTF_8);
        parameters.add(encodedName + "=" + encodedValue);
    }

    private <T> CompletableFuture<T> executeGet(String path, Class<T> responseType) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpGet get = new HttpGet(url);
            addAuthHeader(get);

            try (CloseableHttpResponse response = httpClient.execute(get)) {
                return handleResponse(response, responseType);
            }
        });
    }

    private <T> CompletableFuture<T> executeGet(String path, TypeReference<T> responseType) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpGet get = new HttpGet(url);
            addAuthHeader(get);

            try (CloseableHttpResponse response = httpClient.execute(get)) {
                return handleResponse(response, responseType);
            }
        });
    }

    private <T> CompletableFuture<T> executePost(String path, Object body, Class<T> responseType) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpPost post = new HttpPost(url);
            addAuthHeader(post);

            if (body != null) {
                post.setEntity(new StringEntity(objectMapper.writeValueAsString(body), ContentType.APPLICATION_JSON));
            }

            try (CloseableHttpResponse response = httpClient.execute(post)) {
                return handleResponse(response, responseType);
            }
        });
    }

    private <T> CompletableFuture<T> executePost(String path, Object body, TypeReference<T> responseType) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpPost post = new HttpPost(url);
            addAuthHeader(post);

            if (body != null) {
                post.setEntity(new StringEntity(objectMapper.writeValueAsString(body), ContentType.APPLICATION_JSON));
            }

            try (CloseableHttpResponse response = httpClient.execute(post)) {
                return handleResponse(response, responseType);
            }
        });
    }

    private <T> CompletableFuture<T> executePut(String path, Object body, Class<T> responseType) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpPut put = new HttpPut(url);
            addAuthHeader(put);

            if (body != null) {
                put.setEntity(new StringEntity(objectMapper.writeValueAsString(body), ContentType.APPLICATION_JSON));
            }

            try (CloseableHttpResponse response = httpClient.execute(put)) {
                return handleResponse(response, responseType);
            }
        });
    }

    private CompletableFuture<Void> executeDelete(String path) {
        return executeAsync(() -> {
            String url = config.getApiBaseUrl() + path;
            HttpDelete delete = new HttpDelete(url);
            addAuthHeader(delete);

            try (CloseableHttpResponse response = httpClient.execute(delete)) {
                return handleResponse(response, Void.class);
            }
        });
    }

    private void addAuthHeader(org.apache.hc.core5.http.ClassicHttpRequest request) {
        if (sessionManager.isLoggedIn()) {
            request.setHeader("Authorization", sessionManager.getAuthorizationHeader());
        }
    }

    private <T> T handleResponse(CloseableHttpResponse response, Class<T> responseType) throws IOException, org.apache.hc.core5.http.ParseException {
        int statusCode = response.getCode();
        String responseBody = EntityUtils.toString(response.getEntity());

        if (statusCode >= 200 && statusCode < 300) {
            if (responseType == Void.class || responseBody == null || responseBody.isEmpty()) {
                return null;
            }
            return objectMapper.readValue(responseBody, responseType);
        } else {
            try {
                ApiErrorResponseDTO error = objectMapper.readValue(responseBody, ApiErrorResponseDTO.class);
                throw new InventoryException(error.getErrorCode(), error.getMessage());
            } catch (InventoryException e) {
                throw e;
            } catch (Exception e) {
                throw new InventoryException("HTTP_ERROR", "Request failed with status: " + statusCode);
            }
        }
    }

    private <T> T handleResponse(CloseableHttpResponse response, TypeReference<T> responseType) throws IOException, org.apache.hc.core5.http.ParseException {
        int statusCode = response.getCode();
        String responseBody = EntityUtils.toString(response.getEntity());

        if (statusCode >= 200 && statusCode < 300) {
            if (responseBody == null || responseBody.isEmpty()) {
                return null;
            }
            return objectMapper.readValue(responseBody, responseType);
        } else {
            try {
                ApiErrorResponseDTO error = objectMapper.readValue(responseBody, ApiErrorResponseDTO.class);
                throw new InventoryException(error.getErrorCode(), error.getMessage());
            } catch (InventoryException e) {
                throw e;
            } catch (Exception e) {
                throw new InventoryException("HTTP_ERROR", "Request failed with status: " + statusCode);
            }
        }
    }

    private <T> CompletableFuture<T> executeAsync(java.util.concurrent.Callable<T> task) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Check token expiry before request
                if (sessionManager.isTokenExpired() && sessionManager.getRefreshToken() != null) {
                    try {
                        refreshToken().join();
                    } catch (Exception e) {
                        log.warn("Token refresh failed, continuing with existing token", e);
                    }
                }
                return task.call();
            } catch (Exception e) {
                log.error("API call failed", e);
                throw new RuntimeException(e);
            }
        });
    }

    public void shutdown() {
        try {
            httpClient.close();
        } catch (IOException e) {
            log.error("Error closing HTTP client", e);
        }
    }
}
