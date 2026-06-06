package com.catalog.discovery;

import com.catalog.model.ClassMetadata;
import com.javaagent.arthas.ArthasManager;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Class Discovery Service
 * Uses Arthas 'sc' command to discover and catalog Java classes
 */
@Service
public class ClassDiscoveryService {

    /**
     * Discover classes matching a pattern using Arthas 'sc' command
     * @param pattern Class name pattern (e.g., "com.example.*", "*Controller")
     * @return List of discovered class metadata
     */
    public List<ClassMetadata> discoverClasses(String pattern) {
        List<ClassMetadata> classes = new ArrayList<>();

        try {
            // Execute Arthas sc command
            String result = ArthasManager.searchClass(pattern);

            if (result == null || result.isEmpty()) {
                return classes;
            }

            // Parse Arthas sc output
            List<ClassMetadata> parsed = parseScOutput(result);
            classes.addAll(parsed);

        } catch (Exception e) {
            System.err.println("[ClassDiscoveryService] Error discovering classes: " + e.getMessage());
            e.printStackTrace();
        }

        return classes;
    }

    /**
     * Discover all classes in a package
     * @param packageName Package name (e.g., "com.test.service")
     * @return List of discovered class metadata
     */
    public List<ClassMetadata> discoverPackage(String packageName) {
        // Convert package pattern to Arthas sc pattern
        String pattern = packageName.replace('.', '/') + "/*";
        return discoverClasses(pattern);
    }

    /**
     * Parse Arthas 'sc' command output
     * Input format examples:
     * - com.example.MyClass
     * - com.test.service.test1.controller.Test1Controller
     */
    private List<ClassMetadata> parseScOutput(String scOutput) {
        List<ClassMetadata> classes = new ArrayList<>();

        if (scOutput == null || scOutput.isEmpty()) {
            return classes;
        }

        // Try to parse as JSON first (Arthas HTTP API format)
        if (scOutput.trim().startsWith("{")) {
            return parseScJson(scOutput);
        }

        // Parse plain text format
        String[] lines = scOutput.split("\n");
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() ||
                line.startsWith("ERROR:") ||
                line.startsWith("[") ||
                line.startsWith("Affect") ||
                line.startsWith("KEY") ||
                line.startsWith("---")) {
                continue;
            }

            // Extract class name
            String className = extractClassName(line);
            if (className != null && !className.isEmpty()) {
                ClassMetadata metadata = new ClassMetadata();
                metadata.setClassName(className);

                // Extract additional info if available
                if (line.contains("class-loader:")) {
                    String classLoader = extractValue(line, "class-loader:");
                    metadata.setClassLoader(classLoader);
                }

                classes.add(metadata);
            }
        }

        return classes;
    }

    /**
     * Parse Arthas HTTP API JSON response for sc command
     */
    private List<ClassMetadata> parseScJson(String jsonStr) {
        List<ClassMetadata> classes = new ArrayList<>();

        try {
            JSONObject response = new JSONObject(jsonStr);

            if (response.has("body")) {
                JSONObject body = response.getJSONObject("body");

                if (body.has("results")) {
                    JSONArray results = body.getJSONArray("results");

                    for (int i = 0; i < results.length(); i++) {
                        JSONObject result = results.getJSONObject(i);

                        if (result.has("type") && "class".equals(result.getString("type"))) {
                            String className = result.optString("class", "");
                            if (!className.isEmpty()) {
                                ClassMetadata metadata = new ClassMetadata();
                                metadata.setClassName(className);

                                // Extract class loader info
                                if (result.has("classLoader")) {
                                    metadata.setClassLoader(result.getString("classLoader"));
                                }

                                // Extract other metadata
                                if (result.has("codeSource")) {
                                    metadata.setSourceFile(result.getString("codeSource"));
                                }

                                if (result.has("isInterface")) {
                                    metadata.setInterface(result.getBoolean("isInterface"));
                                }

                                if (result.has("isAnnotation")) {
                                    metadata.setAnnotation(result.getBoolean("isAnnotation"));
                                }

                                if (result.has("isEnum")) {
                                    metadata.setEnum(result.getBoolean("isEnum"));
                                }

                                classes.add(metadata);
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("[ClassDiscoveryService] Error parsing JSON: " + e.getMessage());
            // Fall back to plain text parsing
            return parseScOutput(jsonStr);
        }

        return classes;
    }

    /**
     * Extract class name from Arthas sc output line
     */
    private String extractClassName(String line) {
        // Remove common prefixes
        line = line.replaceAll("^\\s+", "");
        line = line.replaceAll("^\\d+\\s*", ""); // Remove line numbers

        // Extract class name (should contain dots)
        Pattern pattern = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*\\.)+[A-Z][a-zA-Z0-9_]*");
        Matcher matcher = pattern.matcher(line);

        if (matcher.find()) {
            return matcher.group(0);
        }

        // Fallback: return entire line if not empty
        if (!line.isEmpty() && !line.startsWith("ERROR")) {
            return line;
        }

        return null;
    }

    /**
     * Extract value for a key from line
     */
    private String extractValue(String line, String key) {
        int keyIndex = line.indexOf(key);
        if (keyIndex == -1) {
            return "";
        }

        int startIndex = keyIndex + key.length();
        String value = line.substring(startIndex).trim();

        // Remove trailing commas or other separators
        value = value.replaceAll("[,\\s]+$", "");

        return value;
    }

    /**
     * Convert discovered classes to JSON
     */
    public String toJson(List<ClassMetadata> classes) {
        JSONArray jsonArray = new JSONArray();

        for (ClassMetadata metadata : classes) {
            try {
                JSONObject json = new JSONObject(metadata.toJson());
                jsonArray.put(json);
            } catch (Exception e) {
                System.err.println("[ClassDiscoveryService] Error converting to JSON: " + e.getMessage());
            }
        }

        return jsonArray.toString(2); // Pretty print with 2 spaces
    }
}
