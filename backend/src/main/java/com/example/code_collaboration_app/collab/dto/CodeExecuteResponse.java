package com.example.code_collaboration_app.collab.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record CodeExecuteResponse(
        String language,
        String version,
        Run run
) {
    public record Run(
            String stdout,
            String stderr,
            Integer code,
            @JsonInclude(JsonInclude.Include.NON_NULL) String signal,
            String output
    ) {}
}