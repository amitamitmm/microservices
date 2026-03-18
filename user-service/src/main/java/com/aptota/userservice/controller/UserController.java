package com.aptota.userservice.controller;

import com.aptota.userservice.dto.request.LoginRequestDto;
import com.aptota.userservice.dto.request.RefreshTokenRequest;
import com.aptota.userservice.dto.request.UserRequestDto;
import com.aptota.userservice.dto.response.JwtAuthResponse;
import com.aptota.userservice.dto.response.UserResponseDto;
import com.aptota.userservice.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@Validated
@Slf4j
public class UserController {

    private final UserService userService;

    // ─── Register ─────────────────────────────────────────────────────────────

    @PostMapping("/register")
    public ResponseEntity<JwtAuthResponse> registerUser(
            @RequestBody @Valid UserRequestDto userRequestDto) {

        log.info("REST request to register new user | username: {}  | email: {}",
                userRequestDto.getUsername(),
                userRequestDto.getEmail());

        JwtAuthResponse response = userService.registerUser(userRequestDto);

        log.info("User registered successfully | username: {} | role: {}",
                response.getUsername(),
                response.getRole());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<JwtAuthResponse> login(
            @RequestBody @Valid LoginRequestDto dto) {

        log.info("REST request to login | username: {}",
                dto.getUsername());

        JwtAuthResponse response = userService.login(
                dto.getUsername(), dto.getPassword());

        log.info("User logged in successfully | username: {} | role: {}",
                response.getUsername(),
                response.getRole());

        return ResponseEntity.ok(response);
    }

    // ─── Refresh Token ────────────────────────────────────────────────────────

    @PostMapping("/refresh")
    public ResponseEntity<JwtAuthResponse> refreshToken(
            @RequestBody @Valid RefreshTokenRequest request) {

        log.info("REST request to refresh token");

        JwtAuthResponse response = userService
                .refreshToken(request.getRefreshToken());

        log.info("Token refreshed successfully | username: {}",
                response.getUsername());

        return ResponseEntity.ok(response);
    }

    // ─── Update ───────────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDto> updateUser(
            @RequestBody @Valid UserRequestDto userRequestDto,
            @PathVariable @Positive(message = "Id must be positive") Long id) {

        log.info("REST request to update user | id: {} | username: {}",
                id,
                userRequestDto.getUsername());

        UserResponseDto response = userService.updateUser(userRequestDto, id);

        log.info("User updated successfully | id: {} | username: {}",
                id,
                response.getUsername());

        return ResponseEntity.ok(response);
    }

    // ─── Find by Username ─────────────────────────────────────────────────────

    @GetMapping("/username/{username}")
    public ResponseEntity<UserResponseDto> findByUsername(
            @PathVariable String username) {

        log.info("REST request to find user by username: {}", username);

        UserResponseDto response = userService.findByUsername(username);

        log.info("User found successfully | username: {} | id: {}",
                username,
                response.getId());

        return ResponseEntity.ok(response);
    }

    // ─── Find by ID ───────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDto> findById(
            @PathVariable @Positive(message = "Id must be positive") Long id) {

        log.info("REST request to find user by id: {}", id);

        UserResponseDto response = userService.findById(id);

        log.info("User found successfully | id: {} | username: {}",
                id,
                response.getUsername());

        return ResponseEntity.ok(response);
    }

    // ─── Find All ─────────────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<UserResponseDto>> findAll() {

        log.info("REST request to fetch all users");

        List<UserResponseDto> users = userService.findAll();

        log.info("Fetched all users successfully | total count: {}",
                users.size());

        return ResponseEntity.ok(users);
    }

    // ─── Delete ───────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteUser(
            @PathVariable @Positive(message = "Id must be positive") Long id) {

        log.info("REST request to delete user | id: {}", id);

        userService.deleteUser(id);

        log.info("User deleted successfully | id: {}", id);

        return ResponseEntity.ok("User deleted successfully for id: " + id);
    }
}