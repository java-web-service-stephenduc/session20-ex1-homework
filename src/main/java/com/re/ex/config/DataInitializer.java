package com.re.ex.config;

import com.re.ex.entity.Employee;
import com.re.ex.entity.Role;
import com.re.ex.repository.EmployeeRepository;
import com.re.ex.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Seed Roles
        Role hrRole = roleRepository.findByName("ROLE_HR")
                .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_HR").build()));

        Role employeeRole = roleRepository.findByName("ROLE_EMPLOYEE")
                .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_EMPLOYEE").build()));

        // Seed Employees
        if (employeeRepository.findByUsername("admin").isEmpty()) {
            Set<Role> adminRoles = new HashSet<>();
            adminRoles.add(hrRole);
            
            Employee admin = Employee.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .active(true)
                    .roles(adminRoles)
                    .build();
            employeeRepository.save(admin);
        }

        if (employeeRepository.findByUsername("employee1").isEmpty()) {
            Set<Role> userRoles = new HashSet<>();
            userRoles.add(employeeRole);

            Employee emp = Employee.builder()
                    .username("employee1")
                    .password(passwordEncoder.encode("employee123"))
                    .active(true)
                    .roles(userRoles)
                    .build();
            employeeRepository.save(emp);
        }
    }
}
