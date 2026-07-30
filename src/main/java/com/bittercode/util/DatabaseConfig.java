package com.bittercode.util;

/**
 * Database configuration class that retrieves all configuration from Azure App Configuration
 * and environment variables, eliminating dependency on classpath-packaged properties files.
 * 
 * This implementation follows cloud-native externalized configuration principles:
 * - All configuration is retrieved from Azure App Configuration or environment variables
 * - No classpath properties files are loaded at runtime
 * - Configuration can be updated dynamically without redeployment
 * - Supports environment-specific configuration across dev, staging, and production
 * 
 * Configuration Priority (highest to lowest):
 * 1. Environment variables (for local development and container overrides)
 * 2. Azure App Configuration (for centralized cloud configuration)
 * 3. Default values (fallback for local development only)
 * 
 * Required Environment Variables for Azure App Configuration:
 * - AZURE_APP_CONFIG_CONNECTION_STRING: Connection string for Azure App Configuration
 *   OR
 * - AZURE_APP_CONFIG_ENDPOINT: Endpoint URL for Azure App Configuration (when using Managed Identity)
 * 
 * Database Configuration Keys in Azure App Configuration:
 * - db.driver: JDBC driver class name
 * - db.host: Database host URL
 * - db.port: Database port
 * - db.name: Database name
 * 
 * Credentials are stored in Azure Key Vault and referenced from Azure App Configuration
 * using Key Vault references (e.g., @Microsoft.KeyVault(SecretUri=...))
 */
class DatabaseConfig {

    // Database configuration constants loaded from Azure App Configuration
    public final static String DRIVER_NAME = getDriverName();
    public final static String DB_HOST = getDbHost();
    public final static String DB_PORT = getDbPort();
    public final static String DB_NAME = getDbName();
    public final static String DB_USER_NAME = getDbUserName();
    public final static String DB_PASSWORD = getDbPassword();
    
    /**
     * Get driver name from Azure App Configuration or environment variable.
     * Priority: Environment Variable > Azure App Configuration > Default Value
     */
    private static String getDriverName() {
        // First, check environment variable (highest priority)
        String driver = System.getenv("DB_DRIVER");
        if (driver != null && !driver.isEmpty()) {
            return driver;
        }
        
        // Second, check Azure App Configuration
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.driver");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // Fallback to default value for local development
        return "com.mysql.cj.jdbc.Driver";
    }
    
    /**
     * Get database host from Azure App Configuration or environment variable.
     * Priority: Environment Variable > Azure App Configuration > Default Value
     */
    private static String getDbHost() {
        // First, check environment variable (highest priority)
        String host = System.getenv("DB_HOST");
        if (host != null && !host.isEmpty()) {
            return host;
        }
        
        // Second, check Azure App Configuration
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.host");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // Fallback to default value for local development
        return "jdbc:mysql://localhost";
    }
    
    /**
     * Get database port from Azure App Configuration or environment variable.
     * This allows dynamic port assignment in Azure container orchestration.
     * Priority: Environment Variable > Azure App Configuration > Default Value
     */
    private static String getDbPort() {
        // First, check environment variable (highest priority)
        String port = System.getenv("DB_PORT");
        if (port != null && !port.isEmpty()) {
            return port;
        }
        
        // Second, check Azure App Configuration
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.port");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // Fallback to default value for local development
        return "3306";
    }
    
    /**
     * Get database name from Azure App Configuration or environment variable.
     * Priority: Environment Variable > Azure App Configuration > Default Value
     */
    private static String getDbName() {
        // First, check environment variable (highest priority)
        String dbName = System.getenv("DB_NAME");
        if (dbName != null && !dbName.isEmpty()) {
            return dbName;
        }
        
        // Second, check Azure App Configuration
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.name");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // Fallback to default value for local development
        return "onlinebookstore";
    }
    
