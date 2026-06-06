package com.catalog.discovery;

import com.catalog.model.MethodMetadata;
import com.javaagent.arthas.ArthasManager;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Method Discovery Service
 * Uses Arthas 'sm' command to discover and catalog Java methods
 */
@Service
public class MethodDiscoveryService {

    /**
     * Discover methods in a class using Arthas 'sm' command
     * @param className Full class name
     * @return List of discovered method metadata
     */
    public List<MethodMetadata> discoverMethods(String className) {
        return discoverMethods(className, "*");
    }

    /**
     * Discover methods matching a pattern using Arthas 'sm' command
     * @param className Full class name
     * @param methodPattern Method name pattern (e.g., "get*", "set*")
     * @return List of discovered method metadata
     */
    public List<MethodMetadata> discoverMethods(String className, String methodPattern) {
        List<MethodMetadata> methods = new ArrayList<>();

        try {
            // Execute Arthas sm command
            String result = ArthasManager.searchMethod(className, methodPattern);

            if (result == null || result.isEmpty()) {
                return methods;
            }

            // Parse Arthas sm output
            List<MethodMetadata> parsed = parseSmOutput(result, className);
            methods.addAll(parsed);

        } catch (Exception e) {
            System.err.println("[MethodDiscoveryService] Error discovering methods: " + e.getMessage());
            e.printStackTrace();
        }

        return methods;
    }

    /**
     * Parse Arthas 'sm' command output
     * Input format examples:
     * - public java.lang.String com.example.MyClass.myMethod(java.lang.String)
     * - com.test.service.test1.controller.Test1Controller: test1()
     */
    private List<MethodMetadata> parseSmOutput(String smOutput, String className) {
        List<MethodMetadata> methods = new ArrayList<>();

        if (smOutput == null || smOutput.isEmpty()) {
            return methods;
        }

        // Try to parse as JSON first (Arthas HTTP API format)
        if (smOutput.trim().startsWith("{")) {
            return parseSmJson(smOutput, className);
        }

        // Parse plain text format
        String[] lines = smOutput.split("\n");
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

            MethodMetadata metadata = parseMethodLine(line, className);
            if (metadata != null) {
                methods.add(metadata);
            }
        }

