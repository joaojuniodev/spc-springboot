package br.com.joaojuniodev.spc.catechist.mapper;

import br.com.joaojuniodev.spc.catechist.dto.request.CatechistRequestDTO;
import br.com.joaojuniodev.spc.catechist.dto.response.CatechistResponseDTO;
import br.com.joaojuniodev.spc.catechist.dto.response.CatechistSummaryDTO;
import br.com.joaojuniodev.spc.catechist.model.Catechist;
import br.com.joaojuniodev.spc.mapper.ObjectMapper;
import br.com.joaojuniodev.spc.step.dto.response.StepOfCatechistResponseDTO;
import br.com.joaojuniodev.spc.step.repository.StepRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CatechistMapper implements ObjectMapper<Catechist, CatechistResponseDTO, CatechistRequestDTO> {

    @Autowired
    private StepRepository stepRepository;

    @Override
    public Catechist toEntity(CatechistRequestDTO catechist) {
        var step = stepRepository.findById(catechist.getStep().getId()).get();
        return new Catechist(
            catechist.getId(),
            catechist.getFirstName(),
            catechist.getLastName(),
            catechist.getCommunityOrParish(),
            step
        );
    }

    @Override
    public CatechistResponseDTO toResponse(Catechist entity) {
        var user = entity.getUser();
        var stepDTO = entity.getStep() != null
            ? new StepOfCatechistResponseDTO(entity.getStep().getId(), entity.getStep().getStepName())
            : null;
        return new CatechistResponseDTO(
            entity.getId(),
            user != null ? user.getUsername() : null,
            entity.getFirstName(),
            entity.getLastName(),
            entity.getNameCommunityOrParish(),
            stepDTO
        );
    }

    public CatechistSummaryDTO toSummary(Catechist entity) {
        return new CatechistSummaryDTO(entity.getId(), entity.getFirstName(), entity.getLastName());
    }
}
