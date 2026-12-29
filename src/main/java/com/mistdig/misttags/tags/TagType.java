package com.mistdig.misttags.tags;

public enum TagType {
    PREFIX, SUFFIX;

    public static TagType fromLabel(String label) {
        return valueOf(label.toUpperCase(java.util.Locale.ROOT));
    }
}
