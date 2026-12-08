package com.exam.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.exam.dto.LoginRequest;
import com.exam.dto.LoginResponse;
import com.exam.entity.User;
import com.exam.jwt.JwtUtil;
import com.exam.repository.UserRepository;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(JwtUtil jwtUtil, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // 1. Admin JWT Login
    @PostMapping("/admin-login")
    public ResponseEntity<LoginResponse> adminLogin(@RequestBody LoginRequest request) {
        if ("admin".equals(request.getUsername()) && "admin123".equals(request.getPassword())) {
            String token = jwtUtil.generateToken(request.getUsername());
            return ResponseEntity.ok(new LoginResponse(token));
        }
        return ResponseEntity.badRequest().build();
    }

    // 2. Candidate Registration
    @PostMapping("/register")
    public ResponseEntity<?> registerCandidate(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        String fullName = request.get("fullName");
        String mobile = request.get("mobileNumber");

        if (email == null || password == null || fullName == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "All required fields must be filled"));
        }

        String passwordError = validatePasswordStrength(password);
        if (passwordError != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", passwordError));
        }

        if (userRepository.existsByEmail(email.trim().toLowerCase())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is already registered"));
        }

        User user = new User();
        user.setEmail(email.trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName.trim());
        user.setMobileNumber(mobile != null ? mobile.trim() : "");
        user.setRole("ROLE_CANDIDATE");

        userRepository.save(user);

        return ResponseEntity.ok(Map.of("success", true, "message", "Registration successful"));
    }

    // 3. Candidate / User Login
    @PostMapping("/login")
    public ResponseEntity<?> loginCandidate(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");

        // Fallback check if request is passing username/admin payload
        if (email == null && request.containsKey("username")) {
            email = request.get("username");
        }

        if (email == null || password == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email and password are required"));
        }

        // Check for hardcoded admin login
        if ("admin".equalsIgnoreCase(email.trim()) && "admin123".equals(password)) {
            String token = jwtUtil.generateToken("admin");
            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("token", token);
            resp.put("fullName", "Administrator");
            resp.put("role", "ROLE_ADMIN");
            return ResponseEntity.ok(resp);
        }

        // Database user lookup
        Optional<User> userOpt = userRepository.findByEmail(email.trim().toLowerCase());

        if (userOpt.isEmpty() || !passwordEncoder.matches(password, userOpt.get().getPassword())) {
            return ResponseEntity.status(401).body(Map.of("message", "Invalid email or password"));
        }

        User user = userOpt.get();
        String token = jwtUtil.generateToken(user.getEmail());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("token", token);
        response.put("userId", user.getId());
        response.put("fullName", user.getFullName());
        response.put("email", user.getEmail());
        response.put("role", user.getRole());

        return ResponseEntity.ok(response);
    }

    // 4. Candidate Forgot / Reset Password (verifies registered email + mobileNumber)
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String mobile = request.get("mobileNumber");
        String newPassword = request.get("newPassword");

        if (email == null || email.isBlank() || mobile == null || mobile.isBlank()
                || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email, mobile number, and new password are required"));
        }

        String passwordError = validatePasswordStrength(newPassword);
        if (passwordError != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", passwordError));
        }

        Optional<User> userOpt = userRepository.findByEmail(email.trim().toLowerCase());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("message", "No registered account found with this email"));
        }

        User user = userOpt.get();
        String storedMobile = user.getMobileNumber() != null ? user.getMobileNumber().trim() : "";
        if (!storedMobile.equals(mobile.trim())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Mobile number does not match our records"));
        }

        user.setPassword(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Password reset successful! You can now sign in with your new password."));
    }

    private String validatePasswordStrength(String password) {
        if (password == null || password.length() < 6) {
            return "Password must be at least 6 characters long and include uppercase, lowercase, number, and special character (e.g., Smodi@2000).";
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch));
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            return "Password must contain at least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character (e.g., Smodi@2000).";
        }
        return null;
    }
}