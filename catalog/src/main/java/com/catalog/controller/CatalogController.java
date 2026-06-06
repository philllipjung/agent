package com.catalog.controller;

import com.catalog.discovery.CatalogExporter;
import com.catalog.discovery.ClassDiscoveryService;
import com.catalog.discovery.MethodDiscoveryService;
import com.catalog.discovery.WatchDiscoveryService;
import com.catalog.discovery.MultiServiceDiscoveryService;
import com.catalog.model.ClassMetadata;
import com.catalog.model.MethodMetadata;
import com.catalog.model.WatchSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Catalog Discovery REST Controller
 * Provides CMDB catalog discovery endpoints using Arthas sc, sm, watch
 */
@RestController
@RequestMapping("/api/catalog")
@CrossOrigin(origins = "*")
public class CatalogController {

    @Autowired
    private ClassDiscoveryService classDiscoveryService;

    @Autowired
    private MethodDiscoveryService methodDiscoveryService;

    @Autowired
    private WatchDiscoveryService watchDiscoveryService;

    @Autowired
    private CatalogExporter catalogExporter;

    @Autowired
    private MultiServiceDiscoveryService multiServiceDiscovery;

    /**
     * Discover classes matching a pattern
     * GET /api/catalog/classes?pattern=com.test.*
     */
    @GetMapping("/classes")
    public Map<String, Object> discoverClasses(@RequestParam("pattern") String pattern) {
        try {
            List<ClassMetadata> classes = classDiscoveryService.discoverClasses(pattern);

            return Map.of(
                "success", true,
                "pattern", pattern,
                "classCount", classes.size(),
                "classes", classes,
                "json", classDiscoveryService.toJson(classes)
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "pattern", pattern
            );
        }
    }

    /**
     * Discover all classes in a package
     * GET /api/catalog/package?packageName=com.test.service
     */
    @GetMapping("/package")
    public Map<String, Object> discoverPackage(@RequestParam("packageName") String packageName) {
        try {
            List<ClassMetadata> classes = classDiscoveryService.discoverPackage(packageName);

            return Map.of(
                "success", true,
                "packageName", packageName,
                "classCount", classes.size(),
                "classes", classes,
                "json", classDiscoveryService.toJson(classes)
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "packageName", packageName
            );
        }
    }

    /**
     * Discover methods in a class
     * GET /api/catalog/methods?className=com.test.service.test1.controller.Test1Controller
     */
    @GetMapping("/methods")
    public Map<String, Object> discoverMethods(
        @RequestParam("className") String className,
        @RequestParam(value = "methodPattern", defaultValue = "*") String methodPattern
    ) {
        try {
            List<MethodMetadata> methods = methodDiscoveryService.discoverMethods(className, methodPattern);

            return Map.of(
                "success", true,
                "className", className,
                "methodPattern", methodPattern,
                "methodCount", methods.size(),
                "methods", methods,
                "json", methodDiscoveryService.toJson(methods)
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "className", className
            );
        }
    }

    /**
     * Watch a method and capture runtime data
     * POST /api/catalog/watch
     * Body: {"className": "com.test...", "methodName": "test1", "limit": 1}
     */
    @PostMapping("/watch")
    public Map<String, Object> watchMethod(@RequestBody WatchRequest request) {
        try {
            List<WatchSnapshot> snapshots = watchDiscoveryService.watchMethod(
                request.getClassName(),
                request.getMethodName(),
                request.getLimit()
            );

            return Map.of(
                "success", true,
                "className", request.getClassName(),
                "methodName", request.getMethodName(),
                "snapshotCount", snapshots.size(),
                "snapshots", snapshots,
                "json", watchDiscoveryService.toJson(snapshots)
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "className", request.getClassName(),
                "methodName", request.getMethodName()
            );
        }
    }

    /**
     * Discover classes, methods, and watch data (full catalog)
     * POST /api/catalog/discover
     * Body: {"pattern": "com.test.*", "watch": true, "limit": 1}
     */
    @PostMapping("/discover")
    public Map<String, Object> discoverCatalog(@RequestBody DiscoverRequest request) {
        try {
            // Discover classes
            List<ClassMetadata> classes = classDiscoveryService.discoverClasses(request.getPattern());

            // Discover methods for each class
            List<MethodMetadata> allMethods = new java.util.ArrayList<>();
            for (ClassMetadata classMetadata : classes) {
                List<MethodMetadata> methods = methodDiscoveryService.discoverMethods(
                    classMetadata.getClassName(),
                    request.getMethodPattern() != null ? request.getMethodPattern() : "*"
                );
                allMethods.addAll(methods);
                classMetadata.setMethods(methods);
            }

            // Optionally watch methods
            if (request.isWatch() && request.getLimit() > 0) {
                for (MethodMetadata method : allMethods) {
                    try {
                        List<WatchSnapshot> snapshots = watchDiscoveryService.watchMethod(
                            method.getClassName(),
                            method.getMethodName(),
                            request.getLimit()
                        );
                        method.setWatchSnapshots(snapshots);
                    } catch (Exception e) {
                        System.err.println("[CatalogController] Failed to watch method: " + e.getMessage());
                    }
                }
            }

            // Export to JSON
            String json = catalogExporter.exportToJson(
                request.getCatalogName() != null ? request.getCatalogName() : "catalog",
                classes,
                allMethods
            );

            return Map.of(
                "success", true,
                "catalogName", request.getCatalogName() != null ? request.getCatalogName() : "catalog",
                "pattern", request.getPattern(),
                "classCount", classes.size(),
                "methodCount", allMethods.size(),
                "classes", classes,
                "methods", allMethods,
                "json", json
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "pattern", request.getPattern()
            );
        }
    }

