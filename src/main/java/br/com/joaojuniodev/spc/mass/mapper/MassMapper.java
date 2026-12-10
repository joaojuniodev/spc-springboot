package br.com.joaojuniodev.spc.mass.mapper;

import br.com.joaojuniodev.spc.liturgicalcalendar.dto.response.LiturgicalCalendarSummaryDTO;
import br.com.joaojuniodev.spc.liturgicalcalendar.repository.LiturgicalCalendarRepository;
import br.com.joaojuniodev.spc.mapper.ObjectMapper;
import br.com.joaojuniodev.spc.mass.dto.request.MassRequestDTO;
import br.com.joaojuniodev.spc.mass.dto.response.MassResponseDTO;
import br.com.joaojuniodev.spc.mass.model.Mass;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class MassMapper implements ObjectMapper<Mass, MassResponseDTO, MassRequestDTO> {

    @Autowired
    private LiturgicalCalendarRepository liturgicalCalendarRepository;

    @Override
    public Mass toEntity(MassRequestDTO mass) {
        var massOfLiturgicalCalendar = liturgicalCalendarRepository.findById(mass.getMassOfLiturgicalCalendarId()).get();
        return new Mass(
            mass.getId(),
            massOfLiturgicalCalendar.getTitle(),
            LocalDateTime.parse(mass.getDateTime()),
            mass.getCommunityOrParish(),
            mass.getLocation(),
            massOfLiturgicalCalendar
        );
    }

    @Override
    public MassResponseDTO toResponse(Mass entity) {
        return new MassResponseDTO(
            entity.getId(),
            entity.getTitle(),
            entity.getDateTime(),
            entity.getLocation(),
            entity.getNameCommunityOrParish(),
            new LiturgicalCalendarSummaryDTO(entity.getMassOfLiturgicalCalendar().getId(), entity.getMassOfLiturgicalCalendar().getTitle()),
            entity.getRegisteredAttendance() != null
        );
    }
}
