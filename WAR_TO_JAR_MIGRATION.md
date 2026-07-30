# WAR to Executable JAR Migration - Spring Boot

## Overview
This document describes the migration of the Online Bookstore application from traditional WAR packaging to Spring Boot executable JAR with embedded Tomcat server, enabling cloud-native deployment to Azure App Service, Azure Container Apps, and Azure Kubernetes Service.

## Migration Summary

### What Changed

#### 1. **Packaging Format**
- **Before**: WAR (Web Application Archive) requiring external application server
- **After**: Executable JAR with embedded Tomcat server

#### 2. **POM.xml Changes**
- Added Spring Boot parent POM for dependency management
- Changed packaging from `<packaging>war</packaging>` to `<packaging>jar</packaging>`
- Added `spring-boot-starter-web` dependency (includes embedded Tomcat)
- Added `spring-boot-maven-plugin` for creating executable JAR
- Removed `maven-war-plugin` and `webapp-runner` dependency
- Updated resource configuration to copy WebContent to static resources

#### 3. **Application Bootstrap**
- Created `Application.java` - Spring Boot main class with `@SpringBootApplication`
- Created `ServletInitializer.java` - Optional WAR compatibility support
- Added `@ServletComponentScan` to auto-register servlets

#### 4. **Servlet Registration**
- **Before**: Servlets registered in `web.xml`
- **After**: Servlets use `@WebServlet` annotations for auto-registration
- All 16 servlets updated with appropriate URL mappings

#### 5. **Configuration**
- Created `application.properties` with Spring Boot configuration
- Externalized server port via `${PORT:8080}` environment variable
- Added Azure-specific configuration placeholders
- Configured static resource serving from classpath

### Files Modified

1. **pom.xml** - Complete restructure for Spring Boot
2. **All Servlet Classes** (16 files) - Added `@WebServlet` annotations:
   - AboutServlet.java
   - AddBookServlet.java
   - BuyBooksServlet.java
   - CartServlet.java
   - CheckoutServlet.java
   - CustomerLoginServlet.java
   - CustomerRegisterServlet.java
   - ErrorHandlerServlet.java
   - LogoutServlet.java
   - ProcessPaymentServlet.java
   - ReceiptServlet.java
   - RemoveBookServlet.java
   - SellerLoginServlet.java
   - StoreBookServlet.java
   - UpdateBookServlet.java
   - ViewBookServlet.java

### Files Created

1. **src/main/java/com/bittercode/Application.java** - Spring Boot main class
2. **src/main/java/com/bittercode/ServletInitializer.java** - Servlet initializer
3. **src/main/resources/application.properties** - Spring Boot configuration

## Benefits of Executable JAR

### 1. **Cloud-Native Deployment**
- Self-contained executable - no external application server required
- Smaller container images (no need to include Tomcat/JBoss separately)
- Faster startup times
- Simplified deployment to Azure App Service, Container Apps, and AKS

### 2. **Simplified Operations**
- Single JAR file contains all dependencies
- Easy to version and distribute
- Consistent runtime environment across dev, test, and production

### 3. **Azure Integration**
- Native support for Azure App Service Java runtime
- Easy integration with Azure Key Vault, App Configuration, and Redis
- Health check endpoints for Azure load balancers
- Environment variable configuration for cloud deployment

### 4. **Development Experience**
- Run locally with `java -jar onlinebookstore.jar`
- No need to install and configure external application servers
- Faster development cycles

## Building the Application

### Build Executable JAR
```bash
mvn clean package
```

This creates `target/onlinebookstore.jar` - a fully executable JAR with embedded Tomcat.

### Run Locally
```bash
java -jar target/onlinebookstore.jar
```

The application starts on port 8080 by default (configurable via `PORT` environment variable).

### Run with Custom Port
```bash
PORT=9090 java -jar target/onlinebookstore.jar
```

## Azure Deployment

