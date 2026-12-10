package br.com.joaojuniodev.spc.step.service;

import br.com.joaojuniodev.spc.step.dto.request.StepRequestDTO;
import br.com.joaojuniodev.spc.step.dto.response.StepResponseDTO;
import br.com.joaojuniodev.spc.step.mapper.StepMapper;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.catechist.repository.CatechistRepository;
import br.com.joaojuniodev.spc.step.repository.StepRepository;
import br.com.joaojuniodev.spc.step.repository.spec.StepSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StepService {

    private final Logger logger = LoggerFactory.getLogger(StepService.class.getName());

    @Autowired
    private StepRepository repository;

    @Autowired
    private StepMapper mapper;

    @Transactional(readOnly = true)
    public List<StepResponseDTO> filter(NameOfTheCommunityOrParishEnum communityOrParish, Long catechistId) {

        logger.info("Filtering All Steps");

        StepSpecification spec = new StepSpecification();
        spec.addToSpecifications(communityOrParish, catechistId);

        return this.repository
            .findAll(spec.apply())
            .stream()
            .map(this.mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public StepResponseDTO getById(Long id) {

        logger.info("Finding By Id Step");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        return this.mapper.toResponse(entity);
    }

    public StepResponseDTO create(StepRequestDTO step) {

        logger.info("Creating Step");

        return this.mapper.toResponse(
            this.repository.save(this.mapper.toEntity(step))
        );
    }

    public StepResponseDTO update(StepRequestDTO step) {

        logger.info("Updating Step");

        var entity = this.repository.findById(step.getId())
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + step.getId()));
        entity.setNameCommunityOrParish(step.getCommunityOrParish());

        return this.mapper.toResponse(this.repository.save(entity));
    }

    public void delete(Long id) {

        logger.info("Deleting By Id Step");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        this.repository.delete(entity);
    }
}
