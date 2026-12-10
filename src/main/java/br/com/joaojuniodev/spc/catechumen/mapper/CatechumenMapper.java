package br.com.joaojuniodev.spc.catechumen.mapper;

import br.com.joaojuniodev.spc.catechist.mapper.CatechistMapper;
import br.com.joaojuniodev.spc.catechist.repository.CatechistRepository;
import br.com.joaojuniodev.spc.catechumen.dto.request.CatechumenRequestDTO;
import br.com.joaojuniodev.spc.catechumen.dto.response.CatechumenResponseByPresenceDTO;
import br.com.joaojuniodev.spc.catechumen.dto.response.CatechumenResponseByStepDTO;
import br.com.joaojuniodev.spc.catechumen.dto.response.CatechumenResponseDTO;
import br.com.joaojuniodev.spc.catechumen.model.Catechumen;
import br.com.joaojuniodev.spc.mapper.ObjectMapper;
import br.com.joaojuniodev.spc.step.dto.response.StepByCatechumenResponseDTO;
import br.com.joaojuniodev.spc.step.model.Step;
import br.com.joaojuniodev.spc.step.repository.StepRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Component
public class CatechumenMapper implements ObjectMapper<Catechumen, CatechumenResponseDTO, CatechumenRequestDTO> {

    @Autowired
    private StepRepository stepRepository;

    @Autowired
    private CatechistRepository catechistRepository;

    @Autowired
    private CatechistMapper catechistMapper;

    @Override
    public Catechumen toEntity(CatechumenRequestDTO catechumen) {
        Step step = null;
        if (catechumen.getStepId() != null) step = stepRepository.findById(catechumen.getStepId()).orElseThrow();
        return new Catechumen(
            catechumen.getId(),
            catechumen.getFirstName(),
            catechumen.getLastName(),
            LocalDate.parse(catechumen.getBirthDate()),
            catechumen.getNameCommunityOrParish(),
            step
        );
    }

    @Override
    public CatechumenResponseDTO toResponse(Catechumen entity) {
        return new CatechumenResponseDTO(
            entity.getId(),
            entity.getFirstName(),
            entity.getLastName(),
            entity.getBirthDate(),
            entity.getNameCommunityOrParish(),
            new StepByCatechumenResponseDTO(
                entity.getStep().getId(),
                entity.getStep().getStepName(),
                entity.getStep().getCatechists().stream().map(catechistMapper::toSummary).toList()
            )
        );
    }

    @Transactional
    public CatechumenResponseByPresenceDTO toPresenceResponse(Catechumen entity) {
        var catechists = catechistRepository.findByStepId(entity.getStep().getId());
        return new CatechumenResponseByPresenceDTO(
            entity.getId(),
            entity.getFirstName()+" "+entity.getLastName(),
            entity.getStep().getStepName(),
            catechists.stream().map(catechistMapper::toSummary).toList()
        );
    }

    public CatechumenResponseByStepDTO toStepResponse(Catechumen catechumen) {
        return new CatechumenResponseByStepDTO(catechumen.getId(), catechumen.getFirstName(), catechumen.getLastName(), catechumen.getBirthDate());
    }
}
