# Azure Key Vault Integration for Secure Secret Management

## Overview

This application has been configured to use **Azure Key Vault** with **Managed Identity** for secure, centralized secret management. All sensitive credentials (database passwords, API keys, etc.) are externalized from the codebase and stored securely in Azure Key Vault.

## Security Benefits

✅ **No hardcoded credentials** in source code or configuration files
✅ **Centralized secret management** with Azure Key Vault
✅ **Managed Identity authentication** - no credentials needed in code
✅ **Audit logging** - all secret access is logged in Azure
✅ **Secret rotation** - update secrets without redeploying the application
✅ **Access control** - fine-grained permissions using Azure RBAC

## Prerequisites

1. **Azure Key Vault** - Create a Key Vault in your Azure subscription
2. **Managed Identity** - Enable System-assigned or User-assigned Managed Identity for your Azure App Service or Container App
3. **Key Vault Access Policy** - Grant the Managed Identity "Get" and "List" permissions on secrets

## Azure Setup Steps

### 1. Create Azure Key Vault

```bash
# Create a resource group (if not exists)
az group create --name myResourceGroup --location eastus

# Create Key Vault
az keyvault create \
  --name myKeyVault \
  --resource-group myResourceGroup \
  --location eastus
```

### 2. Store Database Credentials in Key Vault

```bash
# Store database username
az keyvault secret set \
  --vault-name myKeyVault \
  --name db-username \
  --value "your-database-username"

# Store database password
az keyvault secret set \
  --vault-name myKeyVault \
  --name db-password \
  --value "your-database-password"
```

### 3. Enable Managed Identity for Your App

**For Azure App Service:**
```bash
az webapp identity assign \
  --name myAppService \
  --resource-group myResourceGroup
```

**For Azure Container Apps:**
```bash
az containerapp identity assign \
  --name myContainerApp \
  --resource-group myResourceGroup \
  --system-assigned
```

### 4. Grant Key Vault Access to Managed Identity

```bash
# Get the Managed Identity principal ID
PRINCIPAL_ID=$(az webapp identity show \
  --name myAppService \
  --resource-group myResourceGroup \
  --query principalId -o tsv)

# Grant access to Key Vault
az keyvault set-policy \
  --name myKeyVault \
  --object-id $PRINCIPAL_ID \
  --secret-permissions get list
```

### 5. Configure Environment Variables

Set the following environment variable in your Azure App Service or Container App:

```bash
az webapp config appsettings set \
  --name myAppService \
  --resource-group myResourceGroup \
  --settings AZURE_KEY_VAULT_URL="https://myKeyVault.vault.azure.net/"
```

## Environment Variables

| Variable | Required | Description | Example |
|----------|----------|-------------|---------|
| `AZURE_KEY_VAULT_URL` | Yes | URL of your Azure Key Vault | `https://mykeyvault.vault.azure.net/` |
| `DB_USERNAME_SECRET_NAME` | No | Name of username secret in Key Vault | `db-username` (default) |
| `DB_PASSWORD_SECRET_NAME` | No | Name of password secret in Key Vault | `db-password` (default) |
| `DB_USERNAME` | No | Fallback for local development | `root` |
| `DB_PASSWORD` | No | Fallback for local development | `password` |

## Local Development

For local development, you have two options:

### Option 1: Use Azure CLI Authentication (Recommended)

1. Install Azure CLI: https://docs.microsoft.com/en-us/cli/azure/install-azure-cli
2. Login to Azure: `az login`
3. Set environment variable: `export AZURE_KEY_VAULT_URL=https://mykeyvault.vault.azure.net/`
4. The application will use your Azure CLI credentials to access Key Vault

### Option 2: Use Environment Variables (Fallback)

Set environment variables for local development:

```bash
export DB_USERNAME=root
export DB_PASSWORD=password
```

**Note:** Do NOT commit these values to source control.

## How It Works

1. **Application Startup**: The `AzureKeyVaultUtil` class initializes a connection to Azure Key Vault using `DefaultAzureCredential`
2. **Managed Identity**: In Azure environments, `DefaultAzureCredential` automatically uses the Managed Identity
3. **Secret Retrieval**: When database credentials are needed, the application retrieves them from Key Vault
4. **Fallback**: If Key Vault is not configured, the application falls back to environment variables (for local development)

## Code Structure

- **`AzureKeyVaultUtil.java`**: Utility class for retrieving secrets from Azure Key Vault
- **`DatabaseConfig.java`**: Updated to retrieve credentials from Key Vault instead of property files
- **`application.properties`**: Hardcoded credentials removed, replaced with Key Vault configuration

## Security Best Practices

✅ **Never commit credentials** to source control
✅ **Use Managed Identity** in production (no credentials in code)
✅ **Rotate secrets regularly** using Azure Key Vault
✅ **Monitor access** using Azure Key Vault audit logs
✅ **Use separate Key Vaults** for dev/staging/production environments
✅ **Implement least privilege** - grant only necessary permissions

## Troubleshooting

### Error: "Failed to initialize Azure Key Vault"

- Verify `AZURE_KEY_VAULT_URL` environment variable is set correctly
- Check that Managed Identity is enabled for your Azure resource
- Ensure Managed Identity has "Get" and "List" permissions on Key Vault

### Error: "Failed to retrieve secret from Key Vault"

- Verify the secret exists in Key Vault: `az keyvault secret show --vault-name myKeyVault --name db-username`
- Check that the secret name matches the configuration
- Verify Managed Identity has access to the specific secret

### Local Development Issues

- Ensure you're logged in to Azure CLI: `az login`
- Verify you have access to the Key Vault: `az keyvault secret list --vault-name myKeyVault`
- Check that your Azure account has "Get" and "List" permissions on the Key Vault

## Additional Resources

- [Azure Key Vault Documentation](https://docs.microsoft.com/en-us/azure/key-vault/)
- [Managed Identity Documentation](https://docs.microsoft.com/en-us/azure/active-directory/managed-identities-azure-resources/)
- [DefaultAzureCredential Documentation](https://docs.microsoft.com/en-us/java/api/com.azure.identity.defaultazurecredential)
- [Azure SDK for Java](https://docs.microsoft.com/en-us/azure/developer/java/sdk/)

## Support

For issues or questions, please refer to the Azure documentation or contact your Azure administrator.
