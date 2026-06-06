package com.catalog.discovery;

import com.catalog.model.ClassMetadata;
import com.catalog.model.MethodMetadata;
import com.javaagent.arthas.ArthasManager;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;

/**
 * Multi-Service Discovery Service
 * Supports discovery across multiple microservices simultaneously
 */
@Service
public class MultiServiceDiscoveryService {

    private final ClassDiscoveryService classDiscovery;
    private final MethodDiscoveryService methodDiscovery;
    private final WatchDiscoveryService watchDiscovery;
    private final ExecutorService executorService;

    public MultiServiceDiscoveryService() {
        this.classDiscovery = new ClassDiscoveryService();
        this.methodDiscovery = new MethodDiscoveryService();
        this.watchDiscovery = new WatchDiscoveryService();
        this.executorService = Executors.newFixedThreadPool(10);
    }

    /**
     * Discover all services and create unified CMDB catalog
     * @param patterns Service discovery patterns
     * @param enableWatch Enable watch data collection
     * @param watchLimit Watch capture limit
     * @return Unified CMDB catalog JSON
     */
    public String discoverAllServices(Map<String, String> patterns, boolean enableWatch, int watchLimit) {
        Map<String, ServiceCatalog> catalogs = new ConcurrentHashMap<>();

        // Get all available Java processes
        List<Map<String, String>> processes = getAllJavaProcesses();
        System.out.println("[MultiServiceDiscovery] Found " + processes.size() + " Java processes");

        // Create futures for parallel discovery
        List<Future<ServiceCatalog>> futures = new ArrayList<>();

        for (Map<String, String> process : processes) {
            String pid = process.get("pid");
            String className = process.get("className");

            // Skip system processes
            if (isSystemProcess(className)) {
                continue;
            }

            // Submit discovery task
            Future<ServiceCatalog> future = executorService.submit(() -> {
                return discoverService(pid, className, patterns, enableWatch, watchLimit);
            });

            futures.add(future);
        }

        // Collect results
        for (Future<ServiceCatalog> future : futures) {
            try {
                ServiceCatalog catalog = future.get(60, TimeUnit.SECONDS);
                if (catalog != null && !catalog.getClasses().isEmpty()) {
                    catalogs.put(catalog.getServiceName(), catalog);
                }
            } catch (Exception e) {
                System.err.println("[MultiServiceDiscovery] Error collecting results: " + e.getMessage());
            }
        }

        // Generate unified CMDB JSON
        return generateUnifiedCatalog(catalogs);
    }

    /**
     * Discover a single service
     */
    private ServiceCatalog discoverService(String pid, String className,
                                          Map<String, String> patterns,
                                          boolean enableWatch, int watchLimit) {
        ServiceCatalog catalog = new ServiceCatalog();
        catalog.setServiceName(extractServiceName(className));
        catalog.setPid(pid);
        catalog.setMainClass(className);
        catalog.setDiscoveryTimestamp(System.currentTimeMillis());

        System.out.println("[MultiServiceDiscovery] Discovering service: " + catalog.getServiceName() + " (PID: " + pid + ")");

        try {
            // Attach Arthas if not already attached
            if (!ArthasManager.getActiveSessions().containsKey(pid)) {
                ArthasManager.attachByPid(pid);
            }

            // Discover classes
            String pattern = patterns.getOrDefault(catalog.getServiceName(), "*");
            List<ClassMetadata> classes = classDiscovery.discoverClasses(pattern);
            catalog.setClasses(classes);

            // Discover methods for each class
            List<MethodMetadata> allMethods = new ArrayList<>();
            for (ClassMetadata classMetadata : classes) {
                try {
                    List<MethodMetadata> methods = methodDiscovery.discoverMethods(classMetadata.getClassName());
                    allMethods.addAll(methods);
                    classMetadata.setMethods(methods);

                    // Optionally watch methods
                    if (enableWatch) {
                        for (MethodMetadata method : methods) {
                            try {
                                var snapshots = watchDiscovery.watchMethod(
                                    method.getClassName(),
                                    method.getMethodName(),
                                    watchLimit
                                );
                                method.setWatchSnapshots(snapshots);
                            } catch (Exception e) {
                                // Watch may fail if method is not called
                                System.err.println("[MultiServiceDiscovery] Watch failed for " +
                                    method.getClassName() + "." + method.getMethodName() + ": " + e.getMessage());
                            }
                        }
                    }
                } catch (Exception e) {
                    System.err.println("[MultiServiceDiscovery] Error discovering methods for " +
                        classMetadata.getClassName() + ": " + e.getMessage());
                }
            }

            catalog.setMethods(allMethods);

            System.out.println("[MultiServiceDiscovery] ✓ Discovered " + classes.size() + " classes, " +
                allMethods.size() + " methods for " + catalog.getServiceName());

        } catch (Exception e) {
            System.err.println("[MultiServiceDiscovery] Error discovering service " + catalog.getServiceName() + ": " + e.getMessage());
        }

        return catalog;
    }

