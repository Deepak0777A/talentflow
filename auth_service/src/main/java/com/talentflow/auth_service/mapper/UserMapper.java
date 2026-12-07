package com.talentflow.auth_service.mapper;

import lombok.Getter;
import lombok.Setter;
import com.talentflow.auth_service.dtos.UserDTO;
import com.talentflow.auth_service.entities.User;

@Setter
@Getter
public class UserMapper {

    public static UserDTO toDTO(User user) {

        UserDTO dto = new UserDTO();

        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole().name());
        dto.setStatus(user.getStatus());

        return dto;
    }

}