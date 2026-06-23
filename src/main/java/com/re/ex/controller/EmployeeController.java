package com.re.ex.controller;

import com.re.ex.entity.Employee;
import com.re.ex.entity.Role;
import com.re.ex.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeRepository employeeRepository;

    @GetMapping("/me")
    public ResponseEntity<?> getMe() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        
        String username = auth.getName();
        Employee employee = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        Map<String, Object> response = new HashMap<>();
        response.put("id", employee.getId());
        response.put("username", employee.getUsername());
        response.put("active", employee.isActive());
        
        // Bắt buộc dùng Java Stream API cho tất cả các thao tác biến đổi dữ liệu, collection
        List<String> roles = employee.getRoles().stream()
                .map(Role::getName)
                .toList();
        response.put("roles", roles);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/secure-data")
    public ResponseEntity<?> getSecureData() {
        Map<String, String> data = new HashMap<>();
        data.put("data", "This is sensitive HR business data.");
        return ResponseEntity.ok(data);
    }
}
