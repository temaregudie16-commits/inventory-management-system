package com.university.inventory.socket.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

public class SocketClient {
    private static final Logger log = LoggerFactory.getLogger(SocketClient.class);
    private static final String HOST = "localhost";
    private static final int PORT = 9090;
    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private volatile boolean connected = false;

    public boolean connect() {
        try {
            socket = new Socket(HOST, PORT);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            connected = true;
            log.info("Connected to server at {}:{}", HOST, PORT);
            return true;
        } catch (IOException e) {
            log.error("Failed to connect to server", e);
            return false;
        }
    }

    public void disconnect() {
        connected = false;
        try {
            if (writer != null) writer.close();
            if (reader != null) reader.close();
            if (socket != null) socket.close();
            log.info("Disconnected from server");
        } catch (IOException e) {
            log.error("Error disconnecting", e);
        }
    }

    public SocketServer.SocketMessage sendMessage(String type, Object payload) {
        if (!connected) {
            return SocketServer.SocketMessage.error("NOT_CONNECTED", "Not connected to server");
        }

        try {
            SocketServer.SocketMessage request = new SocketServer.SocketMessage();
            request.setType(type);
            request.setPayload(payload);

            String requestJson = mapper.writeValueAsString(request);
            writer.println(requestJson);

            String responseJson = reader.readLine();
            if (responseJson == null) {
                return SocketServer.SocketMessage.error("CONNECTION_CLOSED", "Server closed connection");
            }

            return mapper.readValue(responseJson, SocketServer.SocketMessage.class);

        } catch (IOException e) {
            log.error("Error sending/receiving message", e);
            return SocketServer.SocketMessage.error("COMMUNICATION_ERROR", e.getMessage());
        }
    }

    public void runInteractive() {
        Scanner scanner = new Scanner(System.in);
        log.info("Socket Client started. Commands: ping, time, echo <msg>, query <itemCode>, update, quit");

        while (connected) {
            System.out.print("> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) continue;

            String[] parts = input.split("\\s+", 2);
            String command = parts[0].toLowerCase();
            String argument = parts.length > 1 ? parts[1] : "";

            SocketServer.SocketMessage response;

            switch (command) {
                case "ping":
                    response = sendMessage("PING", Map.of());
                    break;
                case "time":
                    response = sendMessage("GET_TIME", Map.of());
                    break;
                case "echo":
                    response = sendMessage("ECHO", Map.of("message", argument));
                    break;
                case "query":
                    response = sendMessage("INVENTORY_QUERY", Map.of("itemCode", argument));
                    break;
                case "update":
                    response = sendMessage("INVENTORY_UPDATE", Map.of("itemCode", "TEST-001", "quantity", 10));
                    break;
                case "quit":
                case "exit":
                    log.info("Exiting...");
                    return;
                default:
                    log.warn("Unknown command: {}", command);
                    continue;
            }

            printResponse(response);
        }

        scanner.close();
    }

    private void printResponse(SocketServer.SocketMessage response) {
        if (response.isSuccess()) {
            log.info("Response [{}]: {}", response.getType(), response.getPayload());
        } else {
            log.error("Error [{}]: {}", response.getErrorCode(), response.getErrorMessage());
        }
    }

    public static void main(String[] args) {
        SocketClient client = new SocketClient();
        if (client.connect()) {
            client.runInteractive();
            client.disconnect();
        }
    }
}