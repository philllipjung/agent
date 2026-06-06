package com.catalog.discovery;

import com.catalog.model.ClassMetadata;
import com.catalog.model.MethodMetadata;
import com.catalog.model.WatchSnapshot;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Catalog Export Service
 * Exports discovered CMDB data to various formats (JSON, File)
 */
@Service
public class CatalogExporter {

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    /**
     * Export catalog data as JSON
     */
    public String exportToJson(String catalogName, List<ClassMetadata> classes, List<MethodMetadata> methods) {
        Map<String, Object> catalog = new LinkedHashMap<>();
        catalog.put("catalogName", catalogName);
        catalog.put("exportTimestamp", Instant.now().toEpochMilli());
        catalog.put("exportTime", dateFormatter.format(Instant.now()));
        catalog.put("classCount", classes.size());
        catalog.put("methodCount", methods.size());

        // Classes section
        List<Map<String, Object>> classesData = new ArrayList<>();
        for (ClassMetadata metadata : classes) {
            Map<String, Object> classMap = convertClassToMap(metadata);
            classesData.add(classMap);
        }
        catalog.put("classes", classesData);

        // Methods section
        List<Map<String, Object>> methodsData = new ArrayList<>();
        for (MethodMetadata metadata : methods) {
            Map<String, Object> methodMap = convertMethodToMap(metadata);
            methodsData.add(methodMap);
        }
        catalog.put("methods", methodsData);

        // Convert to JSON
        return toJsonString(catalog);
    }

    /**
     * Export catalog data to file
     */
    public String exportToFile(String catalogName, List<ClassMetadata> classes, List<MethodMetadata> methods, String outputDir) {
        String json = exportToJson(catalogName, classes, methods);

        // Create output directory if needed
        File dir = new File(outputDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // Generate filename with timestamp
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
            .withZone(ZoneId.systemDefault())
            .format(Instant.now());

        String filename = String.format("%s/catalog_%s.json", outputDir, timestamp);

        try (FileWriter writer = new FileWriter(filename)) {
            writer.write(json);
            System.out.println("[CatalogExporter] Exported catalog to: " + filename);
            return filename;
        } catch (IOException e) {
            System.err.println("[CatalogExporter] Error writing to file: " + e.getMessage());
            return null;
        }
    }

    /**
     * Convert ClassMetadata to Map
     */
    private Map<String, Object> convertClassToMap(ClassMetadata metadata) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("className", metadata.getClassName());
        map.put("packagePath", metadata.getPackagePath());
        map.put("classLoader", metadata.getClassLoader());
        map.put("superClass", metadata.getSuperClass());
        map.put("sourceFile", metadata.getSourceFile());
        map.put("isInterface", metadata.isInterface());
        map.put("isEnum", metadata.isEnum());
        map.put("isAnnotation", metadata.isAnnotation());
        map.put("methodCount", metadata.getMethods().size());
        map.put("interfaceCount", metadata.getInterfaces().size());
        map.put("annotationCount", metadata.getAnnotations().size());
        map.put("discoveryTimestamp", metadata.getDiscoveryTimestamp());

        // Add methods if available
        if (!metadata.getMethods().isEmpty()) {
            List<Map<String, Object>> methods = new ArrayList<>();
            for (MethodMetadata method : metadata.getMethods()) {
                methods.add(convertMethodToMap(method));
            }
            map.put("methods", methods);
        }

        // Add interfaces
        if (!metadata.getInterfaces().isEmpty()) {
            map.put("interfaces", metadata.getInterfaces());
        }

        // Add annotations
        if (!metadata.getAnnotations().isEmpty()) {
            map.put("annotations", metadata.getAnnotations());
        }

        return map;
    }

    /**
     * Convert MethodMetadata to Map
     */
    private Map<String, Object> convertMethodToMap(MethodMetadata metadata) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("methodName", metadata.getMethodName());
        map.put("className", metadata.getClassName());
        map.put("returnType", metadata.getReturnType());
        map.put("parameterCount", metadata.getParameters().size());
        map.put("annotationCount", metadata.getAnnotations().size());
        map.put("exceptionCount", metadata.getExceptions().size());
        map.put("isStatic", metadata.isStatic());
        map.put("isPublic", metadata.isPublic());
        map.put("isConstructor", metadata.isConstructor());
        map.put("lineNumber", metadata.getLineNumber());
        map.put("watchSnapshotCount", metadata.getWatchSnapshots().size());
        map.put("discoveryTimestamp", metadata.getDiscoveryTimestamp());

        // Add parameters
        if (!metadata.getParameters().isEmpty()) {
            List<Map<String, Object>> parameters = new ArrayList<>();
            for (com.catalog.model.ParameterMetadata param : metadata.getParameters()) {
                Map<String, Object> paramMap = new LinkedHashMap<>();
                paramMap.put("index", param.getIndex());
                paramMap.put("type", param.getType());
                paramMap.put("name", param.getName());
                paramMap.put("genericType", param.getGenericType());
                paramMap.put("isFinal", param.isFinal());
                paramMap.put("isVarArgs", param.isVarArgs());
                parameters.add(paramMap);
            }
            map.put("parameters", parameters);
        }