    /**
     * Get database username from Azure Key Vault via Azure App Configuration.
     * 
     * Azure App Configuration supports Key Vault references, allowing secure credential storage:
     * - Store the actual credential in Azure Key Vault
     * - Store a Key Vault reference in Azure App Configuration (e.g., @Microsoft.KeyVault(SecretUri=...))
     * - Azure App Configuration automatically resolves the reference and retrieves the secret
     * 
     * Priority order:
     * 1. Azure Key Vault (direct access using Managed Identity)
     * 2. Environment variable DB_USERNAME (for local development)
     * 3. Azure App Configuration with Key Vault reference
     * 
     * For production deployments, credentials MUST be stored in Azure Key Vault.
     */
    private static String getDbUserName() {
        // First, try to retrieve directly from Azure Key Vault using Managed Identity
        if (AzureKeyVaultUtil.isKeyVaultEnabled()) {
            String secretName = System.getenv("DB_USERNAME_SECRET_NAME");
            if (secretName == null || secretName.isEmpty()) {
                secretName = "db-username";
            }
            String username = AzureKeyVaultUtil.getSecret(secretName);
            if (username != null && !username.isEmpty()) {
                return username;
            }
        }
        
        // Second, check environment variable (for local development)
        String username = System.getenv("DB_USERNAME");
        if (username != null && !username.isEmpty()) {
            return username;
        }
        
        // Third, check Azure App Configuration (which may contain a Key Vault reference)
        // Azure App Configuration automatically resolves Key Vault references
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.username");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // No fallback for credentials - fail securely
        System.err.println("WARNING: Database username not configured. " +
                "Configure DB_USERNAME environment variable or Azure Key Vault secret.");
        return null;
    }
    
    /**
     * Get database password from Azure Key Vault via Azure App Configuration.
     * 
     * Azure App Configuration supports Key Vault references, allowing secure credential storage:
     * - Store the actual credential in Azure Key Vault
     * - Store a Key Vault reference in Azure App Configuration (e.g., @Microsoft.KeyVault(SecretUri=...))
     * - Azure App Configuration automatically resolves the reference and retrieves the secret
     * 
     * Priority order:
     * 1. Azure Key Vault (direct access using Managed Identity)
     * 2. Environment variable DB_PASSWORD (for local development)
     * 3. Azure App Configuration with Key Vault reference
     * 
     * CRITICAL: For production deployments, credentials MUST be stored in Azure Key Vault.
     * Hardcoded passwords are a security vulnerability.
     */
    private static String getDbPassword() {
        // First, try to retrieve directly from Azure Key Vault using Managed Identity
        if (AzureKeyVaultUtil.isKeyVaultEnabled()) {
            String secretName = System.getenv("DB_PASSWORD_SECRET_NAME");
            if (secretName == null || secretName.isEmpty()) {
                secretName = "db-password";
            }
            String password = AzureKeyVaultUtil.getSecret(secretName);
            if (password != null && !password.isEmpty()) {
                return password;
            }
        }
        
        // Second, check environment variable (for local development)
        String password = System.getenv("DB_PASSWORD");
        if (password != null && !password.isEmpty()) {
            return password;
        }
        
        // Third, check Azure App Configuration (which may contain a Key Vault reference)
        // Azure App Configuration automatically resolves Key Vault references
        String configValue = AzureAppConfigurationUtil.getConfiguration("db.password");
        if (configValue != null && !configValue.isEmpty()) {
            return configValue;
        }
        
        // No fallback for credentials - fail securely
        System.err.println("WARNING: Database password not configured. " +
                "Configure DB_PASSWORD environment variable or Azure Key Vault secret.");
        return null;
    }
    
    /**
     * Dynamically construct connection string at runtime.
     * This enables dynamic port assignment required by Azure container orchestration
     * and cloud service discovery mechanisms.
     */
    public static String getConnectionString() {
        return DB_HOST + ":" + DB_PORT + "/" + DB_NAME;
    }

}
