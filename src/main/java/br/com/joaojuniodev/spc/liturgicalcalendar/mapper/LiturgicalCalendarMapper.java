package br.com.joaojuniodev.spc.liturgicalcalendar.mapper;

import br.com.joaojuniodev.spc.liturgicalcalendar.dto.response.LiturgicalCalendarResponseDTO;
import br.com.joaojuniodev.spc.liturgicalcalendar.model.LiturgicalCalendar;
import br.com.joaojuniodev.spc.mapper.ResponseMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LiturgicalCalendarMapper implements ResponseMapper<LiturgicalCalendar, LiturgicalCalendarResponseDTO> {

    @Override
    public LiturgicalCalendarResponseDTO toResponse(LiturgicalCalendar entity) {
        return new LiturgicalCalendarResponseDTO(entity.getId(), entity.getTitle(), entity.getDate());
    }
}
