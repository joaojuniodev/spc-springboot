package br.com.joaojuniodev.spc.step.controller;

import br.com.joaojuniodev.spc.step.dto.request.StepRequestDTO;
import br.com.joaojuniodev.spc.step.dto.response.StepResponseDTO;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.step.service.StepService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/steps/v1")
public class StepController {

    @Autowired
    private StepService service;

    @GetMapping
    public ResponseEntity<List<StepResponseDTO>> getAll(
        @RequestParam(required = false) NameOfTheCommunityOrParishEnum communityOrParish,
        @RequestParam(required = false) Long catechistId
    ) {
        return ResponseEntity.ok().body(service.filter(communityOrParish, catechistId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StepResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok().body(service.getById(id));
    }

    @PostMapping(
        produces = { MediaType.APPLICATION_JSON_VALUE },
        consumes = { MediaType.APPLICATION_JSON_VALUE }
    )
    public ResponseEntity<StepResponseDTO> create(@RequestBody StepRequestDTO step) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(step));
    }

    @PutMapping(
        produces = { MediaType.APPLICATION_JSON_VALUE },
        consumes = { MediaType.APPLICATION_JSON_VALUE }
    )
    public ResponseEntity<StepResponseDTO> update(@RequestBody StepRequestDTO step) {
        return ResponseEntity.ok().body(service.update(step));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StepResponseDTO> update(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
