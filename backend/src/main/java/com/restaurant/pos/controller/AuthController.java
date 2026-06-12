package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.dto.UserDTO;
import com.restaurant.pos.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserDTO>> register(@RequestBody UserDTO userDTO) {
        try {
            UserDTO created = userService.registerCustomer(userDTO);
            return ResponseEntity.ok(ApiResponse.success("Registration successful", created));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/login-success")
    public ResponseEntity<ApiResponse<Map<String, Object>>> loginSuccess(Authentication auth) {
        Map<String, Object> data = new HashMap<>();
        data.put("username", auth.getName());
        data.put("role", auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).findFirst().orElse(""));

        UserDTO user = userService.getUserByUsername(auth.getName());
        data.put("fullName", user.getFullName());
        data.put("userId", user.getId());

        return ResponseEntity.ok(ApiResponse.success("Login successful", data));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCurrentUser(Authentication auth) {
        if (auth == null) {
            return ResponseEntity.ok(ApiResponse.error("Not authenticated"));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("username", auth.getName());
        data.put("role", auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).findFirst().orElse(""));

        UserDTO user = userService.getUserByUsername(auth.getName());
        data.put("fullName", user.getFullName());
        data.put("userId", user.getId());

        return ResponseEntity.ok(ApiResponse.success(data));
    }
}