        // Add watch snapshots
        if (!metadata.getWatchSnapshots().isEmpty()) {
            List<Map<String, Object>> snapshots = new ArrayList<>();
            for (WatchSnapshot snapshot : metadata.getWatchSnapshots()) {
                snapshots.add(convertWatchSnapshotToMap(snapshot));
            }
            map.put("watchSnapshots", snapshots);
        }

        // Add annotations
        if (!metadata.getAnnotations().isEmpty()) {
            map.put("annotations", metadata.getAnnotations());
        }

        // Add exceptions
        if (!metadata.getExceptions().isEmpty()) {
            map.put("exceptions", metadata.getExceptions());
        }

        return map;
    }

    /**
     * Convert WatchSnapshot to Map
     */
    private Map<String, Object> convertWatchSnapshotToMap(WatchSnapshot snapshot) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("timestamp", snapshot.getTimestamp());
        map.put("threadName", snapshot.getThreadName());
        map.put("threadId", snapshot.getThreadId());
        map.put("className", snapshot.getClassName());
        map.put("methodName", snapshot.getMethodName());
        map.put("lineNumber", snapshot.getLineNumber());
        map.put("executionTime", snapshot.getExecutionTime());
        map.put("parameterCount", snapshot.getParameters().size());

        // Add parameters
        if (!snapshot.getParameters().isEmpty()) {
            map.put("parameters", snapshot.getParameters());
        }

        // Add return value
        if (snapshot.getReturnValue() != null) {
            map.put("returnValue", snapshot.getReturnValue().toString());
        }

        // Add exception
        if (snapshot.getException() != null) {
            map.put("exception", snapshot.getException().toString());
        }

        return map;
    }

    /**
     * Convert Map to JSON string
     */
    private String toJsonString(Map<String, Object> data) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");

        List<Map.Entry<String, Object>> entries = new ArrayList<>(data.entrySet());
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<String, Object> entry = entries.get(i);
            json.append("  ").append(quote(entry.getKey())).append(": ");

            Object value = entry.getValue();
            if (value instanceof Map) {
                json.append(mapToJson((Map<String, Object>) value, 2));
            } else if (value instanceof List) {
                json.append(listToJson((List<?>) value, 2));
            } else if (value instanceof String) {
                json.append(quote((String) value));
            } else if (value instanceof Number) {
                json.append(value);
            } else if (value instanceof Boolean) {
                json.append(value);
            } else {
                json.append(quote(value.toString()));
            }

            if (i < entries.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }

        json.append("}");
        return json.toString();
    }

    /**
     * Convert nested Map to JSON string
     */
    private String mapToJson(Map<String, Object> map, int indent) {
        StringBuilder json = new StringBuilder();
        String spaces = " ".repeat(indent);

        json.append("{\n");
        List<Map.Entry<String, Object>> entries = new ArrayList<>(map.entrySet());
        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<String, Object> entry = entries.get(i);
            json.append(spaces).append("  ").append(quote(entry.getKey())).append(": ");

            Object value = entry.getValue();
            if (value instanceof Map) {
                json.append(mapToJson((Map<String, Object>) value, indent + 2));
            } else if (value instanceof List) {
                json.append(listToJson((List<?>) value, indent + 2));
            } else if (value instanceof String) {
                json.append(quote((String) value));
            } else if (value instanceof Number) {
                json.append(value);
            } else if (value instanceof Boolean) {
                json.append(value);
            } else {
                json.append(quote(value.toString()));
            }

            if (i < entries.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }
        json.append(spaces).append("}");

        return json.toString();
    }

    /**
     * Convert List to JSON string
     */
    private String listToJson(List<?> list, int indent) {
        StringBuilder json = new StringBuilder();
        String spaces = " ".repeat(indent);

        json.append("[\n");
        for (int i = 0; i < list.size(); i++) {
            Object item = list.get(i);
            json.append(spaces).append("  ");

            if (item instanceof Map) {
                json.append(mapToJson((Map<String, Object>) item, indent + 2));
            } else if (item instanceof List) {
                json.append(listToJson((List<?>) item, indent + 2));
            } else if (item instanceof String) {
                json.append(quote((String) item));
            } else if (item instanceof Number) {
                json.append(item);
            } else if (item instanceof Boolean) {
                json.append(item);
            } else {
                json.append(quote(item.toString()));
            }

            if (i < list.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }
        json.append(spaces).append("]");

        return json.toString();
    }

    /**
     * Quote a string for JSON
     */
    private String quote(String str) {
        if (str == null) {
            return "null";
        }
        return "\"" + str.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
