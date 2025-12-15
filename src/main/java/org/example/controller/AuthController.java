package org.example.controller;

import org.example.dto.AuthResponse;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.model.entity.User;
import org.example.service.UserService;
import org.example.service.CartService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private CartService cartService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request, HttpSession session) {
        User user = userService.registerUser(request);

        // Слияние корзин после регистрации
        String sessionId = (String) session.getAttribute("cartSessionId");
        if (sessionId != null) {
            cartService.mergeCarts(user, sessionId);
        }

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole().name()
        );

        // Сохраняем пользователя в сессии
        session.setAttribute("userId", user.getId());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        User user = userService.authenticate(request.getEmail(), request.getPassword());

        // Слияние корзин после авторизации
        String sessionId = (String) session.getAttribute("cartSessionId");
        if (sessionId != null) {
            cartService.mergeCarts(user, sessionId);
        }

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole().name()
        );

        // Сохраняем пользователя в сессии
        session.setAttribute("userId", user.getId());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Успешный выход"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }

        User user = userService.findById(userId);
        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole().name()
        );

        return ResponseEntity.ok(response);
    }
}