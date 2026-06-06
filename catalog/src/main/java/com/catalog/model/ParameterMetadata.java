package com.catalog.model;

/**
 * CMDB Parameter Metadata
 * Represents method parameter information
 */
public class ParameterMetadata {
    private String name;
    private String type;
    private int index;
    private String genericType;
    private boolean isFinal;
    private boolean isVarArgs;

    public ParameterMetadata() {
    }

    public ParameterMetadata(int index, String type, String name) {
        this.index = index;
        this.type = type;
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public String getGenericType() {
        return genericType;
    }

    public void setGenericType(String genericType) {
        this.genericType = genericType;
    }

    public boolean isFinal() {
        return isFinal;
    }

    public void setFinal(boolean isFinal) {
        this.isFinal = isFinal;
    }

    public boolean isVarArgs() {
        return isVarArgs;
    }

    public void setVarArgs(boolean isVarArgs) {
        this.isVarArgs = isVarArgs;
    }

    public String toJson() {
        return String.format(
            "{\"index\":%d,\"type\":\"%s\",\"name\":\"%s\",\"genericType\":\"%s\",\"isFinal\":%b,\"isVarArgs\":%b}",
            index,
            type != null ? type : "",
            name != null ? name : "",
            genericType != null ? genericType : "",
            isFinal,
            isVarArgs
        );
    }
}