    /**
     * Generate unified CMDB catalog JSON
     */
    private String generateUnifiedCatalog(Map<String, ServiceCatalog> catalogs) {
        JSONObject root = new JSONObject();

        root.put("catalogName", "Multi-Service CMDB Discovery");
        root.put("exportTimestamp", System.currentTimeMillis());
        root.put("exportTime", new Date().toString());
        root.put("discoveryCommands", Arrays.asList("sc", "sm", "watch"));
        root.put("serviceCount", catalogs.size());

        // Summary
        JSONObject summary = new JSONObject();
        int totalClasses = 0;
        int totalMethods = 0;
        int totalPackages = new HashSet<String>().size();

        for (ServiceCatalog catalog : catalogs.values()) {
            totalClasses += catalog.getClasses().size();
            totalMethods += catalog.getMethods().size();
        }

        summary.put("totalClasses", totalClasses);
        summary.put("totalMethods", totalMethods);
        summary.put("serviceCount", catalogs.size());
        root.put("summary", summary);

        // Services array
        JSONArray servicesArray = new JSONArray();
        for (ServiceCatalog catalog : catalogs.values()) {
            servicesArray.put(new JSONObject(catalog.toJson()));
        }
        root.put("services", servicesArray);

        // Service names
        root.put("serviceNames", new ArrayList<>(catalogs.keySet()));

        return root.toString(2); // Pretty print
    }

    /**
     * Get all Java processes
     */
    private List<Map<String, String>> getAllJavaProcesses() {
        List<Map<String, String>> processes = new ArrayList<>();
        try {
            processes = ArthasManager.listJavaProcesses();
        } catch (Exception e) {
            System.err.println("[MultiServiceDiscovery] Error getting Java processes: " + e.getMessage());
        }
        return processes;
    }

    /**
     * Check if process is a system process
     */
    private boolean isSystemProcess(String className) {
        if (className == null) return true;
        return className.contains("jps") ||
               className.contains("arthas-boot") ||
               className.contains("GradleDaemon") ||
               className.contains("Maven") ||
               className.contains("org.eclipse") ||
               className.contains("org.codehaus") ||
               className.contains("javaagent") && !className.contains("test");
    }

    /**
     * Extract service name from class name
     */
    private String extractServiceName(String className) {
        if (className == null || className.isEmpty()) {
            return "unknown-service";
        }

        // Extract service name from patterns like:
        // - com.test.service.test1.Test1Application -> test1-service
        // - com.example.user.UserApplication -> user-service
        // - org.company.order.OrderService -> order-service

        String[] parts = className.split("\\.");
        for (String part : parts) {
            if (part.matches(".*[Ss]ervice.*") || part.matches(".*[Aa]pplication.*")) {
                String serviceName = part.toLowerCase()
                    .replace("application", "")
                    .replace("service", "")
                    .replace("-", "");
                return serviceName + "-service";
            }
        }

        // Fallback: use package name
        if (parts.length >= 3) {
            return parts[parts.length - 2].toLowerCase() + "-service";
        }

        return "unknown-service";
    }

    /**
     * Export unified catalog to file
     */
    public String exportToFile(String json, String outputDir) {
        try {
            java.io.File dir = new java.io.File(outputDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

            String filename = outputDir + "/multi_service_cmdb_" + timestamp + ".json";

            try (java.io.FileWriter writer = new java.io.FileWriter(filename)) {
                writer.write(json);
            }

            System.out.println("[MultiServiceDiscovery] Exported unified catalog to: " + filename);
            return filename;

        } catch (Exception e) {
            System.err.println("[MultiServiceDiscovery] Error exporting to file: " + e.getMessage());
            return null;
        }
    }

    /**
     * Service Catalog inner class
     */
    public static class ServiceCatalog {
        private String serviceName;
        private String pid;
        private String mainClass;
        private long discoveryTimestamp;
        private List<ClassMetadata> classes = new ArrayList<>();
        private List<MethodMetadata> methods = new ArrayList<>();

        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }

        public String getPid() { return pid; }
        public void setPid(String pid) { this.pid = pid; }

        public String getMainClass() { return mainClass; }
        public void setMainClass(String mainClass) { this.mainClass = mainClass; }

        public long getDiscoveryTimestamp() { return discoveryTimestamp; }
        public void setDiscoveryTimestamp(long discoveryTimestamp) { this.discoveryTimestamp = discoveryTimestamp; }

        public List<ClassMetadata> getClasses() { return classes; }
        public void setClasses(List<ClassMetadata> classes) { this.classes = classes; }

        public List<MethodMetadata> getMethods() { return methods; }
        public void setMethods(List<MethodMetadata> methods) { this.methods = methods; }

        public String toJson() {
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"serviceName\":\"").append(serviceName).append("\",");
            json.append("\"pid\":\"").append(pid).append("\",");
            json.append("\"mainClass\":\"").append(mainClass).append("\",");
            json.append("\"discoveryTimestamp\":").append(discoveryTimestamp).append(",");
            json.append("\"classCount\":").append(classes.size()).append(",");
            json.append("\"methodCount\":").append(methods.size()).append(",");
            json.append("\"classes\":[");

            for (int i = 0; i < classes.size(); i++) {
                if (i > 0) json.append(",");
                json.append(classes.get(i).toJson());
            }
            json.append("],");
            json.append("\"methods\":[");

            for (int i = 0; i < methods.size(); i++) {
                if (i > 0) json.append(",");
                json.append(methods.get(i).toJson());
            }
            json.append("]");
            json.append("}");
            return json.toString();
        }
    }
}
