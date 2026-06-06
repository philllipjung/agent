package com.catalog.model;

import java.util.ArrayList;
import java.util.List;

/**
 * CMDB Method Metadata
 * Represents a Java method discovered via Arthas 'sm' and 'watch' commands
 */
public class MethodMetadata {
    private String methodName;
    private String className;
    private String returnType;
    private List<ParameterMetadata> parameters = new ArrayList<>();
    private List<String> annotations = new ArrayList<>();
    private List<String> exceptions = new ArrayList<>();
    private int modifiers;
    private boolean isConstructor;
    private boolean isStatic;
    private boolean isSynchronized;
    private boolean isPublic;
    private boolean isPrivate;
    private boolean isProtected;
    private String sourceFile;
    private int lineNumber;
    private List<WatchSnapshot> watchSnapshots = new ArrayList<>();
    private long discoveryTimestamp;

    public MethodMetadata() {
        this.discoveryTimestamp = System.currentTimeMillis();
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getReturnType() {
        return returnType;
    }

    public void setReturnType(String returnType) {
        this.returnType = returnType;
    }

    public List<ParameterMetadata> getParameters() {
        return parameters;
    }

    public void setParameters(List<ParameterMetadata> parameters) {
        this.parameters = parameters;
    }

    public void addParameter(ParameterMetadata parameter) {
        this.parameters.add(parameter);
    }

    public List<String> getAnnotations() {
        return annotations;
    }

    public void setAnnotations(List<String> annotations) {
        this.annotations = annotations;
    }

    public void addAnnotation(String annotation) {
        this.annotations.add(annotation);
    }

    public List<String> getExceptions() {
        return exceptions;
    }

    public void setExceptions(List<String> exceptions) {
        this.exceptions = exceptions;
    }

    public void addException(String exception) {
        this.exceptions.add(exception);
    }

    public int getModifiers() {
        return modifiers;
    }

    public void setModifiers(int modifiers) {
        this.modifiers = modifiers;
    }

    public boolean isConstructor() {
        return isConstructor;
    }

    public void setConstructor(boolean isConstructor) {
        this.isConstructor = isConstructor;
    }

    public boolean isStatic() {
        return isStatic;
    }

    public void setStatic(boolean isStatic) {
        this.isStatic = isStatic;
    }

    public boolean isSynchronized() {
        return isSynchronized;
    }

    public void setSynchronized(boolean isSynchronized) {
        this.isSynchronized = isSynchronized;
    }

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }

    public boolean isPrivate() {
        return isPrivate;
    }

    public void setPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
    }

    public boolean isProtected() {
        return isProtected;
    }

    public void setProtected(boolean isProtected) {
        this.isProtected = isProtected;
    }

    public String getSourceFile() {
        return sourceFile;
    }

    public void setSourceFile(String sourceFile) {
        this.sourceFile = sourceFile;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public List<WatchSnapshot> getWatchSnapshots() {
        return watchSnapshots;
    }

    public void setWatchSnapshots(List<WatchSnapshot> watchSnapshots) {
        this.watchSnapshots = watchSnapshots;
    }

    public void addWatchSnapshot(WatchSnapshot snapshot) {
        this.watchSnapshots.add(snapshot);
    }

    public long getDiscoveryTimestamp() {
        return discoveryTimestamp;
    }

    public void setDiscoveryTimestamp(long discoveryTimestamp) {
        this.discoveryTimestamp = discoveryTimestamp;
    }

    /**
     * Convert to JSON string
     */
    public String toJson() {
        return String.format(
            "{\"methodName\":\"%s\",\"className\":\"%s\",\"returnType\":\"%s\",\"parameters\":%d,\"annotations\":%d,\"exceptions\":%d,\"isStatic\":%b,\"isPublic\":%b,\"isConstructor\":%b,\"lineNumber\":%d,\"watchSnapshots\":%d,\"discoveryTimestamp\":%d}",
            methodName != null ? methodName : "",
            className != null ? className : "",
            returnType != null ? returnType : "void",
            parameters.size(),
            annotations.size(),
            exceptions.size(),
            isStatic,
            isPublic,
            isConstructor,
            lineNumber,
            watchSnapshots.size(),
            discoveryTimestamp
        );
    }
}
