package com.example.code_collaboration_app.s3;

import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.util.List;

@Service
public class S3Service {

    private final S3Client s3Client;

    public S3Service(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    // v For uploading individual files to cloud
    public void putObject(String bucketName, String key, String input) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
        s3Client.putObject(objectRequest, RequestBody.fromString(input));
    }

    public void putObject(String bucketName, String key, byte[] file) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
        s3Client.putObject(objectRequest, RequestBody.fromBytes(file));
    }

    public byte[] getObject(String bucketName, String keyName) {
        GetObjectRequest objectRequest = GetObjectRequest.builder()
                .key(keyName)
                .bucket(bucketName)
                .build();
        ResponseInputStream<GetObjectResponse> res = s3Client.getObject(objectRequest);
        try {
            return res.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

//    public List<S3Object> getAllObjects(String bucketName, String prefix) {
//        ListObjectsV2Request request = ListObjectsV2Request.builder()
//                .bucket(bucketName)
//                .prefix(prefix)
//                .build();
//
//        return s3Client.listObjectsV2(request).contents();
//    }

    public ListObjectsV2Response getPaginatedObjects(String bucketName, String prefix, int pageSize, String continuationToken) {
        ListObjectsV2Request.Builder builder = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(prefix)
                .maxKeys(pageSize);

        if (continuationToken != null && !continuationToken.isEmpty() && !"null".equalsIgnoreCase(continuationToken) && !"undefined".equalsIgnoreCase(continuationToken)) {
            System.out.println("Attempting to use token " + continuationToken);
            builder.continuationToken(continuationToken);
        }

        return s3Client.listObjectsV2(builder.build());
    }

}
