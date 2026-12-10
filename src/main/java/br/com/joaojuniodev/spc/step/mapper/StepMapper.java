package br.com.joaojuniodev.spc.step.mapper;

import br.com.joaojuniodev.spc.catechist.mapper.CatechistMapper;
import br.com.joaojuniodev.spc.catechumen.mapper.CatechumenMapper;
import br.com.joaojuniodev.spc.mapper.ObjectMapper;
import br.com.joaojuniodev.spc.step.dto.request.StepRequestDTO;
import br.com.joaojuniodev.spc.step.dto.response.StepByCatechumenResponseDTO;
import br.com.joaojuniodev.spc.step.dto.response.StepResponseDTO;
import br.com.joaojuniodev.spc.step.model.Step;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.Collections;

@Component
public class StepMapper implements ObjectMapper<Step, StepResponseDTO, StepRequestDTO> {

    @Autowired
    private CatechistMapper catechistMapper;

    @Autowired
    private CatechumenMapper catechumenMapper;

    @Override
    public Step toEntity(StepRequestDTO step) {
        return new Step(step.getId(), step.getStepName(), step.getCommunityOrParish());
    }

    @Override
    public StepResponseDTO toResponse(Step entity) {
        return new StepResponseDTO(
            entity.getId(),
            entity.getStepName(),
            entity.getNameCommunityOrParish(),
            entity.getCatechists() != null
                ? entity.getCatechists().stream().map(catechistMapper::toSummary).toList()
                : Collections.emptyList(),
            entity.getCatechumens() != null
                ? entity.getCatechumens().stream().map(catechumenMapper::toStepResponse).toList()
                : Collections.emptyList()
        );
    }

    public StepByCatechumenResponseDTO toCatechumenResponse(Step entity) {
        return new StepByCatechumenResponseDTO(
            entity.getId(),
            entity.getStepName(),
            entity.getCatechists().stream().map(catechistMapper::toSummary).toList()
        );
    }
}