    /**
     * Export catalog to file
     * POST /api/catalog/export
     * Body: {"pattern": "com.test.*", "outputDir": "./catalog/output"}
     */
    @PostMapping("/export")
    public Map<String, Object> exportCatalog(@RequestBody ExportRequest request) {
        try {
            // Discover classes
            List<ClassMetadata> classes = classDiscoveryService.discoverClasses(request.getPattern());

            // Discover methods for each class
            List<MethodMetadata> allMethods = new java.util.ArrayList<>();
            for (ClassMetadata classMetadata : classes) {
                List<MethodMetadata> methods = methodDiscoveryService.discoverMethods(classMetadata.getClassName());
                allMethods.addAll(methods);
                classMetadata.setMethods(methods);
            }

            // Export to file
            String filename = catalogExporter.exportToFile(
                request.getCatalogName() != null ? request.getCatalogName() : "catalog",
                classes,
                allMethods,
                request.getOutputDir() != null ? request.getOutputDir() : "./catalog/output"
            );

            if (filename != null) {
                return Map.of(
                    "success", true,
                    "catalogName", request.getCatalogName() != null ? request.getCatalogName() : "catalog",
                    "pattern", request.getPattern(),
                    "classCount", classes.size(),
                    "methodCount", allMethods.size(),
                    "filename", filename,
                    "fileExists", new File(filename).exists()
                );
            } else {
                return Map.of(
                    "success", false,
                    "error", "Failed to export catalog"
                );
            }
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "pattern", request.getPattern()
            );
        }
    }

    /**
     * Discover all running microservices
     * POST /api/catalog/discover-all
     * Body: {"enableWatch": true, "watchLimit": 1}
     */
    @PostMapping("/discover-all")
    public Map<String, Object> discoverAllServices(@RequestBody DiscoverAllRequest request) {
        try {
            // Default patterns for common service packages
            Map<String, String> patterns = new HashMap<>();
            patterns.put("test1-service", "com.test.service.test1.*");
            patterns.put("test2-service", "com.test.service.test2.*");
            patterns.put("user-service", "com.example.user.*");
            patterns.put("order-service", "com.example.order.*");
            patterns.put("default", "*");

            // Discover all services
            String json = multiServiceDiscovery.discoverAllServices(
                patterns,
                request.isEnableWatch(),
                request.getWatchLimit()
            );

            return Map.of(
                "success", true,
                "message", "Discovered all running microservices",
                "json", json
            );
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage()
            );
        }
    }

    /**
     * Export all services to file
     * POST /api/catalog/export-all
     * Body: {"enableWatch": false, "outputDir": "./catalog/output"}
     */
    @PostMapping("/export-all")
    public Map<String, Object> exportAllServices(@RequestBody ExportAllRequest request) {
        try {
            Map<String, String> patterns = new HashMap<>();
            patterns.put("default", "*");

            String json = multiServiceDiscovery.discoverAllServices(
                patterns,
                request.isEnableWatch(),
                0 // No watch for export
            );

            String filename = multiServiceDiscovery.exportToFile(
                json,
                request.getOutputDir() != null ? request.getOutputDir() : "./catalog/output"
            );

            if (filename != null) {
                return Map.of(
                    "success", true,
                    "message", "Exported all services to CMDB catalog",
                    "filename", filename
                );
            } else {
                return Map.of(
                    "success", false,
                    "error", "Failed to export catalog"
                );
            }
        } catch (Exception e) {
            return Map.of(
                "success", false,
                "error", e.getMessage()
            );
        }
    }

    /**
     * Health check
     * GET /api/catalog/health
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "service", "Catalog Discovery Service",
            "features", List.of("sc (class discovery)", "sm (method discovery)", "watch (runtime data)", "multi-service support")
        );
    }

    // Request DTOs
    public static class WatchRequest {
        private String className;
        private String methodName;
        private int limit = 1;

        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }

        public String getMethodName() { return methodName; }
        public void setMethodName(String methodName) { this.methodName = methodName; }

        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
    }

    public static class DiscoverRequest {
        private String catalogName = "catalog";
        private String pattern = "*";
        private String methodPattern = "*";
        private boolean watch = false;
        private int limit = 1;

        public String getCatalogName() { return catalogName; }
        public void setCatalogName(String catalogName) { this.catalogName = catalogName; }

        public String getPattern() { return pattern; }
        public void setPattern(String pattern) { this.pattern = pattern; }

        public String getMethodPattern() { return methodPattern; }
        public void setMethodPattern(String methodPattern) { this.methodPattern = methodPattern; }

        public boolean isWatch() { return watch; }
        public void setWatch(boolean watch) { this.watch = watch; }

        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
    }

    public static class ExportRequest {
        private String catalogName = "catalog";
        private String pattern = "*";
        private String outputDir = "./catalog/output";

        public String getCatalogName() { return catalogName; }
        public void setCatalogName(String catalogName) { this.catalogName = catalogName; }

        public String getPattern() { return pattern; }
        public void setPattern(String pattern) { this.pattern = pattern; }

        public String getOutputDir() { return outputDir; }
        public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    }

    public static class DiscoverAllRequest {
        private boolean enableWatch = false;
        private int watchLimit = 1;

        public boolean isEnableWatch() { return enableWatch; }
        public void setEnableWatch(boolean enableWatch) { this.enableWatch = enableWatch; }

        public int getWatchLimit() { return watchLimit; }
        public void setWatchLimit(int watchLimit) { this.watchLimit = watchLimit; }
    }

    public static class ExportAllRequest {
        private boolean enableWatch = false;
        private String outputDir = "./catalog/output";

        public boolean isEnableWatch() { return enableWatch; }
        public void setEnableWatch(boolean enableWatch) { this.enableWatch = enableWatch; }

        public String getOutputDir() { return outputDir; }
        public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    }
}
