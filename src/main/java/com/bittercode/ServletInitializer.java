package com.bittercode;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Servlet Initializer for Spring Boot Application
 * 
 * This class extends SpringBootServletInitializer to support both:
 * 1. Standalone execution as executable JAR with embedded Tomcat
 * 2. Traditional WAR deployment (if needed for legacy compatibility)
 * 
 * Primary deployment mode: Executable JAR with embedded Tomcat
 * This enables cloud-native deployment patterns on Azure.
 * 
 * @author Online Bookstore Team
 * @version 2.0 - Cloud Native Edition
 */
public class ServletInitializer extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(Application.class);
    }
}
