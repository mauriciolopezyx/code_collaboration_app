package com.example.code_collaboration_app.collab;

import com.example.code_collaboration_app.collab.dto.CodeExecuteDto;
import com.example.code_collaboration_app.collab.dto.CodeExecuteResponse;
import com.example.code_collaboration_app.collab.dto.JoinRoomDto;
import com.example.code_collaboration_app.collab.dto.RoomInfoDto;
import com.example.code_collaboration_app.s3.S3Buckets;
import com.example.code_collaboration_app.s3.S3Service;
import com.example.code_collaboration_app.user.User;
import com.example.code_collaboration_app.util.LanguageUtil;
import org.apache.coyote.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.event.EventListener;
import org.springframework.http.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
class CollabService {
    private final RestTemplate restTemplate;
    private final S3Service s3Service;
    private final S3Buckets s3Buckets;

    @Value("${spring.external-apis.piston}")
    private String pistonExecuteEndpoint;

    private final ConcurrentHashMap<String, RoomInfoDto> rooms = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> usernameToRooms = new ConcurrentHashMap<>();

    private final SimpMessagingTemplate messagingTemplate;

    public CollabService(
            RestTemplateBuilder builder,
            S3Service s3Service,
            S3Buckets s3Buckets,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.restTemplate = builder.build();
        this.s3Service = s3Service;
        this.s3Buckets = s3Buckets;
        this.messagingTemplate = messagingTemplate;
    }

    public ResponseEntity<?> executeClientCode(CodeExecuteDto codeExecuteDto) {
        if (codeExecuteDto.files().isEmpty()) {
            throw new RuntimeException("No code given to execute");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<CodeExecuteDto> requestEntity = new HttpEntity<>(codeExecuteDto, headers);

        CodeExecuteResponse data = restTemplate.exchange(
                pistonExecuteEndpoint,
                HttpMethod.POST,
                requestEntity,
                CodeExecuteResponse.class
        ).getBody();

        return ResponseEntity.ok(data);
    }

    public ResponseEntity<?> uploadFileToCloud(User currentUser, CodeExecuteDto codeExecuteDto) {
        if (codeExecuteDto.files().isEmpty()) {
            throw new RuntimeException("No code given to execute");
        }

        String ext = LanguageUtil.getExtension(codeExecuteDto.language());
        String fileName = UUID.randomUUID().toString() + "." + ext;
        String input = codeExecuteDto.files().getFirst().content();
        s3Service.putObject(s3Buckets.getFiles(), "files/code/%s/%s".formatted(currentUser.getUsername(), fileName), input);

        return ResponseEntity.status(HttpStatus.OK).build();
    }

    public void updateRoom(String roomId, CodeExecuteDto codeExecuteDto, Principal principal) {
        String username = principal.getName();
        System.out.println("Received a websocket listener with file language " + codeExecuteDto.language() + "from user " + username);
        Map<String, String> info = Map.of("input", codeExecuteDto.files().getFirst().content(), "language", codeExecuteDto.language());
        messagingTemplate.convertAndSend("/topic/collab/" + roomId, info);
    }

    public void joinRoom(JoinRoomDto joinRoomDto, Principal principal) {
        String roomId = joinRoomDto.roomId();
        String username = principal.getName();

        if (usernameToRooms.containsKey(username)) return;

        RoomInfoDto room = rooms.get(roomId);
        System.out.println("Received a join room request with roomId " + roomId + " and user " + username);

        if (room == null) return;

        room.members().add(username);
        usernameToRooms.put(username, roomId);

        Map<String, Object> info = Map.of("members", room.members(), "newlyJoined", username);
        messagingTemplate.convertAndSend("/topic/collab/" + roomId, info);
    }

    public ResponseEntity<?> startRoom(User currentUser) {
        if (usernameToRooms.containsKey(currentUser.getUsername())) {
            return ResponseEntity.badRequest().body("User is already in a room");
        }
        String roomId = UUID.randomUUID().toString().substring(0, 5);
        System.out.println("started room; Generated room UUID is " + roomId);

        rooms.put(roomId, new RoomInfoDto(roomId, currentUser.getUsername(), new ArrayList<>()));

        return ResponseEntity.ok(Map.of("roomId", roomId));
    }
    public ResponseEntity<?> joinExistingRoom(User currentUser, String roomId) {
        if (usernameToRooms.containsKey(currentUser.getUsername())) {
            return ResponseEntity.badRequest().body("User is already in a room");
        }
        if (!rooms.containsKey(roomId)) {
            return ResponseEntity.badRequest().body("Room does not exist");
        }
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String username = null;
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());

        if (accessor.getUser() != null) {
            username = accessor.getUser().getName();
        }

        if (username == null) return;
        String roomId = usernameToRooms.remove(username);
        if (roomId == null) return;
        RoomInfoDto room = rooms.get(roomId);
        System.out.println("User " + username + " has disconnected from room " + roomId);

        if (room != null && room.members().contains(username)) {

            room.members().remove(username);
            messagingTemplate.convertAndSend("/topic/collab/" + roomId, room);

            if (room.members().isEmpty()) {
                rooms.remove(roomId);
                System.out.println("Room " + roomId + " removed since no members remaining~");
            }
        }
    }

}
