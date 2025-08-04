package com.example.code_collaboration_app;

import com.example.code_collaboration_app.s3.S3Buckets;
import com.example.code_collaboration_app.s3.S3Service;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CodeCollaborationAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(CodeCollaborationAppApplication.class, args);
	}

}
