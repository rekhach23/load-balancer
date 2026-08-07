package com.assignment.loadbalancer;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class ConfigLoader {

    private static final String CONFIG_FILE = "config.properties";

    private final Properties properties;

    public ConfigLoader() {
        this.properties = loadProperties();
    }

    public int getPort() {
        String portValue = properties.getProperty("port", "8080").trim();

        try {
            return Integer.parseInt(portValue);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Invalid port in config.properties: " + portValue, exception);
        }
    }

    public String getAlgorithm() {
        return properties.getProperty("algorithm", "ROUND_ROBIN").trim().toUpperCase(Locale.ROOT);
    }

    public List<BackendServer> getBackends() {
        String backendsValue = properties.getProperty("backends", "").trim();

        if (backendsValue.isEmpty()) {
            throw new IllegalStateException("No backends configured in config.properties");
        }

        String[] backendEntries = backendsValue.split(",");
        List<BackendServer> backends = new ArrayList<>();

        for (String backendEntry : backendEntries) {
            String trimmedEntry = backendEntry.trim();
            if (trimmedEntry.isEmpty()) {
                continue;
            }

            String[] hostPort = trimmedEntry.split(":");
            if (hostPort.length != 2) {
                throw new IllegalStateException("Invalid backend entry: " + trimmedEntry);
            }

            String host = hostPort[0].trim();
            String portText = hostPort[1].trim();

            if (host.isEmpty()) {
                throw new IllegalStateException("Backend host cannot be empty: " + trimmedEntry);
            }

            try {
                int port = Integer.parseInt(portText);
                backends.add(new BackendServer(host, port));
            } catch (NumberFormatException exception) {
                throw new IllegalStateException("Invalid backend port: " + trimmedEntry, exception);
            }
        }

        if (backends.isEmpty()) {
            throw new IllegalStateException("At least one backend must be configured");
        }

        return backends;
    }

    private Properties loadProperties() {
        Properties loadedProperties = new Properties();

        try (InputStream inputStream = ConfigLoader.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (inputStream == null) {
                throw new IllegalStateException("Could not find " + CONFIG_FILE + " on the classpath");
            }

            loadedProperties.load(inputStream);
            return loadedProperties;
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load config.properties", exception);
        }
    }
}