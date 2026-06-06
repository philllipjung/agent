package com.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Catalog Discovery Service Application
 * CMDB catalog discovery using Arthas sc, sm, watch commands
 */
@SpringBootApplication
public class CatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
        System.out.println("\n" +
            "================================================\n" +
            "Catalog Discovery Service Started\n" +
            "================================================\n" +
            "Available Endpoints:\n" +
            "- GET  /api/catalog/health\n" +
            "- GET  /api/catalog/classes?pattern=com.test.*\n" +
            "- GET  /api/catalog/package?packageName=com.test.service\n" +
            "- GET  /api/catalog/methods?className=com.test.MyClass\n" +
            "- POST /api/catalog/watch\n" +
            "- POST /api/catalog/discover\n" +
            "- POST /api/catalog/export\n" +
            "================================================\n" +
            "Using Arthas commands: sc, sm, watch\n" +
            "Output format: JSON\n" +
            "================================================\n");
    }
}