        return methods;
    }

    /**
     * Parse Arthas HTTP API JSON response for sm command
     */
    private List<MethodMetadata> parseSmJson(String jsonStr, String className) {
        List<MethodMetadata> methods = new ArrayList<>();

        try {
            JSONObject response = new JSONObject(jsonStr);

            if (response.has("body")) {
                JSONObject body = response.getJSONObject("body");

                if (body.has("results")) {
                    JSONArray results = body.getJSONArray("results");

                    for (int i = 0; i < results.length(); i++) {
                        JSONObject result = results.getJSONObject(i);

                        if (result.has("type") && "method".equals(result.getString("type"))) {
                            MethodMetadata metadata = new MethodMetadata();
                            metadata.setClassName(className);

                            // Extract method name
                            String methodName = result.optString("name", "");
                            metadata.setMethodName(methodName);

                            // Extract return type
                            String returnType = result.optString("returnType", "void");
                            metadata.setReturnType(returnType);

                            // Extract modifiers
                            String modifiers = result.optString("modifiers", "");
                            parseModifiers(modifiers, metadata);

                            // Extract parameter info
                            if (result.has("parameters")) {
                                JSONArray params = result.getJSONArray("parameters");
                                for (int j = 0; j < params.length(); j++) {
                                    JSONObject param = params.getJSONObject(j);
                                    String paramName = param.optString("name", "param" + j);
                                    String paramType = param.optString("type", "Object");

                                    com.catalog.model.ParameterMetadata parameterMetadata =
                                        new com.catalog.model.ParameterMetadata(j, paramType, paramName);
                                    metadata.addParameter(parameterMetadata);
                                }
                            }

                            // Extract line number
                            if (result.has("lineNumber")) {
                                metadata.setLineNumber(result.getInt("lineNumber"));
                            }

                            // Extract declaring class
                            if (result.has("declaringClass")) {
                                metadata.setClassName(result.getString("declaringClass"));
                            }

                            methods.add(metadata);
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("[MethodDiscoveryService] Error parsing JSON: " + e.getMessage());
            // Fall back to plain text parsing
            return parseSmOutput(jsonStr, className);
        }

        return methods;
    }

    /**
     * Parse a method signature line
     * Examples:
     * - public java.lang.String com.example.MyClass.myMethod(java.lang.String)
     * - private void com.example.MyClass.internalMethod()
     */
    private MethodMetadata parseMethodLine(String line, String className) {
        MethodMetadata metadata = new MethodMetadata();
        metadata.setClassName(className);

        // Extract modifiers
        if (line.contains("public ")) {
            metadata.setPublic(true);
            line = line.replace("public ", "");
        }
        if (line.contains("private ")) {
            metadata.setPrivate(true);
            line = line.replace("private ", "");
        }
        if (line.contains("protected ")) {
            metadata.setProtected(true);
            line = line.replace("protected ", "");
        }
        if (line.contains("static ")) {
            metadata.setStatic(true);
            line = line.replace("static ", "");
        }
        if (line.contains("synchronized ")) {
            metadata.setSynchronized(true);
            line = line.replace("synchronized ", "");
        }

        // Extract return type and method name
        // Pattern: returnType className.methodName(params)
        Pattern pattern = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_<>\\[\\]]*)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\.([a-zA-Z_][a-zA-Z0-9_]*)\\(([^)]*)\\)");
        Matcher matcher = pattern.matcher(line);

        if (matcher.find()) {
            String returnType = matcher.group(1);
            String declaredClass = matcher.group(2);
            String methodName = matcher.group(3);
            String params = matcher.group(4);

            metadata.setReturnType(returnType);
            metadata.setMethodName(methodName);
            metadata.setClassName(declaredClass);

            // Parse parameters
            if (!params.isEmpty()) {
                String[] paramArray = params.split(",");
                for (int i = 0; i < paramArray.length; i++) {
                    String paramType = paramArray[i].trim();
                    String paramName = "param" + i;

                    com.catalog.model.ParameterMetadata parameterMetadata =
                        new com.catalog.model.ParameterMetadata(i, paramType, paramName);
                    metadata.addParameter(parameterMetadata);
                }
            }
        } else {
            // Simplified pattern: methodName(params)
            Pattern simplePattern = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*)\\(([^)]*)\\)");
            Matcher simpleMatcher = simplePattern.matcher(line);

            if (simpleMatcher.find()) {
                String methodName = simpleMatcher.group(1);
                String params = simpleMatcher.group(2);

                metadata.setMethodName(methodName);
                metadata.setReturnType("void"); // Default

                // Parse parameters
                if (!params.isEmpty()) {
                    String[] paramArray = params.split(",");
                    for (int i = 0; i < paramArray.length; i++) {
                        String paramType = paramArray[i].trim();
                        String paramName = "param" + i;

                        com.catalog.model.ParameterMetadata parameterMetadata =
                            new com.catalog.model.ParameterMetadata(i, paramType, paramName);
                        metadata.addParameter(parameterMetadata);
                    }
                }
            }
        }

        return metadata;
    }

    /**
     * Parse modifiers string
     */
    private void parseModifiers(String modifiers, MethodMetadata metadata) {
        if (modifiers.contains("public")) metadata.setPublic(true);
        if (modifiers.contains("private")) metadata.setPrivate(true);
        if (modifiers.contains("protected")) metadata.setProtected(true);
        if (modifiers.contains("static")) metadata.setStatic(true);
        if (modifiers.contains("synchronized")) metadata.setSynchronized(true);
    }

    /**
     * Convert discovered methods to JSON
     */
    public String toJson(List<MethodMetadata> methods) {
        JSONArray jsonArray = new JSONArray();

        for (MethodMetadata metadata : methods) {
            try {
                JSONObject json = new JSONObject(metadata.toJson());
                jsonArray.put(json);
            } catch (Exception e) {
                System.err.println("[MethodDiscoveryService] Error converting to JSON: " + e.getMessage());
            }
        }

        return jsonArray.toString(2);
    }
}
