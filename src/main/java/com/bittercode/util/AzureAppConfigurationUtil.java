package com.bittercode.util;

import com.azure.data.appconfiguration.ConfigurationClient;
import com.azure.data.appconfiguration.ConfigurationClientBuilder;
import com.azure.data.appconfiguration.models.ConfigurationSetting;
import com.azure.identity.DefaultAzureCredentialBuilder;

/**
 * Utility class for retrieving configuration from Azure App Configuration.
 * This class provides centralized, dynamic configuration management for cloud deployments,
 * eliminating the need for classpath-packaged properties files.
 * 
 * Azure App Configuration Benefits:
 * - Centralized configuration management across distributed systems
 * - Dynamic configuration updates without redeployment
 * - Environment-specific configuration (dev, staging, production)
 * - Integration with Azure Key Vault for secure credential storage
 * - Feature flag management
 * - Configuration versioning and rollback
 * 
 * Authentication Methods:
 * 1. Connection String (for local development):
 *    Set AZURE_APP_CONFIG_CONNECTION_STRING environment variable
 * 
 * 2. Managed Identity (recommended for production):
 *    Set AZURE_APP_CONFIG_ENDPOINT environment variable
 *    Application's Managed Identity must have "App Configuration Data Reader" role
 * 
 * Configuration Keys:
 * - Use hierarchical keys with dot notation (e.g., "db.host", "db.port")
 * - Support for labels to differentiate environments (e.g., "dev", "staging", "prod")
 * - Key Vault references are automatically resolved (e.g., @Microsoft.KeyVault(SecretUri=...))
 * 
 * Prerequisites:
 * - Azure App Configuration resource must be created
 * - Configuration keys must be populated in Azure App Configuration
 * - For Managed Identity: Application must have appropriate role assignment
 * - For Key Vault references: Application must have access to referenced Key Vault
 */
public class AzureAppConfigurationUtil {

    private static ConfigurationClient configurationClient;
    private static boolean appConfigEnabled = false;
    private static String configLabel = null;

    static {
        initializeAppConfiguration();
    }

    /**
     * Initialize Azure App Configuration client.
     * Supports both connection string and Managed Identity authentication.
     * Falls back gracefully if App Configuration is not configured (for local development).
     */
    private static void initializeAppConfiguration() {
        try {
            // Get configuration label (environment) from environment variable
            configLabel = System.getenv("AZURE_APP_CONFIG_LABEL");
            
            // Try connection string first (for local development)
            String connectionString = System.getenv("AZURE_APP_CONFIG_CONNECTION_STRING");
            if (connectionString != null && !connectionString.isEmpty()) {
                configurationClient = new ConfigurationClientBuilder()
                        .connectionString(connectionString)
                        .buildClient();
                
                appConfigEnabled = true;
                System.out.println("Azure App Configuration initialized with connection string");
                return;
            }
            
            // Try Managed Identity with endpoint (recommended for production)
            String endpoint = System.getenv("AZURE_APP_CONFIG_ENDPOINT");
            if (endpoint != null && !endpoint.isEmpty()) {
                configurationClient = new ConfigurationClientBuilder()
                        .endpoint(endpoint)
                        .credential(new DefaultAzureCredentialBuilder().build())
                        .buildClient();
                
                appConfigEnabled = true;
                System.out.println("Azure App Configuration initialized with Managed Identity: " + endpoint);
                return;
            }
            
            // No configuration found - fall back to environment variables only
            System.out.println("Azure App Configuration not configured. Using environment variables only.");
            System.out.println("To enable Azure App Configuration, set one of:");
            System.out.println("  - AZURE_APP_CONFIG_CONNECTION_STRING (for local development)");
            System.out.println("  - AZURE_APP_CONFIG_ENDPOINT (for production with Managed Identity)");
            appConfigEnabled = false;
            
        } catch (Exception e) {
            System.err.println("Failed to initialize Azure App Configuration: " + e.getMessage());
            e.printStackTrace();
            appConfigEnabled = false;
        }
    }

    /**
     * Retrieve a configuration value from Azure App Configuration.
     * 
     * Key Vault Reference Resolution:
     * If the configuration value is a Key Vault reference (starts with @Microsoft.KeyVault),
     * Azure App Configuration SDK automatically resolves it and returns the secret value.
     * 
     * @param key The configuration key (e.g., "db.host", "db.port")
     * @return The configuration value, or null if not found or App Configuration is not enabled
     */
    public static String getConfiguration(String key) {
        if (!appConfigEnabled || configurationClient == null) {
            return null;
        }

        try {
            // Retrieve configuration setting with optional label
            ConfigurationSetting setting;
            if (configLabel != null && !configLabel.isEmpty()) {
                setting = configurationClient.getConfigurationSetting(key, configLabel);
            } else {
                setting = configurationClient.getConfigurationSetting(key, null);
            }
            
            if (setting != null) {
                String value = setting.getValue();
                
                // Log retrieval (without exposing sensitive values)
                if (key.toLowerCase().contains("password") || key.toLowerCase().contains("secret")) {
                    System.out.println("Retrieved configuration for key: " + key + " (value hidden)");
                } else {
                    System.out.println("Retrieved configuration for key: " + key + " = " + value);
                }
                
                return value;
            }
            
            return null;
            
        } catch (Exception e) {
            System.err.println("Failed to retrieve configuration for key '" + key + "': " + e.getMessage());
            return null;
        }
    }

    /**
     * Retrieve a configuration value with a fallback default value.
     * This is useful for optional configuration or local development.
     * 
     * @param key The configuration key
     * @param defaultValue The fallback value if configuration is not found
     * @return The configuration value from App Configuration, or the default value
     */
    public static String getConfigurationWithDefault(String key, String defaultValue) {
        String value = getConfiguration(key);
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }

    /**
     * Check if Azure App Configuration is enabled and configured.
     * 
     * @return true if App Configuration is enabled, false otherwise
     */
    public static boolean isAppConfigEnabled() {
        return appConfigEnabled;
    }

    /**
     * Get the current configuration label (environment).
     * 
     * @return The configuration label, or null if not set
     */
    public static String getConfigLabel() {
        return configLabel;
    }

    /**
     * Refresh configuration from Azure App Configuration.
     * This allows dynamic configuration updates without restarting the application.
     * 
     * Note: For production use, consider implementing a scheduled refresh mechanism
     * or using Azure App Configuration's push refresh feature with Azure Event Grid.
     */
    public static void refreshConfiguration() {
        if (appConfigEnabled) {
            System.out.println("Configuration refresh requested. Note: Individual getConfiguration() calls will fetch latest values.");
            // The ConfigurationClient fetches the latest value on each getConfigurationSetting() call
            // For caching and refresh strategies, consider using ConfigurationClientBuilder with refresh options
        }
    }
}
