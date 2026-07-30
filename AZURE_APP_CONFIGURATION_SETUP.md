# Azure App Configuration Migration Guide

## Overview

This application has been migrated from classpath-packaged properties files to **Azure App Configuration** for centralized, dynamic configuration management. This migration eliminates the dependency on immutable properties files and enables cloud-native externalized configuration.

## Benefits of Azure App Configuration

- **Centralized Configuration**: Manage all application configuration in one place across distributed systems
- **Dynamic Updates**: Update configuration without redeploying the application
- **Environment-Specific Configuration**: Use labels to differentiate dev, staging, and production configurations
- **Key Vault Integration**: Securely store credentials in Azure Key Vault with automatic resolution
- **Configuration Versioning**: Track configuration changes and rollback if needed
- **Feature Flags**: Enable/disable features dynamically without code changes
- **12-Factor App Compliance**: Follows cloud-native configuration principles

## Architecture

```
Application
    ↓
AzureAppConfigurationUtil
    ↓
Azure App Configuration
    ↓ (Key Vault References)
Azure Key Vault (for credentials)
```

### Configuration Priority (Highest to Lowest)

1. **Environment Variables** - Highest priority, used for local development and container overrides
2. **Azure App Configuration** - Primary source for cloud deployments
3. **Default Values** - Fallback for local development only (hardcoded in code)

## Setup Instructions

### 1. Create Azure App Configuration Resource

```bash
# Create resource group (if not exists)
az group create --name myResourceGroup --location eastus

# Create Azure App Configuration
az appconfig create \
  --name myAppConfig \
  --resource-group myResourceGroup \
  --location eastus \
  --sku Standard
```

### 2. Populate Configuration Keys

Add the following configuration keys to Azure App Configuration:

#### Database Configuration

| Key | Value | Label |
|-----|-------|-------|
| `db.driver` | `com.mysql.cj.jdbc.Driver` | production |
| `db.host` | `jdbc:mysql://your-azure-mysql.mysql.database.azure.com` | production |
| `db.port` | `3306` | production |
| `db.name` | `onlinebookstore` | production |

#### Using Azure CLI

```bash
# Set database configuration
az appconfig kv set \
  --name myAppConfig \
  --key "db.driver" \
  --value "com.mysql.cj.jdbc.Driver" \
  --label "production"

az appconfig kv set \
  --name myAppConfig \
  --key "db.host" \
  --value "jdbc:mysql://your-azure-mysql.mysql.database.azure.com" \
  --label "production"

az appconfig kv set \
  --name myAppConfig \
  --key "db.port" \
  --value "3306" \
  --label "production"

az appconfig kv set \
  --name myAppConfig \
  --key "db.name" \
  --value "onlinebookstore" \
  --label "production"
```

### 3. Configure Key Vault References for Credentials

Store credentials in Azure Key Vault and reference them from Azure App Configuration:

```bash
# Create Azure Key Vault (if not exists)
az keyvault create \
  --name myKeyVault \
  --resource-group myResourceGroup \
  --location eastus

# Store database credentials in Key Vault
az keyvault secret set \
  --vault-name myKeyVault \
  --name "db-username" \
  --value "your-db-username"

az keyvault secret set \
  --vault-name myKeyVault \
  --name "db-password" \
  --value "your-db-password"

# Add Key Vault references to App Configuration
az appconfig kv set-keyvault \
  --name myAppConfig \
  --key "db.username" \
  --secret-identifier "https://myKeyVault.vault.azure.net/secrets/db-username" \
  --label "production"

az appconfig kv set-keyvault \
  --name myAppConfig \
  --key "db.password" \
  --secret-identifier "https://myKeyVault.vault.azure.net/secrets/db-password" \
  --label "production"
```

### 4. Configure Managed Identity

#### Enable Managed Identity for Azure App Service

```bash
# Enable system-assigned managed identity
az webapp identity assign \
  --name myWebApp \
  --resource-group myResourceGroup
```

#### Grant Access to App Configuration

```bash
# Get the principal ID of the managed identity
PRINCIPAL_ID=$(az webapp identity show \
  --name myWebApp \
  --resource-group myResourceGroup \
  --query principalId \
  --output tsv)

# Get the App Configuration resource ID
APPCONFIG_ID=$(az appconfig show \
  --name myAppConfig \
  --resource-group myResourceGroup \
  --query id \
  --output tsv)

# Assign "App Configuration Data Reader" role
az role assignment create \
  --assignee $PRINCIPAL_ID \
  --role "App Configuration Data Reader" \
  --scope $APPCONFIG_ID
```

#### Grant Access to Key Vault

```bash
# Grant Key Vault access to managed identity
az keyvault set-policy \
  --name myKeyVault \
  --object-id $PRINCIPAL_ID \
  --secret-permissions get list
```

### 5. Configure Application Environment Variables

Set the following environment variables in Azure App Service or Container Apps:

```bash
# Set App Configuration endpoint
az webapp config appsettings set \
  --name myWebApp \
  --resource-group myResourceGroup \
  --settings AZURE_APP_CONFIG_ENDPOINT="https://myAppConfig.azconfig.io"

# Set configuration label (environment)
az webapp config appsettings set \
  --name myWebApp \
  --resource-group myResourceGroup \
  --settings AZURE_APP_CONFIG_LABEL="production"

# Set Key Vault URL (for direct Key Vault access)
az webapp config appsettings set \
  --name myWebApp \
  --resource-group myResourceGroup \
  --settings AZURE_KEY_VAULT_URL="https://myKeyVault.vault.azure.net/"
```

