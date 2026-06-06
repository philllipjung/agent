package com.catalog.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Watch Snapshot
 * Captures runtime data from Arthas 'watch' command
 */
public class WatchSnapshot {
    private long timestamp;
    private String threadName;
    private String threadId;
    private Map<String, Object> parameters = new HashMap<>();
    private Object returnValue;
    private Object thisObject;
    private Object exception;
    private long executionTime;
    private String className;
    private String methodName;
    private int lineNumber;

    public WatchSnapshot() {
        this.timestamp = System.currentTimeMillis();
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getThreadName() {
        return threadName;
    }

    public void setThreadName(String threadName) {
        this.threadName = threadName;
    }

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters;
    }

    public void addParameter(String name, Object value) {
        this.parameters.put(name, value);
    }

    public Object getReturnValue() {
        return returnValue;
    }

    public void setReturnValue(Object returnValue) {
        this.returnValue = returnValue;
    }

    public Object getThisObject() {
        return thisObject;
    }

    public void setThisObject(Object thisObject) {
        this.thisObject = thisObject;
    }

    public Object getException() {
        return exception;
    }

    public void setException(Object exception) {
        this.exception = exception;
    }

    public long getExecutionTime() {
        return executionTime;
    }

    public void setExecutionTime(long executionTime) {
        this.executionTime = executionTime;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"timestamp\":").append(timestamp);
        sb.append(",\"threadName\":\"").append(threadName != null ? threadName : "").append("\"");
        sb.append(",\"threadId\":\"").append(threadId != null ? threadId : "").append("\"");
        sb.append(",\"className\":\"").append(className != null ? className : "").append("\"");
        sb.append(",\"methodName\":\"").append(methodName != null ? methodName : "").append("\"");
        sb.append(",\"lineNumber\":").append(lineNumber);
        sb.append(",\"executionTime\":").append(executionTime);
        sb.append(",\"parameterCount\":").append(parameters.size());

        if (!parameters.isEmpty()) {
            sb.append(",\"parameters\":[");
            boolean first = true;
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                if (!first) sb.append(",");
                sb.append("{\"name\":\"").append(entry.getKey()).append("\",");
                sb.append("\"value\":\"").append(entry.getValue() != null ? entry.getValue().toString() : "null").append("\"}");
                first = false;
            }
            sb.append("]");
        }

        if (returnValue != null) {
            sb.append(",\"returnValue\":\"").append(returnValue.toString()).append("\"");
        }

        if (exception != null) {
            sb.append(",\"exception\":\"").append(exception.toString()).append("\"");
        }

        sb.append("}");
        return sb.toString();
    }
}
