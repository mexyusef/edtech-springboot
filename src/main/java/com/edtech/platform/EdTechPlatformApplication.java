package com.edtech.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * EdTech Platform - Complete Learning Management System
 * Built with Spring Boot 3.2 +
 * 
 * Main application class that bootstraps the Spring Boot application
 * with all necessary configurations for the EdTech platform.
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableCaching
@EnableAsync
@EnableScheduling
@EnableTransactionManagement
public class EdTechPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(EdTechPlatformApplication.class, args);
        
        System.out.println("\n" +
            "========================================\n" +
            "🎓 EdTech Platform Started Successfully!\n" +
            "========================================\n" +
            "- API Base URL: http://localhost:8002/api/v1\n" +
            "- API Documentation: http://localhost:8002/swagger-ui.html\n" +
            "- Actuator: http://localhost:8002/actuator\n" +
            "- Built with Spring Boot\n" +
            "========================================\n"
        );
    }
}
