package com.clouddrive.controller;

import com.clouddrive.dto.AuthResponse;
import com.clouddrive.dto.LoginRequest;
import com.clouddrive.dto.RegisterRequest;
import com.clouddrive.service.UserService;
import com.clouddrive.security.JwtTokenProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 用户注册接口
     * 接收用户注册信息，验证后创建新用户账号并返回认证令牌
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = userService.register(request);
        return ResponseEntity.ok(response);
    }

    /**
     * 用户登录接口
     * 验证用户名和密码，验证成功后返回JWT认证令牌
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = userService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * 获取当前登录用户信息接口
     * 根据JWT令牌返回当前登录用户的完整信息，包括存储空间信息
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        Long userId = jwtTokenProvider.getUserIdFromToken(token);

        // 从数据库获取完整的用户信息
        var user = userService.getUserById(userId);

        return ResponseEntity.ok(Map.of(
            "userId", user.getId(),
            "username", user.getUsername(),
            "email", user.getEmail(),
            "storageQuota", user.getStorageQuota(),
            "storageUsed", user.getStorageUsed(),
            "nickname", user.getNickname() != null ? user.getNickname() : user.getUsername()
        ));
    }
}
