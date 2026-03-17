package com.aptota.orderservice.client;

import com.aptota.orderservice.dto.response.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UserServiceClientFallback implements UserServiceClient {

    @Override
    public UserResponse getUserById(Long id) {
        log.error("Fallback: user-service is unavailable for user id: {}", id);
        return null;
    }
}