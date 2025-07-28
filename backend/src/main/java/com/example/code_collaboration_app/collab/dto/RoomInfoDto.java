package com.example.code_collaboration_app.collab.dto;

import java.util.List;

public record RoomInfoDto(
        String id,
        String owner,
        List<String> members
) {

}