## Local Development Setup

For local development without Azure App Configuration:

### Option 1: Use Environment Variables

```bash
# Database configuration
export DB_DRIVER="com.mysql.cj.jdbc.Driver"
export DB_HOST="jdbc:mysql://localhost"
export DB_PORT="3306"
export DB_NAME="onlinebookstore"
export DB_USERNAME="root"
export DB_PASSWORD="password"

# Redis configuration (optional)
export REDIS_HOST="localhost"
export REDIS_PORT="6379"
export REDIS_SSL_ENABLED="false"
```

### Option 2: Use Azure App Configuration with Connection String

```bash
# Get connection string from Azure Portal or CLI
CONNECTION_STRING=$(az appconfig credential list \
  --name myAppConfig \
  --resource-group myResourceGroup \
  --query "[0].connectionString" \
  --output tsv)

# Set environment variable
export AZURE_APP_CONFIG_CONNECTION_STRING="$CONNECTION_STRING"
export AZURE_APP_CONFIG_LABEL="development"
```

### Option 3: Use Azure CLI Authentication

```bash
# Login to Azure CLI
az login

# Set App Configuration endpoint
export AZURE_APP_CONFIG_ENDPOINT="https://myAppConfig.azconfig.io"
export AZURE_APP_CONFIG_LABEL="development"

# Set Key Vault URL
export AZURE_KEY_VAULT_URL="https://myKeyVault.vault.azure.net/"
```

## Configuration Keys Reference

### Database Configuration

| Key | Description | Example Value |
|-----|-------------|---------------|
| `db.driver` | JDBC driver class name | `com.mysql.cj.jdbc.Driver` |
| `db.host` | Database host URL | `jdbc:mysql://localhost` |
| `db.port` | Database port | `3306` |
| `db.name` | Database name | `onlinebookstore` |
| `db.username` | Database username (Key Vault reference) | `@Microsoft.KeyVault(SecretUri=...)` |
| `db.password` | Database password (Key Vault reference) | `@Microsoft.KeyVault(SecretUri=...)` |

### Azure Key Vault Configuration

| Key | Description | Example Value |
|-----|-------------|---------------|
| `azure.keyvault.url` | Key Vault URL | `https://myKeyVault.vault.azure.net/` |

### Redis Configuration

| Key | Description | Example Value |
|-----|-------------|---------------|
| `redis.host` | Redis host | `myCache.redis.cache.windows.net` |
| `redis.port` | Redis port | `6380` |
| `redis.password` | Redis password (Key Vault reference) | `@Microsoft.KeyVault(SecretUri=...)` |
| `redis.ssl.enabled` | Enable SSL/TLS | `true` |
| `redis.timeout` | Connection timeout (ms) | `2000` |
| `redis.session.ttl` | Session TTL (seconds) | `1800` |

## Environment Labels

Use labels to differentiate configuration across environments:

- `development` - Local development environment
- `staging` - Staging/QA environment
- `production` - Production environment

Set the `AZURE_APP_CONFIG_LABEL` environment variable to select the appropriate configuration.

## Troubleshooting

### Configuration Not Loading

1. **Check environment variables**:
   ```bash
   echo $AZURE_APP_CONFIG_ENDPOINT
   echo $AZURE_APP_CONFIG_LABEL
   ```

2. **Verify Managed Identity has access**:
   ```bash
   az role assignment list \
     --assignee $PRINCIPAL_ID \
     --scope $APPCONFIG_ID
   ```

3. **Check application logs** for initialization messages:
   - "Azure App Configuration initialized successfully"
   - "Azure App Configuration not configured"

### Key Vault References Not Resolving

1. **Verify Key Vault access**:
   ```bash
   az keyvault show-policy \
     --name myKeyVault \
     --object-id $PRINCIPAL_ID
   ```

2. **Check Key Vault reference format**:
   ```
   @Microsoft.KeyVault(SecretUri=https://myKeyVault.vault.azure.net/secrets/db-username)
   ```

3. **Ensure Managed Identity has "Get" and "List" permissions** on Key Vault secrets

### Connection String vs Managed Identity

- **Connection String**: Use for local development only
- **Managed Identity**: Use for production deployments (more secure, no credentials in code)

## Migration Checklist

- [ ] Create Azure App Configuration resource
- [ ] Populate configuration keys in App Configuration
- [ ] Create Azure Key Vault and store credentials
- [ ] Configure Key Vault references in App Configuration
- [ ] Enable Managed Identity for application
- [ ] Grant "App Configuration Data Reader" role to Managed Identity
- [ ] Grant Key Vault access to Managed Identity
- [ ] Set `AZURE_APP_CONFIG_ENDPOINT` environment variable
- [ ] Set `AZURE_APP_CONFIG_LABEL` environment variable
- [ ] Set `AZURE_KEY_VAULT_URL` environment variable
- [ ] Test configuration loading in development environment
- [ ] Deploy to staging and verify configuration
- [ ] Deploy to production and verify configuration

## Additional Resources

- [Azure App Configuration Documentation](https://docs.microsoft.com/azure/azure-app-configuration/)
- [Azure Key Vault Documentation](https://docs.microsoft.com/azure/key-vault/)
- [Azure Managed Identity Documentation](https://docs.microsoft.com/azure/active-directory/managed-identities-azure-resources/)
- [12-Factor App Configuration](https://12factor.net/config)

## Support

For issues or questions, please contact the DevOps team or refer to the Azure documentation.
