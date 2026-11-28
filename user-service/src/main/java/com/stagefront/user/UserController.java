
package com.stagefront.user;

import com.stagefront.security.JwtUtil;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    record Credentials(String username, String password) {}

    record TokenResponse(String token, String username) {}

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;

        // Create the users table if it does not exist.
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(100) NOT NULL UNIQUE,
                    password_hash VARCHAR(255) NOT NULL
                )
                """);
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody Credentials c) {

        if (c.username() == null
                || c.username().isBlank()
                || c.password() == null
                || c.password().length() < 4) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username required and password must be at least 4 characters"
            );
        }

        String hashedPassword =
                passwordEncoder.encode(c.password());

        try {
            jdbcTemplate.update(
                    "INSERT INTO users (username, password_hash) VALUES (?, ?)",
                    c.username(),
                    hashedPassword
            );
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        return Map.of(
                "message", "registered",
                "username", c.username()
        );
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody Credentials c) {

        if (c.username() == null || c.password() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        var results = jdbcTemplate.query(
                "SELECT password_hash FROM users WHERE username = ?",
                (rs, rowNum) -> rs.getString("password_hash"),
                c.username()
        );

        if (results.isEmpty()
                || !passwordEncoder.matches(
                        c.password(),
                        results.get(0)
                )) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        return new TokenResponse(
                JwtUtil.create(c.username()),
                c.username()
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "service", "user-service"
        );
    }
}
