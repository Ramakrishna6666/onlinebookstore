package com.bittercode.util;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.security.keyvault.secrets.SecretClient;
import com.azure.security.keyvault.secrets.SecretClientBuilder;
import com.azure.security.keyvault.secrets.models.KeyVaultSecret;

/**
 * Utility class for retrieving secrets from Azure Key Vault using Managed Identity.
 * This class provides secure, centralized secret management for cloud deployments.
 * 
 * Azure Managed Identity is used for authentication, eliminating the need for
 * credentials in code or configuration files.
 * 
 * Prerequisites:
 * - Azure Key Vault must be created and configured
 * - Application's Managed Identity must have "Get" and "List" permissions on Key Vault
 * - AZURE_KEY_VAULT_URL environment variable must be set
 */
public class AzureKeyVaultUtil {

    private static SecretClient secretClient;
    private static boolean keyVaultEnabled = false;

    static {
        initializeKeyVault();
    }

    /**
     * Initialize Azure Key Vault client using Managed Identity.
     * Falls back gracefully if Key Vault is not configured (for local development).
     */
    private static void initializeKeyVault() {
        try {
            String keyVaultUrl = System.getenv("AZURE_KEY_VAULT_URL");
            
            if (keyVaultUrl != null && !keyVaultUrl.isEmpty()) {
                // Create SecretClient using DefaultAzureCredential
                // This automatically uses Managed Identity in Azure environments
                // and falls back to Azure CLI or other credentials for local development
                secretClient = new SecretClientBuilder()
                        .vaultUrl(keyVaultUrl)
                        .credential(new DefaultAzureCredentialBuilder().build())
                        .buildClient();
                
                keyVaultEnabled = true;
                System.out.println("Azure Key Vault initialized successfully: " + keyVaultUrl);
            } else {
                System.out.println("Azure Key Vault URL not configured. Using fallback configuration.");
                keyVaultEnabled = false;
            }
        } catch (Exception e) {
            System.err.println("Failed to initialize Azure Key Vault: " + e.getMessage());
            e.printStackTrace();
            keyVaultEnabled = false;
        }
    }

    /**
     * Retrieve a secret from Azure Key Vault.
     * 
     * @param secretName The name of the secret in Key Vault
     * @return The secret value, or null if not found or Key Vault is not enabled
     */
    public static String getSecret(String secretName) {
        if (!keyVaultEnabled || secretClient == null) {
            return null;
        }

        try {
            KeyVaultSecret secret = secretClient.getSecret(secretName);
            return secret.getValue();
        } catch (Exception e) {
            System.err.println("Failed to retrieve secret '" + secretName + "' from Key Vault: " + e.getMessage());
            return null;
        }
    }

    /**
     * Check if Azure Key Vault is enabled and configured.
     * 
     * @return true if Key Vault is enabled, false otherwise
     */
    public static boolean isKeyVaultEnabled() {
        return keyVaultEnabled;
    }

    /**
     * Retrieve a secret with a fallback value.
     * This is useful for local development where Key Vault may not be available.
     * 
     * @param secretName The name of the secret in Key Vault
     * @param fallbackValue The fallback value to use if Key Vault is not available
     * @return The secret value from Key Vault, or the fallback value
     */
    public static String getSecretWithFallback(String secretName, String fallbackValue) {
        String secretValue = getSecret(secretName);
        return (secretValue != null && !secretValue.isEmpty()) ? secretValue : fallbackValue;
    }
}
