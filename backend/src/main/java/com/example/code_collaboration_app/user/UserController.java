package com.example.code_collaboration_app.user;

import com.example.code_collaboration_app.user.dto.RequestFileDto;
import com.example.code_collaboration_app.user.dto.RequestPaginationDto;
import com.example.code_collaboration_app.user.dto.ResetPasswordDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me/has-password")
    public ResponseEntity<?> hasPassword() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();
        return ResponseEntity.ok(Map.of("hasPassword", currentUser.hasPassword()));
    }

    @PostMapping("/me/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordDto resetPasswordDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();

        try {
            userService.resetPassword(currentUser, resetPasswordDto);
            return ResponseEntity.ok("Password updated successfully");
        } catch (RuntimeException e) {
            System.out.println(e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

//    @GetMapping("/me/files")
//    public ResponseEntity<?> retrieveAllFiles() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        User currentUser = (User) authentication.getPrincipal();
//        try {
//            return userService.retrieveAllFiles(currentUser);
//        } catch (RuntimeException e) {
//            System.out.println(e.getMessage());
//            return ResponseEntity.badRequest().body(e.getMessage());
//        }
//    }

    @PostMapping("/me/files")
    public ResponseEntity<?> retrievePaginatedFiles(@RequestBody RequestPaginationDto requestPaginationDto) {
        System.out.println("Received continuation token is " + requestPaginationDto.token());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) authentication.getPrincipal();
        return userService.requestPaginatedFiles(currentUser, requestPaginationDto.token());
    }

    @PostMapping("/me/file/request")
    public ResponseEntity<?> requestSpecificFile(@RequestBody RequestFileDto requestFileDto) {
        System.out.println("attempt specific file 1");
        System.out.println("Attemping to downloaded specific file " + requestFileDto.path());
        return userService.requestSpecificFile(requestFileDto);
    }

}
