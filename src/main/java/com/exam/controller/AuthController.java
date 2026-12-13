package com.exam.controller;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.exam.dto.LoginRequest;
import com.exam.dto.LoginResponse;
import com.exam.entity.OtpVerification;
import com.exam.entity.User;
import com.exam.jwt.JwtUtil;
import com.exam.repository.OtpVerificationRepository;
import com.exam.repository.UserRepository;
import com.exam.service.OtpDeliveryService;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private static final SecureRandom OTP_RANDOM = new SecureRandom();
    private static final int OTP_EXPIRY_SECONDS = 60;
    private static final int VERIFIED_SESSION_MINUTES = 15;

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final OtpVerificationRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpDeliveryService otpDeliveryService;

    public AuthController(
            JwtUtil jwtUtil,
            UserRepository userRepository,
            OtpVerificationRepository otpRepository,
            PasswordEncoder passwordEncoder,
            OtpDeliveryService otpDeliveryService) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpDeliveryService = otpDeliveryService;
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

    // 2A-1. Step 1: Send Gmail / Email OTP first
    @PostMapping("/send-email-otp")
    public ResponseEntity<?> sendEmailOtp(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        if (cleanEmail.isEmpty() || !cleanEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Please enter a valid Email / Gmail address."));
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email is already registered"));
        }

        String otp = generateSixDigitOtp();
        try {
            otpDeliveryService.sendEmailOtp(cleanEmail, otp);
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(503).body(Map.of("success", false, "message", ex.getMessage()));
        }
        saveOtpRecord(cleanEmail, "EMAIL", otp);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "expiresInSeconds", OTP_EXPIRY_SECONDS,
                "message", "6-digit OTP sent to " + cleanEmail + ". Enter it within 1 minute (60 seconds)."));
    }

    // 2A-2. Step 1 Verify: Verify Gmail / Email OTP
    @PostMapping("/verify-email-otp")
    public ResponseEntity<?> verifyEmailOtp(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        String otp = request.get("otp") != null ? request.get("otp").trim() : "";

        if (cleanEmail.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email / Gmail address is required."));
        }
        String error = verifyChannelOtp(cleanEmail, "EMAIL", otp, "Gmail / Email");
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", error));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "emailVerified", true,
                "message", "Gmail / Email OTP verified! Enter your 10-digit Mobile Number and Password to complete registration."));
    }

    // 2B-1. Step 2: Send Mobile OTP (after Gmail / Email is verified)
    @PostMapping("/send-mobile-otp")
    public ResponseEntity<?> sendMobileOtp(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        String cleanMobile = normalizeMobile(request.get("mobileNumber"));

        if (cleanEmail.isEmpty() || !hasVerifiedOtp(cleanEmail, "EMAIL")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Please verify your Gmail / Email OTP first before requesting a Mobile OTP."));
        }
        if (cleanMobile.length() != 10) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Please enter a valid 10-digit Mobile Number."));
        }

        String otp = generateSixDigitOtp();
        try {
            otpDeliveryService.sendMobileOtp(cleanMobile, otp);
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(503).body(Map.of("success", false, "message", ex.getMessage()));
        }
        saveOtpRecord(cleanMobile, "MOBILE", otp);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "expiresInSeconds", OTP_EXPIRY_SECONDS,
                "message", "6-digit SMS OTP sent to your Mobile Number. Enter it within 1 minute (60 seconds)."));
    }

    // 2B-2. Step 2 Verify: Verify Mobile Number OTP
    @PostMapping("/verify-mobile-otp")
    public ResponseEntity<?> verifyMobileOtp(@RequestBody Map<String, String> request) {
        String cleanMobile = normalizeMobile(request.get("mobileNumber"));
        String otp = request.get("otp") != null ? request.get("otp").trim() : "";

        if (cleanMobile.length() != 10) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Valid 10-digit Mobile Number is required."));
        }
        String error = verifyChannelOtp(cleanMobile, "MOBILE", otp, "Mobile Number");
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", error));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "mobileVerified", true,
                "message", "Mobile Number OTP verified! You can now complete registration."));
    }

    // 2A. Send Email (Gmail) & Mobile Registration OTPs (combined endpoint retained)
    @PostMapping("/send-otp")
    public ResponseEntity<?> sendRegistrationOtps(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        String cleanMobile = normalizeMobile(request.get("mobileNumber"));

        if (cleanEmail.isEmpty() || !cleanEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Please enter a valid Email / Gmail address."));
        }
        if (cleanMobile.length() != 10) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Please enter a valid 10-digit Mobile Number."));
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email is already registered"));
        }

        String emailOtp = generateSixDigitOtp();
        String mobileOtp = generateSixDigitOtp();
        try {
            otpDeliveryService.sendEmailOtp(cleanEmail, emailOtp);
            otpDeliveryService.sendMobileOtp(cleanMobile, mobileOtp);
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(503).body(Map.of("success", false, "message", ex.getMessage()));
        }
        saveOtpRecord(cleanEmail, "EMAIL", emailOtp);
        saveOtpRecord(cleanMobile, "MOBILE", mobileOtp);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("expiresInSeconds", OTP_EXPIRY_SECONDS);
        response.put("message", "OTPs sent to your Gmail inbox and Mobile Number (valid for 1 minute).");
        return ResponseEntity.ok(response);
    }

    // 2B. Verify Email (Gmail) & Mobile Registration OTPs
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyRegistrationOtps(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        String cleanMobile = normalizeMobile(request.get("mobileNumber"));
        String emailOtp = request.get("emailOtp") != null ? request.get("emailOtp").trim() : "";
        String mobileOtp = request.get("mobileOtp") != null ? request.get("mobileOtp").trim() : "";

        if (cleanEmail.isEmpty() || cleanMobile.length() != 10) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Valid Email and 10-digit Mobile Number are required."));
        }

        String emailError = verifyChannelOtp(cleanEmail, "EMAIL", emailOtp, "Gmail / Email");
        if (emailError != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", emailError));
        }

        String mobileError = verifyChannelOtp(cleanMobile, "MOBILE", mobileOtp, "Mobile Number");
        if (mobileError != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", mobileError));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "emailVerified", true,
                "mobileVerified", true,
                "message", "Gmail/Email OTP and Mobile Number OTP verified successfully!"));
    }

    // 2C. Candidate Registration (requires verified Gmail/Email OTP + valid 10-digit Mobile)
    @PostMapping("/register")
    public ResponseEntity<?> registerCandidate(@RequestBody Map<String, String> request) {
        String cleanEmail = normalizeEmail(request.get("email"));
        String cleanMobile = normalizeMobile(request.get("mobileNumber"));
        String password = request.get("password");
        String fullName = request.get("fullName");

        if (cleanEmail.isEmpty() || password == null || fullName == null || fullName.isBlank() || cleanMobile.length() != 10) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Full Name, valid Email, 10-digit Mobile Number, and Password are required."));
        }

        String passwordError = validatePasswordStrength(password);
        if (passwordError != null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", passwordError));
        }

        if (userRepository.existsByEmail(cleanEmail)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email is already registered"));
        }

        if (!hasVerifiedOtp(cleanEmail, "EMAIL")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Please verify your Gmail / Email OTP before completing registration."));
        }

        User user = new User();
        user.setEmail(cleanEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName.trim());
        user.setMobileNumber(cleanMobile);
        user.setEmailVerified(true);
        user.setMobileVerified(hasVerifiedOtp(cleanMobile, "MOBILE"));
        user.setRole("ROLE_CANDIDATE");

        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "emailVerified", true,
                "mobileVerified", Boolean.TRUE.equals(user.getMobileVerified()),
                "message", "Registration successful! Gmail OTP verified and Mobile Number saved."));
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
            return "Password must be at least 6 characters long and include uppercase, lowercase, number, and special character.";
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch));
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            return "Password must contain at least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character.";
        }
        return null;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String normalizeMobile(String mobile) {
        return mobile == null ? "" : mobile.replaceAll("\\D", "");
    }

    private String generateSixDigitOtp() {
        return String.format("%06d", OTP_RANDOM.nextInt(1_000_000));
    }

    private void saveOtpRecord(String target, String channel, String otp) {
        OtpVerification record = new OtpVerification();
        record.setTarget(target);
        record.setChannel(channel);
        record.setOtpCode(otp);
        record.setVerified(false);
        record.setCreatedAt(LocalDateTime.now());
        record.setExpiresAt(LocalDateTime.now().plusSeconds(OTP_EXPIRY_SECONDS));
        otpRepository.save(record);
    }

    private String verifyChannelOtp(String target, String channel, String otpInput, String label) {
        if (otpInput == null || otpInput.isEmpty()) {
            return "Please enter the " + label + " OTP.";
        }
        Optional<OtpVerification> latestOpt = otpRepository.findTopByTargetAndChannelOrderByCreatedAtDesc(target, channel);
        if (latestOpt.isEmpty()) {
            return "No OTP requested for " + label + ". Please click Send OTP first.";
        }
        OtpVerification record = latestOpt.get();
        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            String targetLabel = "EMAIL".equals(channel) ? "Gmail" : "Mobile Number";
            return label + " OTP expired (1 minute completed). Please click Resend OTP on the same " + targetLabel + ".";
        }
        if (!record.getOtpCode().equals(otpInput)) {
            return "Invalid " + label + " OTP. Please check and try again.";
        }
        record.setVerified(true);
        otpRepository.save(record);
        return null;
    }

    private boolean hasVerifiedOtp(String target, String channel) {
        Optional<OtpVerification> opt = otpRepository.findTopByTargetAndChannelAndVerifiedTrueOrderByCreatedAtDesc(target, channel);
        return opt.isPresent() && opt.get().getCreatedAt().plusMinutes(VERIFIED_SESSION_MINUTES).isAfter(LocalDateTime.now());
    }
}