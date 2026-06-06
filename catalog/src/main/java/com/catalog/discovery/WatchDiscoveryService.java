package com.catalog.discovery;

import com.catalog.model.MethodMetadata;
import com.catalog.model.ParameterMetadata;
import com.catalog.model.WatchSnapshot;
import com.javaagent.arthas.ArthasManager;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Watch Discovery Service
 * Uses Arthas 'watch' command to capture runtime data from method executions
 */
@Service
public class WatchDiscoveryService {

    /**
     * Watch a method and capture runtime data
     * @param className Full class name
     * @param methodName Method name
     * @param limit Number of invocations to capture
     * @return List of watch snapshots
     */
    public List<WatchSnapshot> watchMethod(String className, String methodName, int limit) {
        return watchMethodWithExpression(className, methodName, "{params, returnObj, #cost}", limit);
    }

    /**
     * Watch a method with custom expression
     * @param className Full class name
     * @param methodName Method name
     * @param expression Arthas watch expression
     * @param limit Number of invocations to capture
     * @return List of watch snapshots
     */
    public List<WatchSnapshot> watchMethodWithExpression(String className, String methodName, String expression, int limit) {
        List<WatchSnapshot> snapshots = new ArrayList<>();

        try {
            // Start async watch
            String jobId = ArthasManager.startWatchAsync(className, methodName, limit);

            // Wait for method to be called (max 30 seconds)
            int maxRetries = 30;
            for (int i = 0; i < maxRetries; i++) {
                JSONObject result = ArthasManager.getWatchResult(jobId);
                String status = result.optString("status", "UNKNOWN");

                if ("COMPLETED".equals(status)) {
                    snapshots = parseWatchResult(result, className, methodName);
                    break;
                } else if ("FAILED".equals(status)) {
                    System.err.println("[WatchDiscoveryService] Watch failed: " + result.toString());
                    break;
                }

                TimeUnit.SECONDS.sleep(1);
            }

        } catch (Exception e) {
            System.err.println("[WatchDiscoveryService] Error watching method: " + e.getMessage());
            e.printStackTrace();
        }

        return snapshots;
    }

    /**
     * Watch a method synchronously (blocking)
     * @param className Full class name
     * @param methodName Method name
     * @param limit Number of invocations to capture
     * @return List of watch snapshots
     */
    public List<WatchSnapshot> watchMethodSync(String className, String methodName, int limit) {
        List<WatchSnapshot> snapshots = new ArrayList<>();

        try {
            JSONObject result = ArthasManager.watchWithParameters(className, methodName, limit);

            if (result == null) {
                return snapshots;
            }

            snapshots = parseWatchResult(result, className, methodName);

        } catch (Exception e) {
            System.err.println("[WatchDiscoveryService] Error watching method: " + e.getMessage());
            e.printStackTrace();
        }

        return snapshots;
    }

    /**
     * Parse watch result from Arthas
     */
    private List<WatchSnapshot> parseWatchResult(JSONObject result, String className, String methodName) {
        List<WatchSnapshot> snapshots = new ArrayList<>();

        try {
            if (result.has("parameters")) {
                String parametersStr = result.optString("parameters", "[]");

                try {
                    JSONArray paramsArray = new JSONArray(parametersStr);

                    for (int i = 0; i < paramsArray.length(); i++) {
                        JSONObject param = paramsArray.getJSONObject(i);

                        WatchSnapshot snapshot = new WatchSnapshot();
                        snapshot.setClassName(className);
                        snapshot.setMethodName(methodName);

                        // Extract parameter info
                        String paramName = param.optString("name", "param" + i);
                        String paramValue = param.optString("value", "");
                        int paramIndex = param.optInt("index", i);

                        snapshot.addParameter(paramName, paramValue);

                        // Extract thread info if available
                        if (result.has("threadName")) {
                            snapshot.setThreadName(result.getString("threadName"));
                        }
                        if (result.has("threadId")) {
                            snapshot.setThreadId(result.getString("threadId"));
                        }

                        snapshots.add(snapshot);
                    }

                } catch (Exception e) {
                    System.err.println("[WatchDiscoveryService] Error parsing parameters array: " + e.getMessage());
                }
            }

            // Try to parse from raw response if available
            if (snapshots.isEmpty() && result.has("rawResponse")) {
                snapshots = parseRawWatchResponse(result.getJSONObject("rawResponse"), className, methodName);
            }

        } catch (Exception e) {
            System.err.println("[WatchDiscoveryService] Error parsing watch result: " + e.getMessage());
        }

        return snapshots;
    }

