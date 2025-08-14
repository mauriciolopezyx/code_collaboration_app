package com.example.code_collaboration_app.user;

import com.example.code_collaboration_app.s3.S3Buckets;
import com.example.code_collaboration_app.s3.S3Service;
import com.example.code_collaboration_app.user.dto.CloudFilePaginationDto;
import com.example.code_collaboration_app.user.dto.RequestFileDto;
import com.example.code_collaboration_app.user.dto.ResetPasswordDto;
import org.apache.coyote.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @InjectMocks private UserService userService;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private S3Service s3Service;
    @Mock private S3Buckets s3Buckets;

    @Test
    void canResetPasswordAllCorrectPasswords() {
        User user = mock(User.class);
        when(user.hasPassword()).thenReturn(true);
        when(user.getPassword()).thenReturn("encoded-old-password");
        when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");
        ResetPasswordDto resetPasswordDto = new ResetPasswordDto("old-password", "new-password");
        userService.resetPassword(user, resetPasswordDto);

        verify(user).setPassword(any(String.class));
        verify(userRepository).save(user);
    }

    @Test
    void canResetPasswordIncorrectOldDtoPassword() {
        User user = mock(User.class);
        when(user.hasPassword()).thenReturn(true);
        when(user.getPassword()).thenReturn("encoded-old-password");
        when(passwordEncoder.matches("incorrect-old-password", "encoded-old-password")).thenReturn(false);
        ResetPasswordDto resetPasswordDto = new ResetPasswordDto("incorrect-old-password", "new-password");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.resetPassword(user, resetPasswordDto);
        });

        assertEquals("Current password is incorrect", exception.getMessage());

        verify(user, never()).setPassword(any(String.class));
        verify(userRepository, never()).save(user);
    }

    @Test
    void canResetPasswordMissingOldDtoPassword() {
        User user = mock(User.class);
        when(user.hasPassword()).thenReturn(true);

        ResetPasswordDto resetPasswordDto = new ResetPasswordDto(null, "new-password");

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.resetPassword(user, resetPasswordDto);
        });

        assertEquals("Expected old password in addition to new password", exception.getMessage());

        verify(user, never()).setPassword(any(String.class));
        verify(userRepository, never()).save(user);
    }

    @Test
    void canResetPasswordNoSavedPassword() {
        User user = mock(User.class);
        when(user.hasPassword()).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");
        ResetPasswordDto resetPasswordDto = new ResetPasswordDto("old-password", "new-password");

        userService.resetPassword(user, resetPasswordDto);

        verify(user).setPassword(any(String.class));
        verify(userRepository).save(user);
    }

    @Test
    void canRequestPaginatedFilesCorrectly() {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("UlyssesJohnson");

        String continuationToken = "test-token";
        String bucketName = "files";

        S3Object obj1 = S3Object.builder()
                .key("files/code/UlyssesJohnson/file1.txt")
                .size(1024L)
                .lastModified(Instant.now())
                .build();
        S3Object obj2 = S3Object.builder()
                .key("files/code/UlyssesJohnson/file2.txt")
                .size(1024L)
                .lastModified(Instant.now())
                .build();

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(Arrays.asList(obj1, obj2))
                .nextContinuationToken("next-token")
                .isTruncated(true)
                .build();

        when(s3Buckets.getFiles()).thenReturn(bucketName); // since getFiles() is just name of the folder
        when(s3Service.getPaginatedObjects(bucketName, "files/code/UlyssesJohnson/", 1, continuationToken)).thenReturn(mockResponse);

        ResponseEntity<CloudFilePaginationDto> result = userService.requestPaginatedFiles(user, continuationToken);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertNotNull(result.getBody());
        assertThat(result.getBody().files().getFirst().key()).isEqualTo("files/code/UlyssesJohnson/file1.txt");
        assertThat(result.getBody().nextToken()).isEqualTo("next-token");
    }

    @Test
    void canRequestSpecificFileCorrectly() {
        String bucketName = "files";
        when(s3Buckets.getFiles()).thenReturn(bucketName);
        RequestFileDto requestFileDto = new RequestFileDto("file1.txt");
        when(s3Service.getObject(bucketName, requestFileDto.path())).thenReturn(new byte[]{});

        ResponseEntity<byte[]> result = userService.requestSpecificFile(requestFileDto);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
        assertNotNull(result.getBody());
    }

}