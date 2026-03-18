package com.aptota.orderservice.client;

import com.aptota.orderservice.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service",
        fallback = UserServiceClientFallback.class)
public interface UserServiceClient {

    @GetMapping("/user-service/api/v1/users/{id}")
    UserResponse getUserById(@PathVariable Long id);
}