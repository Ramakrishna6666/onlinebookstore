package com.bittercode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.context.annotation.ComponentScan;

/**
 * Spring Boot Application Entry Point
 * 
 * This class bootstraps the Online Bookstore application as a Spring Boot
 * application with embedded Tomcat server, enabling cloud-native deployment
 * to Azure App Service, Azure Container Apps, and Azure Kubernetes Service.
 * 
 * Key Features:
 * - Embedded Tomcat server (no external application server required)
 * - Self-contained executable JAR packaging
 * - Automatic servlet registration via @ServletComponentScan
 * - Cloud-ready configuration with externalized properties
 * - Azure-native integration (Key Vault, App Configuration, Redis)
 * 
 * @author Online Bookstore Team
 * @version 2.0 - Cloud Native Edition
 */
@SpringBootApplication
@ServletComponentScan(basePackages = "servlets")
@ComponentScan(basePackages = {"com.bittercode", "servlets"})
public class Application {

    /**
     * Main entry point for the Spring Boot application
     * 
     * @param args Command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
