package com.re.ex.controller;

import com.re.ex.dto.AuthResponse;
import com.re.ex.dto.LoginRequest;
import com.re.ex.dto.MessageResponse;
import com.re.ex.dto.RefreshRequest;
import com.re.ex.entity.Employee;
import com.re.ex.entity.Token;
import com.re.ex.repository.EmployeeRepository;
import com.re.ex.repository.TokenRepository;
import com.re.ex.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final EmployeeRepository employeeRepository;
    private final TokenRepository tokenRepository;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid username or password"));
        }

        Employee employee = employeeRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        if (!employee.isActive()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponse("Employee account is inactive"));
        }

        String accessToken = jwtService.generateAccessToken(employee);
        String refreshToken = jwtService.generateRefreshToken(employee);

        saveToken(employee, accessToken, "ACCESS");
        saveToken(employee, refreshToken, "REFRESH");

        return ResponseEntity.ok(AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build());
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshRequest request) {
        String refreshToken = request.getRefreshToken();
        
        String username;
        try {
            username = jwtService.extractUsername(refreshToken);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid or expired refresh token signature"));
        }

        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid refresh token claims"));
        }

        Employee employee = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        Token tokenInDb = tokenRepository.findByTokenValue(refreshToken)
                .orElse(null);

        if (tokenInDb == null || tokenInDb.isRevoked() || tokenInDb.isExpired() || !tokenInDb.getTokenType().equals("REFRESH")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Refresh token is invalid, expired, or revoked in database"));
        }

        if (!jwtService.isTokenValid(refreshToken, employee.getUsername())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Refresh token is expired"));
        }

        String newAccessToken = jwtService.generateAccessToken(employee);
        saveToken(employee, newAccessToken, "ACCESS");

        return ResponseEntity.ok(AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .build());
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String username = auth.getName();
            Employee employee = employeeRepository.findByUsername(username)
                    .orElse(null);
            if (employee != null) {
                List<Token> activeTokens = tokenRepository.findAllActiveTokensByEmployee(employee.getId());
                
                // Bắt buộc sử dụng Java Stream API cho tất cả các thao tác biến đổi dữ liệu, collection
                List<Token> updatedTokens = activeTokens.stream()
                        .map(t -> {
                            t.setRevoked(true);
                            t.setExpired(true);
                            return t;
                        })
                        .toList();
                
                tokenRepository.saveAll(updatedTokens);
            }
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    private void saveToken(Employee employee, String tokenValue, String tokenType) {
        Token token = Token.builder()
                .employee(employee)
                .tokenValue(tokenValue)
                .tokenType(tokenType)
                .expired(false)
                .revoked(false)
                .build();
        tokenRepository.save(token);
    }
}
