package com.example.code_collaboration_app.collab.dto;

import java.util.List;

public record CodeExecuteDto(
        String language,
        String version,
        List<File> files
) {
    public record File(
            String content
    ) {}
}
