package com.aptota.userservice.utility;

import com.aptota.userservice.dto.request.UserRequestDto;
import com.aptota.userservice.entity.Role;
import com.aptota.userservice.entity.User;

import java.util.Set;

public class UserUtility {

    public static void updateUserData(User user, UserRequestDto dto){

        if(dto.getFirstName() != null){
            user.setFirstName(dto.getFirstName());
        }

        if(dto.getLastName() != null){
            user.setLastName(dto.getLastName());
        }

        if(dto.getEmail() != null){
            user.setEmail(dto.getEmail());
        }

        if(dto.getMobileNumber() != null){
            user.setMobileNumber(dto.getMobileNumber());
        }

        if(dto.getUsername() != null){
            user.setUsername(dto.getUsername());
        }

        if(dto.getPassword() != null){
            user.setPassword(dto.getPassword());
        }
    }

}
