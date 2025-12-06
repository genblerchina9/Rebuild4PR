package com.mallmanagesystem.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordTest {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        // Generate BCrypt hashes for common passwords
        String[] passwords = {"123456", "admin", "admin123", "admin123456", "password"};

        for (String password : passwords) {
            String hash = encoder.encode(password);
            System.out.println("Password: " + password);
            System.out.println("Hash: " + hash);
            System.out.println("Verify: " + encoder.matches(password, hash));
            System.out.println("---");
        }

        // Test existing hash from database
        String existingHash = "$2a$10$7JB720yubVSOfvVWbfXCOOxjTOQcQjmrJF1ZM4nAVccp/.rkMlDWy";
        for (String password : passwords) {
            boolean matches = encoder.matches(password, existingHash);
            if (matches) {
                System.out.println("Found matching password: " + password);
            }
        }
    }
}