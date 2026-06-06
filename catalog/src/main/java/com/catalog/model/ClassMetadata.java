package com.catalog.model;

import java.util.ArrayList;
import java.util.List;

/**
 * CMDB Class Metadata
 * Represents a Java class discovered via Arthas 'sc' command
 */
public class ClassMetadata {
    private String className;
    private String classLoader;
    private String superClass;
    private List<String> interfaces = new ArrayList<>();
    private List<String> annotations = new ArrayList<>();
    private List<MethodMetadata> methods = new ArrayList<>();
    private String sourceFile;
    private boolean isInterface;
    private boolean isEnum;
    private boolean isAnnotation;
    private String packagePath;
    private int modifiers;
    private long discoveryTimestamp;

    public ClassMetadata() {
        this.discoveryTimestamp = System.currentTimeMillis();
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
        if (className != null && className.contains(".")) {
            this.packagePath = className.substring(0, className.lastIndexOf('.'));
        }
    }

    public String getClassLoader() {
        return classLoader;
    }

    public void setClassLoader(String classLoader) {
        this.classLoader = classLoader;
    }

    public String getSuperClass() {
        return superClass;
    }

    public void setSuperClass(String superClass) {
        this.superClass = superClass;
    }

    public List<String> getInterfaces() {
        return interfaces;
    }

    public void setInterfaces(List<String> interfaces) {
        this.interfaces = interfaces;
    }

    public void addInterface(String iface) {
        this.interfaces.add(iface);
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

    public List<MethodMetadata> getMethods() {
        return methods;
    }

    public void setMethods(List<MethodMetadata> methods) {
        this.methods = methods;
    }

    public void addMethod(MethodMetadata method) {
        this.methods.add(method);
    }

    public String getSourceFile() {
        return sourceFile;
    }

    public void setSourceFile(String sourceFile) {
        this.sourceFile = sourceFile;
    }

    public boolean isInterface() {
        return isInterface;
    }

    public void setInterface(boolean isInterface) {
        this.isInterface = isInterface;
    }

    public boolean isEnum() {
        return isEnum;
    }

    public void setEnum(boolean isEnum) {
        this.isEnum = isEnum;
    }

    public boolean isAnnotation() {
        return isAnnotation;
    }

    public void setAnnotation(boolean isAnnotation) {
        this.isAnnotation = isAnnotation;
    }

    public String getPackagePath() {
        return packagePath;
    }

    public void setPackagePath(String packagePath) {
        this.packagePath = packagePath;
    }

    public int getModifiers() {
        return modifiers;
    }

    public void setModifiers(int modifiers) {
        this.modifiers = modifiers;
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
            "{\"className\":\"%s\",\"classLoader\":\"%s\",\"superClass\":\"%s\",\"packagePath\":\"%s\",\"isInterface\":%b,\"isEnum\":%b,\"isAnnotation\":%b,\"methods\":%d,\"annotations\":%d,\"interfaces\":%d,\"discoveryTimestamp\":%d}",
            className != null ? className : "",
            classLoader != null ? classLoader : "",
            superClass != null ? superClass : "",
            packagePath != null ? packagePath : "",
            isInterface,
            isEnum,
            isAnnotation,
            methods.size(),
            annotations.size(),
            interfaces.size(),
            discoveryTimestamp
        );
    }
}
