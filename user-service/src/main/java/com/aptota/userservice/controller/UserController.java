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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@Validated
public class UserController {

    private final UserService userService;


    @PostMapping("/register")
    public ResponseEntity<JwtAuthResponse> registerUser(
            @RequestBody @Valid UserRequestDto userRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.registerUser(userRequestDto));
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<JwtAuthResponse> login(
            @RequestBody @Valid LoginRequestDto dto) {
        return ResponseEntity.ok(
                userService.login(dto.getUsername(), dto.getPassword()));
    }

    // ─── Refresh Token ────────────────────────────────────────────────────────

    @PostMapping("/refresh")
    public ResponseEntity<JwtAuthResponse> refreshToken(
            @RequestBody @Valid RefreshTokenRequest request) {
        return ResponseEntity.ok(
                userService.refreshToken(request.getRefreshToken()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDto> updateUser(
            @RequestBody @Valid UserRequestDto userRequestDto,
            @PathVariable @Positive(message = "Id must be positive") Long id) {
        return ResponseEntity.ok(userService.updateUser(userRequestDto, id));
    }

    @GetMapping("/{username}")
    public ResponseEntity<UserResponseDto> findByUsername(@PathVariable String username) {
        return ResponseEntity.ok(userService.findByUsername(username));
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDto>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable @Positive(message = "Id must be positive") Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok("User deleted successfully for id : "+id);
    }
}
