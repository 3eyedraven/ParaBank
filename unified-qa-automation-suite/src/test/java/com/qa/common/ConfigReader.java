package com.qa.common;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigReader {
    private static final Properties CONFIG = loadProperties();

    private ConfigReader() {
    }

    public static String getProperty(String key) {
        String systemValue = System.getProperty(key);
        if (systemValue != null) {
            return systemValue;
        }
        return CONFIG.getProperty(key);
    }

    public static String get(String key) {
        return getProperty(key);
    }

    public static String getProperty(String key, String defaultValue) {
        String value = getProperty(key);
        return value == null ? defaultValue : value;
    }

    public static int getIntProperty(String key) {
        return Integer.parseInt(getProperty(key));
    }

    private static Properties loadProperties() {
        String environment = System.getProperty("env");
        if (environment == null || environment.isBlank()) {
            environment = "qa";
        }
        String resource = "config/" + environment + ".properties";
        Properties properties = new Properties();

        try (InputStream input = ConfigReader.class.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Configuration resource not found: " + resource);
            }
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load configuration resource: " + resource, e);
        }
    }
}
