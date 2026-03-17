package com.aptota.userservice.service.impl;

import com.aptota.userservice.dto.request.UserRequestDto;
import com.aptota.userservice.dto.response.JwtAuthResponse;
import com.aptota.userservice.dto.response.UserResponseDto;
import com.aptota.userservice.entity.Role;
import com.aptota.userservice.entity.User;
import com.aptota.userservice.exception.UserAlreadyExistException;
import com.aptota.userservice.exception.UserNotFoundException;
import com.aptota.userservice.mapper.UserMapper;
import com.aptota.userservice.repository.RoleRepository;
import com.aptota.userservice.repository.UserRepository;
import com.aptota.userservice.security.JwtUtil;
import com.aptota.userservice.service.UserService;
import com.aptota.userservice.utility.UserUtility;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    // ─── Register ─────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public JwtAuthResponse registerUser(UserRequestDto userRequestDto) {
        log.info("Registering new user: {}", userRequestDto.getUsername());

        if (userRepository.existsByUsername(userRequestDto.getUsername())) {
            throw new UserAlreadyExistException(
                    "Username already taken: " + userRequestDto.getUsername());
        }
        if (userRepository.existsByEmail(userRequestDto.getEmail())) {
            throw new UserAlreadyExistException(
                    "Email already used: " + userRequestDto.getEmail());
        }

        try {
            // Map to entity
            User user = userMapper.toEntity(userRequestDto);

            // Validate and assign roles
            Set<Role> roles = roleRepository
                    .findByUserRoleIn(userRequestDto.getRoles());
            if (roles.isEmpty()) {
                throw new IllegalArgumentException("Given role is invalid");
            }
            user.setRoles(roles);

            // Encode password
            user.setPassword(passwordEncoder.encode(
                    userRequestDto.getPassword()));

            User savedUser = userRepository.save(user);
            log.info("User registered successfully: {}",
                    savedUser.getUsername());

            // Generate JWT tokens after registration
            UserDetails userDetails = userDetailsService
                    .loadUserByUsername(savedUser.getUsername());

            return buildJwtResponse(userDetails, savedUser);

        } catch (DataIntegrityViolationException e) {
            throw new UserAlreadyExistException(
                    "Username or email already exists");
        }
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    @Override
    public JwtAuthResponse login(String username, String password) {
        log.info("Login attempt for user: {}", username);

        // Validate user exists
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException(
                        "Invalid credentials"));

        // Validate password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new UserNotFoundException("Invalid credentials");
        }

        try {
            // Authenticate via Spring Security
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            username, password));
        } catch (BadCredentialsException e) {
            throw new UserNotFoundException("Invalid credentials");
        }

        // Load UserDetails and generate JWT
        UserDetails userDetails = userDetailsService
                .loadUserByUsername(username);

        log.info("User logged in successfully: {}", username);
        return buildJwtResponse(userDetails, user);
    }

    // ─── Refresh Token ────────────────────────────────────────────────────────

    @Override
    public JwtAuthResponse refreshToken(String refreshToken) {
        log.info("Processing refresh token request");

        // Validate refresh token
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new RuntimeException("Invalid or expired refresh token");
        }

        // Ensure it is a REFRESH type token
        String tokenType = jwtUtil.extractTokenType(refreshToken);
        if (!"REFRESH".equals(tokenType)) {
            throw new RuntimeException(
                    "Invalid token type. Expected REFRESH token");
        }

        // Extract username and reload user
        String username = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found: " + username));

        UserDetails userDetails = userDetailsService
                .loadUserByUsername(username);

        log.info("Token refreshed successfully for user: {}", username);
        return buildJwtResponse(userDetails, user);
    }

    // ─── Update ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public UserResponseDto updateUser(UserRequestDto userRequestDto, Long id) {
        log.info("Updating user with id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(
                        "Cannot update - user not found with id: " + id));

        UserUtility.updateUserData(user, userRequestDto);
        return userMapper.toDto(user);
    }

    // ─── Find by Username ─────────────────────────────────────────────────────

    @Override
    public UserResponseDto findByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(userMapper::toDto)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found with username: " + username));
    }

    // ─── Find All ─────────────────────────────────────────────────────────────

    @Override
    public List<UserResponseDto> findAll() {
        return userRepository.findAll()
                .stream()
                .map(userMapper::toDto)
                .toList();
    }

    // ─── Delete ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException(
                    "Cannot delete - user not found with id: " + id);
        }
        userRepository.deleteById(id);
        log.info("User deleted successfully with id: {}", id);
    }

    // ─── Helper Methods ───────────────────────────────────────────────────────

    private JwtAuthResponse buildJwtResponse(UserDetails userDetails,
                                             User user) {
        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        String roles = user.getRoles().stream()
                .map(role -> role.getUserRole().toString())
                .collect(Collectors.joining(","));

        return JwtAuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .username(userDetails.getUsername())
                .role(roles)
                .build();
    }
}