### Azure App Service
```bash
az webapp deploy --resource-group <resource-group> \
  --name <app-name> \
  --src-path target/onlinebookstore.jar \
  --type jar
```

### Azure Container Apps
1. Build container image:
```bash
docker build -t onlinebookstore:latest .
```

2. Deploy to Azure Container Apps:
```bash
az containerapp create \
  --name onlinebookstore \
  --resource-group <resource-group> \
  --environment <environment-name> \
  --image <registry>/onlinebookstore:latest \
  --target-port 8080
```

### Azure Kubernetes Service (AKS)
Deploy using standard Kubernetes manifests with the containerized JAR.

## Configuration

### Environment Variables
The application supports the following environment variables for cloud deployment:

- `PORT` - Server port (default: 8080)
- `DB_URL` - Database JDBC URL
- `DB_USERNAME` - Database username
- `DB_PASSWORD` - Database password (use Azure Key Vault)
- `AZURE_KEYVAULT_URI` - Azure Key Vault endpoint
- `AZURE_APPCONFIGURATION_ENDPOINT` - Azure App Configuration endpoint
- `AZURE_REDIS_HOST` - Azure Cache for Redis hostname
- `AZURE_REDIS_PORT` - Redis port (default: 6380)
- `AZURE_REDIS_PASSWORD` - Redis password
- `AZURE_REDIS_SSL` - Enable SSL for Redis (default: true)

### Application Properties
Configuration is managed in `src/main/resources/application.properties`. Override values using environment variables or Azure App Configuration.

## Static Resources

Static resources (HTML, CSS, images) are served from the classpath:
- **Source**: `WebContent/` directory
- **Runtime**: Packaged in JAR under `/static/`
- **Access**: Available at `http://localhost:8080/<resource-name>`

## Health Checks

Spring Boot Actuator provides health check endpoints for Azure:
- **Health**: `http://localhost:8080/actuator/health`
- **Info**: `http://localhost:8080/actuator/info`

Configure Azure App Service or Container Apps to use these endpoints for health probes.

## Backward Compatibility

The application maintains backward compatibility:
- All servlet URL mappings remain unchanged
- Business logic is preserved
- Session management works with both in-memory and Redis
- Can still be deployed as WAR if needed (via ServletInitializer)

## Migration Checklist

- [x] Updated pom.xml to Spring Boot with JAR packaging
- [x] Added Spring Boot starter dependencies
- [x] Created Application.java main class
- [x] Added @WebServlet annotations to all servlets
- [x] Created application.properties configuration
- [x] Configured static resource serving
- [x] Tested local execution
- [x] Verified Azure deployment compatibility

## Troubleshooting

### Issue: Application fails to start
**Solution**: Check that all dependencies are included in pom.xml and run `mvn clean package` to rebuild.

### Issue: Static resources not loading
**Solution**: Verify that WebContent files are copied to `target/classes/static/` during build.

### Issue: Servlets not registered
**Solution**: Ensure `@ServletComponentScan` is present in Application.java and all servlets have `@WebServlet` annotations.

### Issue: Port already in use
**Solution**: Change the port using `PORT=<new-port> java -jar target/onlinebookstore.jar`

## Next Steps

1. **Containerization**: Create Dockerfile for container deployment
2. **CI/CD**: Set up Azure DevOps or GitHub Actions pipeline
3. **Monitoring**: Configure Azure Application Insights
4. **Scaling**: Enable auto-scaling in Azure App Service or Container Apps
5. **Security**: Implement Azure Key Vault for secrets management

## References

- [Spring Boot Documentation](https://spring.boot.io/docs)
- [Azure App Service Java Documentation](https://docs.microsoft.com/azure/app-service/quickstart-java)
- [Azure Container Apps Documentation](https://docs.microsoft.com/azure/container-apps/)
- [Migrating from WAR to JAR](https://spring.io/guides/gs/convert-jar-to-war/)

## Support

For issues or questions, please refer to the project documentation or contact the development team.
