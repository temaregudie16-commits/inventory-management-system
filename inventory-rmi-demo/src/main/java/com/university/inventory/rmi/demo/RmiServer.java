package com.university.inventory.rmi.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.MalformedURLException;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class RmiServer {
    private static final Logger log = LoggerFactory.getLogger(RmiServer.class);
    private static final int PORT = 1099;
    private static final String SERVICE_NAME = "InventoryService";

    public static void main(String[] args) {
        try {
            // Create and export the remote object
            InventoryServiceImpl service = new InventoryServiceImpl();

            // Create registry on specified port
            Registry registry = LocateRegistry.createRegistry(PORT);

            // Bind the remote object
            String url = "rmi://localhost:" + PORT + "/" + SERVICE_NAME;
            Naming.rebind(url, service);

            log.info("RMI Server started successfully");
            log.info("Service bound to: {}", url);
            log.info("Registry running on port: {}", PORT);

            // Keep the server running
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    Naming.unbind(url);
                    log.info("RMI Server shutting down...");
                } catch (Exception e) {
                    log.error("Error during shutdown", e);
                }
            }));

            // Wait indefinitely
            Thread.currentThread().join();

        } catch (RemoteException | MalformedURLException | InterruptedException e) {
            log.error("RMI Server failed to start", e);
            System.exit(1);
        }
    }
}