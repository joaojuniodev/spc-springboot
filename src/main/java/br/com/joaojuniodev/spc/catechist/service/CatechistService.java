package br.com.joaojuniodev.spc.catechist.service;

import br.com.joaojuniodev.spc.catechist.dto.request.CatechistRequestDTO;
import br.com.joaojuniodev.spc.catechist.dto.response.CatechistResponseDTO;
import br.com.joaojuniodev.spc.common.exception.ConflictInTheDatabaseException;
import br.com.joaojuniodev.spc.catechist.mapper.CatechistMapper;
import br.com.joaojuniodev.spc.step.mapper.StepMapper;
import br.com.joaojuniodev.spc.step.model.Step;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.catechist.repository.CatechistRepository;
import br.com.joaojuniodev.spc.presence.repository.PresenceRepository;
import br.com.joaojuniodev.spc.step.repository.StepRepository;
import br.com.joaojuniodev.spc.catechist.repository.spec.CatechistSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatechistService {

    private final Logger logger = LoggerFactory.getLogger(CatechistService.class.getName());

    @Autowired
    private CatechistRepository repository;

    @Autowired
    private StepRepository stepRepository;

    @Autowired
    private PresenceRepository presenceRepository;

    @Autowired
    private CatechistMapper mapper;

    @Autowired
    private StepMapper stepMapper;

    public List<CatechistResponseDTO> filter(Long stepId, String username, String fullName, NameOfTheCommunityOrParishEnum communityOrParish) {

        logger.info("Filtering Catechists");

        CatechistSpecification spec = new CatechistSpecification();
        spec.addToSpecifications(stepId, username, fullName, communityOrParish);

        return this.repository
            .findAll(spec.apply())
            .stream()
            .map(this.mapper::toResponse)
            .toList();
    }

    public CatechistResponseDTO getById(Long id) {

        logger.info("Finding By Id Catechist");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        return this.mapper.toResponse(entity);
    }

    public CatechistResponseDTO create(CatechistRequestDTO catechist) {

        logger.info("Creating Catechist");

        if (catechist.getStep().getId() == null) {
            Step stepCreated = stepRepository.save(this.stepMapper.toEntity(catechist.getStep()));
            catechist.getStep().setId(stepCreated.getId());
        }

        return this.mapper.toResponse(
            this.repository.save(this.mapper.toEntity(catechist))
        );
    }

    public CatechistResponseDTO update(CatechistRequestDTO catechist) {

        logger.info("Updating Catechist");

        var entity = repository.findById(catechist.getId())
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + catechist.getId()));
        entity.setFirstName(catechist.getFirstName());
        entity.setLastName(catechist.getLastName());
        entity.setNameCommunityOrParish(catechist.getCommunityOrParish());

        if (catechist.getStep() != null) {
            Step step = stepRepository.findById(catechist.getStep().getId()).orElseThrow();
            if (catechist.getStep().getStepName() != null) {
                step.setStepName(catechist.getStep().getStepName());
            }
            if (catechist.getStep().getCommunityOrParish() != null) {
                step.setNameCommunityOrParish(catechist.getCommunityOrParish());
            }
            this.stepRepository.save(step);
        }

        return this.mapper.toResponse(
            this.repository.save(this.mapper.toEntity(catechist))
        );
    }

    public void delete(Long id) {

        logger.info("Deleting By Id Catechist");

        if (this.presenceRepository.existsByUserId(id)) {
            throw new ConflictInTheDatabaseException(
                "User Id: " + id + ", has presences linked and cannot be deleted!"
            );
        }

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));

        var stepId = entity.getStep().getId();

        var stepEntity = this.stepRepository.findById(stepId)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + stepId));

        this.repository.delete(entity);
        this.stepRepository.delete(stepEntity);
        this.repository.flush();
    }
}
