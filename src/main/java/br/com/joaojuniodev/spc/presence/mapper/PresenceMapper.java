package br.com.joaojuniodev.spc.presence.mapper;

import br.com.joaojuniodev.spc.catechumen.mapper.CatechumenMapper;
import br.com.joaojuniodev.spc.catechumen.model.Catechumen;
import br.com.joaojuniodev.spc.catechumen.repository.CatechumenRepository;
import br.com.joaojuniodev.spc.mapper.ObjectMapper;
import br.com.joaojuniodev.spc.mass.mapper.MassMapper;
import br.com.joaojuniodev.spc.mass.model.Mass;
import br.com.joaojuniodev.spc.mass.repository.MassRepository;
import br.com.joaojuniodev.spc.presence.dto.request.PresenceRequestDTO;
import br.com.joaojuniodev.spc.presence.dto.response.PresenceResponseDTO;
import br.com.joaojuniodev.spc.presence.model.Presence;
import br.com.joaojuniodev.spc.security.mapper.UserMapper;
import br.com.joaojuniodev.spc.security.model.User;
import br.com.joaojuniodev.spc.security.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class PresenceMapper implements ObjectMapper<Presence, PresenceResponseDTO, PresenceRequestDTO> {

    @Autowired
    private CatechumenRepository catechumenRepository;

    @Autowired
    private MassRepository massRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CatechumenMapper catechumenMapper;

    @Autowired
    private MassMapper massMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Presence toEntity(PresenceRequestDTO presence) {
        User user = null;
        Catechumen catechumen = null;
        Mass mass = null;
        if (presence.getCatechumenId() != null) catechumen = catechumenRepository.findById(presence.getCatechumenId()).orElseThrow();
        if (presence.getMassId() != null) mass = massRepository.findById(presence.getMassId()).orElseThrow();
        if (presence.getUsername() != null) user = userRepository.findByUserName(presence.getUsername());
        return new Presence(presence.getId(), catechumen, mass, user, presence.getStatus(), presence.getJustification());
    }

    @Override
    public PresenceResponseDTO toResponse(Presence entity) {
        var userSummary = userMapper.toSummary(entity.getUser());
        return new PresenceResponseDTO(
            entity.getId(),
            catechumenMapper.toPresenceResponse(entity.getCatechumen()),
            massMapper.toResponse(entity.getMass()),
            userSummary,
            entity.getStatus(),
            entity.getJustification()
        );
    }
}
