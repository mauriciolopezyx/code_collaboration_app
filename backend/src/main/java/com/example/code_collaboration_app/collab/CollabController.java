package com.example.code_collaboration_app.collab;

import com.example.code_collaboration_app.collab.dto.CodeExecuteDto;
import com.example.code_collaboration_app.collab.dto.JoinRoomDto;
import com.example.code_collaboration_app.collab.dto.RoomInfoDto;
import com.example.code_collaboration_app.user.User;
import org.apache.coyote.Response;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;

@RequestMapping("/collab")
@RestController
public class CollabController {

    private final CollabService collabService;

    public CollabController(CollabService collabService) {
        this.collabService = collabService;
    }

    @PostMapping("/code/execute")
    public ResponseEntity<?> executeClientCode(@RequestBody CodeExecuteDto codeExecuteDto) {
        System.out.println("Attempting to run client code!");
        try {
            return collabService.executeClientCode(codeExecuteDto);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/code/upload")
    public ResponseEntity<?> uploadCodeFile(@RequestBody CodeExecuteDto codeExecuteDto) {
        System.out.println("Attempting to upload file to cloud...");

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();

        try {
            return collabService.uploadFileToCloud(currentUser, codeExecuteDto);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @MessageMapping("/{roomId}")
    public void updateRoom(
            @DestinationVariable String roomId,
            CodeExecuteDto codeExecuteDto,
            Principal principal
    ) {
        collabService.updateRoom(roomId, codeExecuteDto, principal);
    }

    @MessageMapping("/join-room")
    public void joinRoom(
            JoinRoomDto joinRoomDto,
            Principal principal
    ) {
        collabService.joinRoom(joinRoomDto, principal);
    }

    @GetMapping("/start-room")
    public ResponseEntity<?> startRoom() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();
        return collabService.startRoom(currentUser);
    }
    @PostMapping("/join-existing-room")
    public ResponseEntity<?> joinExistingRoom(@RequestBody JoinRoomDto joinRoomDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();
        return collabService.joinExistingRoom(currentUser, joinRoomDto.roomId());
    }

}
