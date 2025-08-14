package com.example.code_collaboration_app.collab;

import com.example.code_collaboration_app.collab.dto.CodeExecuteDto;
import com.example.code_collaboration_app.collab.dto.CodeExecuteResponse;
import com.example.code_collaboration_app.collab.dto.JoinRoomDto;
import com.example.code_collaboration_app.collab.dto.RoomInfoDto;
import com.example.code_collaboration_app.s3.S3Buckets;
import com.example.code_collaboration_app.s3.S3Service;
import com.example.code_collaboration_app.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollabServiceTest {

    @InjectMocks CollabService collabService;
    @Mock RestTemplateBuilder builder;
    @Mock RestTemplate restTemplate;
    @Mock S3Service s3Service;
    @Mock S3Buckets s3Buckets;
    @Mock SimpMessagingTemplate messagingTemplate;

    @BeforeEach
    void setUp() {
        when(builder.build()).thenReturn(restTemplate);
        collabService = new CollabService(builder, s3Service, s3Buckets, messagingTemplate);
        // ^ need to recreate collabService so that it uses the mocked built restTemplate
        ReflectionTestUtils.setField(collabService, "pistonExecuteEndpoint", "https://emkc.org/api/v2/piston/execute");
    }

    @Test
    void canExecuteClientCodeWithCode() {
        CodeExecuteDto codeExecuteDto = new CodeExecuteDto("python", "random-version-here", new ArrayList<>(List.of(new CodeExecuteDto.File("random file contents here"))));
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(CodeExecuteResponse.class))).thenReturn(
                ResponseEntity.ok(
                        new CodeExecuteResponse("python", "random-version-here", new CodeExecuteResponse.Run("", "", 1, "", "Ran successfully!"))
                )
        );

        ResponseEntity<?> result = collabService.executeClientCode(codeExecuteDto);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(restTemplate).exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(CodeExecuteResponse.class));
        assertNotNull(result.getBody());
    }

    @Test
    void canExecuteClientCodeWithoutCode() {
        CodeExecuteDto codeExecuteDto = new CodeExecuteDto("python", "random-version-here", new ArrayList<>());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            collabService.executeClientCode(codeExecuteDto);
        });

        assertEquals("No code given to execute", exception.getMessage());

        verify(restTemplate, never()).exchange(
                any(String.class),
                any(HttpMethod.class),
                any(HttpEntity.class),
                any(Class.class)
        );
    }

    @Test
    void uploadFileToCloudWithoutCode() {
        User user = mock(User.class);
        CodeExecuteDto codeExecuteDto = new CodeExecuteDto("python", "random-version-here", new ArrayList<>());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            collabService.uploadFileToCloud(user, codeExecuteDto);
        });

        assertEquals("No code given to execute", exception.getMessage());

        verify(s3Service, never()).putObject(any(String.class), any(String.class), any(String.class));
    }

    @Test
    void uploadFileToCloudWithCode() {
        User user = mock(User.class);
        CodeExecuteDto codeExecuteDto = new CodeExecuteDto("python", "random-version-here", new ArrayList<>(List.of(new CodeExecuteDto.File("random file contents here"))));
        String bucketName = "files";

        when(user.getUsername()).thenReturn("UlyssesJohnson");
        when(s3Buckets.getFiles()).thenReturn(bucketName);

        ResponseEntity<?> result = collabService.uploadFileToCloud(user, codeExecuteDto);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertNull(result.getBody());

        verify(s3Service).putObject(
                eq(bucketName),
                matches("files/code/UlyssesJohnson/[a-f0-9-]+\\.py"), // UUID regex and python extension (since that's what we're testing)
                eq("random file contents here")
        );
    }

    @Test
    void startRoomWhileAlreadyInOne() {
        ReflectionTestUtils.setField(collabService, "usernameToRooms", new ConcurrentHashMap<>(Map.of("UlyssesJohnson", "abcdef")));
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");
        ResponseEntity<?> result = collabService.startRoom(user);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertEquals("User is already in a room", result.getBody());
    }
    @Test
    void startRoomCorrectly() {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");
        ResponseEntity<?> result = collabService.startRoom(user);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void joinExistingRoomWhileAlreadyInOne() {
        ReflectionTestUtils.setField(collabService, "usernameToRooms", new ConcurrentHashMap<>(Map.of("UlyssesJohnson", "abcdef")));
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");
        ResponseEntity<?> result = collabService.joinExistingRoom(user ,"abcdef");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertEquals("User is already in a room", result.getBody());
    }
    @Test
    void joinExistingRoomThatDoesNotExist() {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");
        ResponseEntity<?> result = collabService.joinExistingRoom(user ,"room-that-does-not-exist");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertEquals("Room does not exist", result.getBody());
    }
    @Test
    void joinExistingRoomThatDoesExist() {
        ReflectionTestUtils.setField(collabService, "rooms", new ConcurrentHashMap<>(Map.of("abcdef", new RoomInfoDto("abcdef", "UlyssesJohnson", new ArrayList<>()))));
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");
        ResponseEntity<?> result = collabService.joinExistingRoom(user ,"abcdef");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertNull(result.getBody());
    }

    @Test
    void updateRoomSendMessageCorrectly() {
        CodeExecuteDto codeExecuteDto = new CodeExecuteDto("python", "random-version-here", new ArrayList<>(List.of(new CodeExecuteDto.File("random file contents here"))));
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("UlyssesJohnson");

        collabService.updateRoom("abcdef", codeExecuteDto, principal);

        Map<String, String> expectedInfo = Map.of(
                "input", "random file contents here",
                "language", "python"
        );
        verify(messagingTemplate).convertAndSend("/topic/collab/abcdef", expectedInfo);
    }

    @Test
    void joinRoomCorrectly() {
        ReflectionTestUtils.setField(collabService, "rooms", new ConcurrentHashMap<>(Map.of("abcdef", new RoomInfoDto("abcdef", "UlyssesJohnson", new ArrayList<>()))));
        JoinRoomDto joinRoomDto = new JoinRoomDto("abcdef");
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("UlyssesJohnson");

        collabService.joinRoom(joinRoomDto, principal);

        Map<String, Object> expectedInfo = Map.of(
                "members", new ArrayList<>(List.of("UlyssesJohnson")),
                "newlyJoined", "UlyssesJohnson"
        );
        verify(messagingTemplate).convertAndSend("/topic/collab/abcdef", expectedInfo);
    }

    @Test
    void joinRoomWhileAlreadyInOne() {
        ReflectionTestUtils.setField(collabService, "usernameToRooms", new ConcurrentHashMap<>(Map.of("UlyssesJohnson", "abcdef")));
        JoinRoomDto joinRoomDto = new JoinRoomDto("abcdef");
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("UlyssesJohnson");

        collabService.joinRoom(joinRoomDto, principal);

        verify(messagingTemplate, never()).convertAndSend(any(String.class), any(Map.class));
    }

    @Test
    void joinRoomThatDoesNotExist() {
        JoinRoomDto joinRoomDto = new JoinRoomDto("abcdef");
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("UlyssesJohnson");

        collabService.joinRoom(joinRoomDto, principal);

        verify(messagingTemplate, never()).convertAndSend(any(String.class), any(Map.class));
    }

    @Test
    void handleSessionDisconnectCorrectlyWithOtherMembers() {
        String username = "disconnectingUser";
        String roomId = "room123";
        List<String> members = new ArrayList<>(List.of(username, "otherUser"));
        RoomInfoDto room = new RoomInfoDto(roomId, "host", members);

        ReflectionTestUtils.setField(collabService, "rooms",
                new ConcurrentHashMap<>(Map.of(roomId, room)));
        ReflectionTestUtils.setField(collabService, "usernameToRooms",
                new ConcurrentHashMap<>(Map.of(username, roomId)));

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(username);
        when(accessor.getUser()).thenReturn(principal);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate).convertAndSend("/topic/collab/room123", room);
        }
    }
    @Test
    void handleSessionDisconnectCorrectlyAndDeleteRoom() {
        String username = "disconnectingUser";
        String roomId = "room123";
        List<String> members = new ArrayList<>(List.of(username));
        RoomInfoDto room = new RoomInfoDto(roomId, "host", members);

        ReflectionTestUtils.setField(collabService, "rooms",
                new ConcurrentHashMap<>(Map.of(roomId, room)));
        ReflectionTestUtils.setField(collabService, "usernameToRooms",
                new ConcurrentHashMap<>(Map.of(username, roomId)));

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(username);
        when(accessor.getUser()).thenReturn(principal);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate).convertAndSend("/topic/collab/room123", room);
        }
    }

    @Test
    void handleSessionDisconnectWithoutUser() {
        String username = "disconnectingUser";
        String roomId = "room123";
        List<String> members = new ArrayList<>(List.of(username, "otherUser"));
        RoomInfoDto room = new RoomInfoDto(roomId, "host", members);

        ReflectionTestUtils.setField(collabService, "rooms",
                new ConcurrentHashMap<>(Map.of(roomId, room)));
        ReflectionTestUtils.setField(collabService, "usernameToRooms",
                new ConcurrentHashMap<>(Map.of(username, roomId)));

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        when(accessor.getUser()).thenReturn(null);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate, never()).convertAndSend(any(String.class), eq(RoomInfoDto.class));
        }
    }

    @Test
    void handleSessionDisconnectWithUserNotInRoom() {
        String username = "disconnectingUser";
        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(username);
        when(accessor.getUser()).thenReturn(principal);

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate, never()).convertAndSend(any(String.class), eq(RoomInfoDto.class));
        }
    }

    @Test
    void handleSessionDisconnectWithUserNotInRequestedRoom() {
        String username = "disconnectingUser";
        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(username);
        when(accessor.getUser()).thenReturn(principal);

        RoomInfoDto room = new RoomInfoDto("abcdef", "host", new ArrayList<>());

        ReflectionTestUtils.setField(collabService, "rooms",
                new ConcurrentHashMap<>(Map.of("abcdef", room)));
        ReflectionTestUtils.setField(collabService, "usernameToRooms",
                new ConcurrentHashMap<>(Map.of(username, "abcdef")));

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate, never()).convertAndSend(any(String.class), eq(RoomInfoDto.class));
        }
    }

    @Test
    void handleSessionDisconnectWithUserInOtherRoomAndRequestingNonExistentRoom() {
        String username = "disconnectingUser";
        StompHeaderAccessor accessor = mock(StompHeaderAccessor.class);
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn(username);
        when(accessor.getUser()).thenReturn(principal);

        ReflectionTestUtils.setField(collabService, "usernameToRooms",
                new ConcurrentHashMap<>(Map.of(username, "abcdef")));

        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
        Message<byte[]> message = mock(Message.class);
        when(event.getMessage()).thenReturn(message);

        // StompHeaderAccessor is static
        try (MockedStatic<StompHeaderAccessor> mockedStatic = mockStatic(StompHeaderAccessor.class)) {
            mockedStatic.when(() -> StompHeaderAccessor.wrap(message)).thenReturn(accessor);

            collabService.handleSessionDisconnect(event);

            verify(messagingTemplate, never()).convertAndSend(any(String.class), eq(RoomInfoDto.class));
        }
    }


}