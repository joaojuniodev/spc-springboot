package br.com.joaojuniodev.spc.security.mapper;

import br.com.joaojuniodev.spc.mapper.ResponseMapper;
import br.com.joaojuniodev.spc.security.dto.response.UserSummaryDTO;
import br.com.joaojuniodev.spc.security.dto.response.UserResponseDTO;
import br.com.joaojuniodev.spc.security.model.User;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UserMapper implements ResponseMapper<User, UserResponseDTO> {

    @Override
    public UserResponseDTO toResponse(User entity) {
        return new UserResponseDTO(entity.getId(), entity.getUsername(), entity.getEnabled());
    }

    public UserSummaryDTO toSummary(User entity) {
        return new UserSummaryDTO(entity.getUsername(), entity.getFullName());
    }
}
