package com.example.code_collaboration_app.user;

import com.example.code_collaboration_app.s3.S3Buckets;
import com.example.code_collaboration_app.s3.S3Service;
import com.example.code_collaboration_app.user.dto.CloudFileDto;
import com.example.code_collaboration_app.user.dto.CloudFilePaginationDto;
import com.example.code_collaboration_app.user.dto.RequestFileDto;
import com.example.code_collaboration_app.user.dto.ResetPasswordDto;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final S3Service s3Service;
    private final S3Buckets s3Buckets;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            S3Service s3Service,
            S3Buckets s3Buckets
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.s3Service = s3Service;
        this.s3Buckets = s3Buckets;
    }

    public void resetPassword(User currentUser, ResetPasswordDto input) {
        System.out.println("Received reset password request:");
        System.out.println(input.oldPassword());
        System.out.println(input.newPassword());

        if (currentUser.hasPassword() && input.oldPassword() == null) {
            throw new RuntimeException("Expected old password in addition to new password");
        }
        if (currentUser.hasPassword() && !passwordEncoder.matches(input.oldPassword(), currentUser.getPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }

        currentUser.setPassword(passwordEncoder.encode(input.newPassword()));
        userRepository.save(currentUser);
    }

//    public ResponseEntity<?> retrieveAllFiles(User currentUser) {
//        System.out.println("Attempting to retrieve all files for user " + currentUser.getUsername());
//        List<S3Object> files = s3Service.getAllObjects( s3Buckets.getFiles(), "files/code/%s/".formatted(currentUser.getUsername()) );
//
//        List<CloudFileDto> result = files.stream()
//                .map(obj -> new CloudFileDto(obj.key(), obj.size(), obj.lastModified()))
//                .toList();
//
//        return ResponseEntity.ok(result);
//    }

    public ResponseEntity<CloudFilePaginationDto> requestPaginatedFiles(User currentUser, String continuationToken) {
        ListObjectsV2Response response = s3Service.getPaginatedObjects(s3Buckets.getFiles(), "files/code/%s/".formatted(currentUser.getUsername()), 1, continuationToken);
        List<CloudFileDto> files = response.contents().stream()
                .map(obj -> new CloudFileDto(obj.key(), obj.size(), obj.lastModified()))
                .toList();
        return ResponseEntity.ok(new CloudFilePaginationDto(files, response.nextContinuationToken(), response.isTruncated(), 1));
    }

    public ResponseEntity<byte[]> requestSpecificFile(RequestFileDto requestFileDto) {
        byte[] data = s3Service.getObject(s3Buckets.getFiles(), requestFileDto.path());
        String fileName = requestFileDto.path().substring(requestFileDto.path().lastIndexOf("/") + 1);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(data);
    }



}
