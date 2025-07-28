package com.example.code_collaboration_app.user.dto;

import java.util.List;

public record CloudFilePaginationDto(
        List<CloudFileDto> files,
        String nextToken,
        boolean isTruncated,
        int pageSize
) {
    public boolean isTruncated() {
        return isTruncated;
    }
}
