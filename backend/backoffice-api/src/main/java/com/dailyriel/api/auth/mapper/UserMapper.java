package com.dailyriel.api.auth.mapper;

import com.dailyriel.api.auth.payload.UserResponse;
import com.dailyriel.common.domain.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName());
    }
}
