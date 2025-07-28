package com.example.code_collaboration_app.util;

import java.util.Map;

public class LanguageUtil {
    private static final Map<String, String> EXTENSION_MAP = Map.of(
            "python", "py",
            "javascript", "js",
            "typescript", "ts",
            "java", "java",
            "c", "c",
            "c#", "cs",
            "php", "php",
            "cpp", "cpp"
    );

    public static String getExtension(String language) {
        return EXTENSION_MAP.get(language.toLowerCase());
    }
}
