package com.aptota.userservice.service;

import com.aptota.userservice.dto.request.UserRequestDto;
import com.aptota.userservice.dto.response.JwtAuthResponse;
import com.aptota.userservice.dto.response.UserResponseDto;

import java.util.List;

public interface UserService {

    JwtAuthResponse registerUser(UserRequestDto userRequestDto);
    JwtAuthResponse login(String username, String password);
    JwtAuthResponse refreshToken(String refreshToken);

    UserResponseDto updateUser(UserRequestDto userRequestDto, Long id);

    UserResponseDto findByUsername(String username);

    List<UserResponseDto> findAll();

    void deleteUser(Long id);

}
