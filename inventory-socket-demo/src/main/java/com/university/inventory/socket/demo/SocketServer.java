package com.university.inventory.socket.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SocketServer {
    private static final Logger log = LoggerFactory.getLogger(SocketServer.class);
    private static final int PORT = 9090;
    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private final Map<String, Socket> clients = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private volatile boolean running = false;

    public void start() {
        running = true;
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            log.info("Socket server started on port {}", PORT);

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    executor.submit(() -> handleClient(clientSocket));
                } catch (IOException e) {
                    if (running) {
                        log.error("Error accepting client connection", e);
                    }
                }
            }
        } catch (IOException e) {
            log.error("Server socket error", e);
        } finally {
            executor.shutdown();
        }
    }

    public void stop() {
        running = false;
    }

    private void handleClient(Socket socket) {
        String clientId = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        log.info("Client connected: {}", clientId);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String line;
            while (running && (line = reader.readLine()) != null) {
                try {
                    log.debug("Received from {}: {}", clientId, line);

                    SocketMessage request = mapper.readValue(line, SocketMessage.class);
                    SocketMessage response = processMessage(request);

                    String responseJson = mapper.writeValueAsString(response);
                    writer.println(responseJson);

                } catch (Exception e) {
                    log.error("Error processing message from {}", clientId, e);
                    SocketMessage errorResponse = SocketMessage.error("PROCESSING_ERROR", e.getMessage());
                    writer.println(mapper.writeValueAsString(errorResponse));
                }
            }
        } catch (IOException e) {
            log.warn("Client {} disconnected: {}", clientId, e.getMessage());
        } finally {
            log.info("Client disconnected: {}", clientId);
        }
    }

    private SocketMessage processMessage(SocketMessage request) {
        return switch (request.getType()) {
            case "PING" -> SocketMessage.success("PONG", Map.of("timestamp", LocalDateTime.now().toString()));
            case "GET_TIME" -> SocketMessage.success("TIME", Map.of("serverTime", LocalDateTime.now().toString()));
            case "ECHO" -> SocketMessage.success("ECHO", Map.of("message", request.getPayload()));
            case "INVENTORY_QUERY" -> handleInventoryQuery(request);
            case "INVENTORY_UPDATE" -> handleInventoryUpdate(request);
            default -> SocketMessage.error("UNKNOWN_COMMAND", "Unknown message type: " + request.getType());
        };
    }

    private SocketMessage handleInventoryQuery(SocketMessage request) {
        // Simulate inventory query
        Map<String, Object> payload = (Map<String, Object>) request.getPayload();
        String itemCode = (String) payload.getOrDefault("itemCode", "");

        return SocketMessage.success("INVENTORY_RESPONSE", Map.of(
            "itemCode", itemCode,
            "quantity", 100,
            "status", "IN_STOCK",
            "timestamp", LocalDateTime.now().toString()
        ));
    }

    private SocketMessage handleInventoryUpdate(SocketMessage request) {
        // Simulate inventory update
        return SocketMessage.success("INVENTORY_UPDATED", Map.of(
            "success", true,
            "timestamp", LocalDateTime.now().toString()
        ));
    }

    public static void main(String[] args) {
        SocketServer server = new SocketServer();
        server.start();
    }

    // Message classes
    public static class SocketMessage {
        private String type;
        private Object payload;
        private boolean success;
        private String errorCode;
        private String errorMessage;
        private LocalDateTime timestamp;

        public SocketMessage() {
            this.timestamp = LocalDateTime.now();
        }

        public static SocketMessage success(String type, Object payload) {
            SocketMessage msg = new SocketMessage();
            msg.type = type;
            msg.payload = payload;
            msg.success = true;
            return msg;
        }

        public static SocketMessage error(String errorCode, String errorMessage) {
            SocketMessage msg = new SocketMessage();
            msg.type = "ERROR";
            msg.success = false;
            msg.errorCode = errorCode;
            msg.errorMessage = errorMessage;
            return msg;
        }

        // Getters and setters
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Object getPayload() { return payload; }
        public void setPayload(Object payload) { this.payload = payload; }
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getErrorCode() { return errorCode; }
        public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    }
}