    /**
     * Parse raw watch response from Arthas HTTP API
     */
    private List<WatchSnapshot> parseRawWatchResponse(JSONObject rawResponse, String className, String methodName) {
        List<WatchSnapshot> snapshots = new ArrayList<>();

        try {
            if (rawResponse.has("body")) {
                JSONObject body = rawResponse.getJSONObject("body");

                if (body.has("results")) {
                    JSONArray results = body.getJSONArray("results");

                    for (int i = 0; i < results.length(); i++) {
                        JSONObject resultItem = results.getJSONObject(i);

                        if ("watch".equals(resultItem.optString("type"))) {
                            WatchSnapshot snapshot = new WatchSnapshot();
                            snapshot.setClassName(className);
                            snapshot.setMethodName(methodName);

                            // Extract value
                            String value = resultItem.optString("value", "");
                            parseWatchValue(value, snapshot);

                            // Extract thread info
                            if (resultItem.has("threadName")) {
                                snapshot.setThreadName(resultItem.getString("threadName"));
                            }
                            if (resultItem.has("threadId")) {
                                snapshot.setThreadId(String.valueOf(resultItem.getInt("threadId")));
                            }

                            snapshots.add(snapshot);
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("[WatchDiscoveryService] Error parsing raw response: " + e.getMessage());
        }

        return snapshots;
    }

    /**
     * Parse watch value string
     * Format: params[0]="value1", params[1]="value2", returnObj="result"
     */
    private void parseWatchValue(String value, WatchSnapshot snapshot) {
        if (value == null || value.isEmpty()) {
            return;
        }

        // Extract params[N]="value" patterns
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("params\\[(\\d+)\\]\\s*=\\s*\"?([^\"]+)\"?");
        java.util.regex.Matcher matcher = pattern.matcher(value);

        while (matcher.find()) {
            int index = Integer.parseInt(matcher.group(1));
            String paramValue = matcher.group(2);
            snapshot.addParameter("param" + index, paramValue);
        }

        // Extract returnObj
        java.util.regex.Pattern returnPattern = java.util.regex.Pattern.compile("returnObj\\s*=\\s*\"?([^\"]+)\"?");
        java.util.regex.Matcher returnMatcher = returnPattern.matcher(value);

        if (returnMatcher.find()) {
            String returnValue = returnMatcher.group(1);
            snapshot.setReturnValue(returnValue);
        }

        // Extract #cost (execution time)
        java.util.regex.Pattern costPattern = java.util.regex.Pattern.compile("#cost\\s*=\\s*(\\d+)");
        java.util.regex.Matcher costMatcher = costPattern.matcher(value);

        if (costMatcher.find()) {
            long cost = Long.parseLong(costMatcher.group(1));
            snapshot.setExecutionTime(cost);
        }
    }

    /**
     * Enhance method metadata with watch data
     * @param metadata Method metadata to enhance
     * @param limit Number of invocations to capture
     * @return Enhanced method metadata
     */
    public MethodMetadata enhanceMethodWithWatchData(MethodMetadata metadata, int limit) {
        if (metadata == null) {
            return null;
        }

        List<WatchSnapshot> snapshots = watchMethod(
            metadata.getClassName(),
            metadata.getMethodName(),
            limit
        );

        for (WatchSnapshot snapshot : snapshots) {
            metadata.addWatchSnapshot(snapshot);
        }

        return metadata;
    }

    /**
     * Convert watch snapshots to JSON
     */
    public String toJson(List<WatchSnapshot> snapshots) {
        JSONArray jsonArray = new JSONArray();

        for (WatchSnapshot snapshot : snapshots) {
            try {
                JSONObject json = new JSONObject(snapshot.toJson());
                jsonArray.put(json);
            } catch (Exception e) {
                System.err.println("[WatchDiscoveryService] Error converting to JSON: " + e.getMessage());
            }
        }

        return jsonArray.toString(2);
    }
}
