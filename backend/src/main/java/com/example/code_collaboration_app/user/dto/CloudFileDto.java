package com.example.code_collaboration_app.user.dto;

import java.time.Instant;

public record CloudFileDto(String key, long size, Instant lastModified) {
}
