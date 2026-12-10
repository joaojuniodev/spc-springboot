package br.com.joaojuniodev.spc.liturgicalcalendar.service;

import br.com.joaojuniodev.spc.liturgicalcalendar.dto.response.LiturgicalCalendarResponseDTO;
import br.com.joaojuniodev.spc.liturgicalcalendar.mapper.LiturgicalCalendarMapper;
import br.com.joaojuniodev.spc.liturgicalcalendar.model.LiturgicalCalendar;
import br.com.joaojuniodev.spc.liturgicalcalendar.repository.LiturgicalCalendarRepository;
import br.com.joaojuniodev.spc.liturgicalcalendar.repository.spec.LiturgicalCalendarSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class LiturgicalCalendarService {

    private final Logger logger = LoggerFactory.getLogger(LiturgicalCalendarService.class.getName());

    @Autowired
    private LiturgicalCalendarRepository repository;

    @Autowired
    private LiturgicalCalendarMapper mapper;

    public List<LiturgicalCalendarResponseDTO> filter(String title) {

        logger.info("Filtering Liturgical Calendars");

        LiturgicalCalendarSpecification spec = new LiturgicalCalendarSpecification();
        spec.addToSpecifications(title);

        return repository
            .findAll(spec.apply())
            .stream()
            .map(entity -> mapper.toResponse(entity))
            .toList();
    }

    public LiturgicalCalendarResponseDTO previous() {
        logger.info("Getting previous Mass of Liturgical Calendar");

        LiturgicalCalendar previous = repository
            .findFirstByDateLessThanOrderByDateDesc(LocalDate.now())
            .orElse(null);
        return mapper.toResponse(previous);
    }
}
