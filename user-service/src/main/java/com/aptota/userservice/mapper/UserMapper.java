package com.aptota.userservice.mapper;

import com.aptota.userservice.dto.request.UserRequestDto;
import com.aptota.userservice.dto.response.UserResponseDto;
import com.aptota.userservice.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", ignore = true)
    User toEntity(UserRequestDto userRequestDto);

    @Mapping(target = "roles", ignore = true)
    UserResponseDto toDto(User user);
}
