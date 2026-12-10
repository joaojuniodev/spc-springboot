package br.com.joaojuniodev.spc.catechist.controller;

import br.com.joaojuniodev.spc.catechist.dto.request.CatechistRequestDTO;
import br.com.joaojuniodev.spc.catechist.dto.response.CatechistResponseDTO;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.catechist.service.CatechistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catechists/v1")
public class CatechistController {

    @Autowired
    private CatechistService service;

    @GetMapping
    public ResponseEntity<List<CatechistResponseDTO>> getAll(
        @RequestParam(required = false) Long stepId,
        @RequestParam(required = false) String username,
        @RequestParam(required = false) String fullName,
        @RequestParam(required = false) NameOfTheCommunityOrParishEnum communityOrParish
    ) {
        return ResponseEntity.ok().body(service.filter(stepId, username, fullName, communityOrParish));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CatechistResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok().body(service.getById(id));
    }

    @PostMapping(
        produces = { MediaType.APPLICATION_JSON_VALUE },
        consumes = { MediaType.APPLICATION_JSON_VALUE }
    )
    public ResponseEntity<CatechistResponseDTO> create(@RequestBody CatechistRequestDTO catechist) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(catechist));
    }

    @PutMapping(
        produces = { MediaType.APPLICATION_JSON_VALUE },
        consumes = { MediaType.APPLICATION_JSON_VALUE }
    )
    public ResponseEntity<CatechistResponseDTO> update(@RequestBody CatechistRequestDTO catechist) {
        return ResponseEntity.ok().body(service.update(catechist));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
