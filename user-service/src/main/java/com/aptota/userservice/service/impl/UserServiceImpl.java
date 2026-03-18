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
        log.info("Service: Registering new user | username: {} | email: {}",
                userRequestDto.getUsername(),
                userRequestDto.getEmail());

        // Check username duplicate
        if (userRepository.existsByUsername(userRequestDto.getUsername())) {
            log.warn("Service: Registration failed | username already taken: {}",
                    userRequestDto.getUsername());
            throw new UserAlreadyExistException(
                    "Username already taken: " + userRequestDto.getUsername());
        }

        // Check email duplicate
        if (userRepository.existsByEmail(userRequestDto.getEmail())) {
            log.warn("Service: Registration failed | email already used: {}",
                    userRequestDto.getEmail());
            throw new UserAlreadyExistException(
                    "Email already used: " + userRequestDto.getEmail());
        }

        try {
            log.debug("Service: Mapping user request to entity | username: {}",
                    userRequestDto.getUsername());

            User user = userMapper.toEntity(userRequestDto);

            // Validate and assign roles
            log.debug("Service: Validating roles: {}",
                    userRequestDto.getRoles());

            Set<Role> roles = roleRepository
                    .findByUserRoleIn(userRequestDto.getRoles());

            if (roles.isEmpty()) {
                log.error("Service: Registration failed | invalid roles: {}",
                        userRequestDto.getRoles());
                throw new IllegalArgumentException("Given role is invalid");
            }

            user.setRoles(roles);
            user.setPassword(passwordEncoder.encode(
                    userRequestDto.getPassword()));

            User savedUser = userRepository.save(user);

            log.info("Service: User registered successfully | id: {} | username: {} | roles: {}",
                    savedUser.getId(),
                    savedUser.getUsername(),
                    roles.stream()
                            .map(r -> r.getUserRole().toString())
                            .collect(Collectors.joining(",")));

            UserDetails userDetails = userDetailsService
                    .loadUserByUsername(savedUser.getUsername());

            log.debug("Service: Generating JWT tokens for user: {}",
                    savedUser.getUsername());

            return buildJwtResponse(userDetails, savedUser);

        } catch (DataIntegrityViolationException e) {
            log.error("Service: Registration failed due to data integrity violation | username: {} | error: {}",
                    userRequestDto.getUsername(),
                    e.getMessage());
            throw new UserAlreadyExistException(
                    "Username or email already exists");
        }
    }

    // ─── Login ────────────────────────────────────────────────────────────────

    @Override
    public JwtAuthResponse login(String username, String password) {
        log.info("Service: Login attempt | username: {}", username);

        // Validate user exists
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Service: Login failed | user not found | username: {}",
                            username);
                    return new UserNotFoundException("Invalid credentials");
                });

        // Validate password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("Service: Login failed | invalid password | username: {}",
                    username);
            throw new UserNotFoundException("Invalid credentials");
        }

        try {
            log.debug("Service: Authenticating user via Spring Security | username: {}",
                    username);

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            username, password));

        } catch (BadCredentialsException e) {
            log.error("Service: Authentication failed | username: {} | error: {}",
                    username, e.getMessage());
            throw new UserNotFoundException("Invalid credentials");
        }

        UserDetails userDetails = userDetailsService
                .loadUserByUsername(username);

        log.info("Service: User logged in successfully | username: {} | id: {}",
                username,
                user.getId());

        return buildJwtResponse(userDetails, user);
    }

    // ─── Refresh Token ────────────────────────────────────────────────────────

    @Override
    public JwtAuthResponse refreshToken(String refreshToken) {
        log.info("Service: Processing refresh token request");

        // Validate token
        if (!jwtUtil.validateToken(refreshToken)) {
            log.warn("Service: Refresh token validation failed | token is invalid or expired");
            throw new RuntimeException("Invalid or expired refresh token");
        }

        // Validate token type
        String tokenType = jwtUtil.extractTokenType(refreshToken);
        if (!"REFRESH".equals(tokenType)) {
            log.warn("Service: Refresh token failed | wrong token type: {} | expected: REFRESH",
                    tokenType);
            throw new RuntimeException(
                    "Invalid token type. Expected REFRESH token");
        }

        String username = jwtUtil.extractUsername(refreshToken);
        log.debug("Service: Refresh token valid | loading user: {}", username);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.error("Service: Refresh token failed | user not found: {}",
                            username);
                    return new UserNotFoundException(
                            "User not found: " + username);
                });

        UserDetails userDetails = userDetailsService
                .loadUserByUsername(username);

        log.info("Service: Token refreshed successfully | username: {} | id: {}",
                username,
                user.getId());

        return buildJwtResponse(userDetails, user);
    }

    // ─── Update ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public UserResponseDto updateUser(UserRequestDto userRequestDto, Long id) {
        log.info("Service: Updating user | id: {} | username: {}",
                id,
                userRequestDto.getUsername());

        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Service: Update failed | user not found | id: {}", id);
                    return new UserNotFoundException(
                            "Cannot update - user not found with id: " + id);
                });

        log.debug("Service: User found for update | id: {} | current username: {}",
                id,
                user.getUsername());

        UserUtility.updateUserData(user, userRequestDto);

        log.info("Service: User updated successfully | id: {} | username: {}",
                id,
                user.getUsername());

        return userMapper.toDto(user);
    }

    // ─── Find by Username ─────────────────────────────────────────────────────

    @Override
    public UserResponseDto findByUsername(String username) {
        log.info("Service: Finding user by username: {}", username);

        UserResponseDto response = userRepository.findByUsername(username)
                .map(userMapper::toDto)
                .orElseThrow(() -> {
                    log.warn("Service: User not found | username: {}", username);
                    return new UserNotFoundException(
                            "User not found with username: " + username);
                });

        log.info("Service: User found successfully | username: {} | id: {}",
                username,
                response.getId());

        return response;
    }

    // ─── Find by ID ───────────────────────────────────────────────────────────

    @Override
    public UserResponseDto findById(Long id) {
        log.info("Service: Finding user by id: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Service: User not found | id: {}", id);
                    return new UserNotFoundException(
                            "User not found with id: " + id);
                });

        log.info("Service: User found successfully | id: {} | username: {}",
                id,
                user.getUsername());

        return userMapper.toDto(user);
    }

    // ─── Find All ─────────────────────────────────────────────────────────────

    @Override
    public List<UserResponseDto> findAll() {
        log.info("Service: Fetching all users");

        List<UserResponseDto> users = userRepository.findAll()
                .stream()
                .map(userMapper::toDto)
                .toList();

        log.info("Service: Fetched all users successfully | total count: {}",
                users.size());

        return users;
    }

    // ─── Delete ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteUser(Long id) {
        log.info("Service: Deleting user | id: {}", id);

        if (!userRepository.existsById(id)) {
            log.error("Service: Delete failed | user not found | id: {}", id);
            throw new UserNotFoundException(
                    "Cannot delete - user not found with id: " + id);
        }

        userRepository.deleteById(id);

        log.info("Service: User deleted successfully | id: {}", id);
    }

    // ─── Helper Methods ───────────────────────────────────────────────────────

    private JwtAuthResponse buildJwtResponse(UserDetails userDetails,
                                             User user) {
        log.debug("Service: Building JWT response | username: {}",
                userDetails.getUsername());

        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        String roles = user.getRoles().stream()
                .map(role -> role.getUserRole().toString())
                .collect(Collectors.joining(","));

        log.debug("Service: JWT tokens generated successfully | username: {} | roles: {}",
                userDetails.getUsername(),
                roles);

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