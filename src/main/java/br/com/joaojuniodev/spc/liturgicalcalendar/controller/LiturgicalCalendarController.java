package br.com.joaojuniodev.spc.liturgicalcalendar.controller;

import br.com.joaojuniodev.spc.liturgicalcalendar.dto.response.LiturgicalCalendarResponseDTO;
import br.com.joaojuniodev.spc.liturgicalcalendar.service.LiturgicalCalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/liturgicalCalendars/v1")
public class LiturgicalCalendarController {

    @Autowired
    private LiturgicalCalendarService service;

    @GetMapping
    public ResponseEntity<List<LiturgicalCalendarResponseDTO>> getAll(
        @RequestParam(required = false) String title
    ) {
        return ResponseEntity.ok().body(service.filter(title));
    }

    @GetMapping("/previous")
    public ResponseEntity<LiturgicalCalendarResponseDTO> previous( ) {
        return ResponseEntity.ok().body(service.previous());
    }
}
