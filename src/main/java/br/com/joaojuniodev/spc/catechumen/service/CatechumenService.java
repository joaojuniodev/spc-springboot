package br.com.joaojuniodev.spc.catechumen.service;

import br.com.joaojuniodev.spc.step.repository.StepRepository;
import br.com.joaojuniodev.spc.presence.repository.PresenceRepository;
import br.com.joaojuniodev.spc.mass.service.MassService;
import br.com.joaojuniodev.spc.mass.repository.MassRepository;
import br.com.joaojuniodev.spc.liturgicalcalendar.repository.LiturgicalCalendarRepository;
import br.com.joaojuniodev.spc.catechumen.repository.CatechumenRepository;
import br.com.joaojuniodev.spc.catechist.service.CatechistService;
import br.com.joaojuniodev.spc.catechumen.controller.CatechumenController;
import br.com.joaojuniodev.spc.catechumen.dto.request.CatechumenRequestDTO;
import br.com.joaojuniodev.spc.catechumen.dto.request.ParamsAPI;
import br.com.joaojuniodev.spc.catechist.dto.response.CatechistResponseDTO;
import br.com.joaojuniodev.spc.catechumen.dto.response.CatechumenDashboardResponseDTO;
import br.com.joaojuniodev.spc.catechumen.dto.response.CatechumenResponseDTO;
import br.com.joaojuniodev.spc.common.exception.UnauthorizedOperationException;
import br.com.joaojuniodev.spc.catechumen.mapper.CatechumenMapper;
import br.com.joaojuniodev.spc.catechumen.model.Catechumen;
import br.com.joaojuniodev.spc.liturgicalcalendar.model.LiturgicalCalendar;
import br.com.joaojuniodev.spc.mass.model.Mass;
import br.com.joaojuniodev.spc.catechumen.repository.spec.CatechumenSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CatechumenService {

    private final Logger logger = LoggerFactory.getLogger(CatechumenService.class.getName());

    @Autowired
    private CatechumenRepository repository;

    @Autowired
    private StepRepository stepRepository;

    @Autowired
    private LiturgicalCalendarRepository liturgicalCalendarRepository;

    @Autowired
    private PresenceRepository presenceRepository;

    @Autowired
    private MassService massService;

    @Autowired
    private MassRepository massRepository;

    @Autowired
    private CatechistService catechistService;

    @Autowired
    private CatechumenMapper mapper;

    @Autowired
    private PagedResourcesAssembler<CatechumenResponseDTO> assembler;

    @Transactional(readOnly = true)
    public List<CatechumenResponseDTO> getAll() {

        logger.info("Getting All Catechumens");

        return repository.findAll()
            .stream()
            .map(mapper::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public PagedModel<EntityModel<CatechumenResponseDTO>> filter(ParamsAPI paramsAPI, Pageable pageable) {

        logger.info("Filtering Catechumens by Pageable");

        List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar = liturgicalCalendarRepository.findAll();
        List<Mass> masses = massRepository.findAll();

        CatechumenSpecification spec = new CatechumenSpecification();
        spec.addToSpecifications(paramsAPI.getFullName(), paramsAPI.getStepId(), paramsAPI.getCatechistId(), paramsAPI.getCommunityOrParish());

        var catechumens = this.repository.findAll(spec.apply(), pageable);
        var presenceCounts = catechumens.isEmpty()
            ? Map.<Long, Long>of()
            : toPresenceCountMap(presenceRepository.countByCatechumenIds(
                catechumens.getContent().stream().map(Catechumen::getId).toList()
            ));
        int totalMasses = massService.getTotalMasses(totalDatesOfLiturgicalCalendar, masses);
        int occurredMasses = massService.getMassesToThisToday(totalDatesOfLiturgicalCalendar, masses);
        return buildPagedModel(paramsAPI, pageable, catechumens, presenceCounts, totalMasses, occurredMasses);
    }

    @Transactional(readOnly = true)
    public CatechumenDashboardResponseDTO retrieveDashboard() {
        logger.info("Retrieve Dashboard by Catechumens");

        List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar = liturgicalCalendarRepository.findAll();
        List<Mass> masses = massRepository.findAll();
        var presenceCounts = toPresenceCountMap(presenceRepository.countByCatechumen());
        int totalMasses = massService.getTotalMasses(totalDatesOfLiturgicalCalendar, masses);
        int occurredMasses = massService.getMassesToThisToday(totalDatesOfLiturgicalCalendar, masses);

        var catechumens = this.repository.findAll()
            .stream()
            .map(catechumen -> {
                var dto = this.mapper.toResponse(catechumen);
                processFrequency(dto, presenceCounts.getOrDefault(dto.getId(), 0L), totalMasses, occurredMasses);
                return dto;
            })
            .toList();

        final Integer totalCatechumens = catechumens.size();
        final Double mediumFrequency = calculateMediumFrequency(catechumens);
        final Integer inAttention = catechumensInAttention(catechumens);
        final Integer massesOccurred = occurredMasses;

        
        return new CatechumenDashboardResponseDTO(totalCatechumens, mediumFrequency, inAttention, totalMasses, massesOccurred);
    }

    @Transactional(readOnly = true)
    public CatechumenResponseDTO getById(Long id, Principal principal) {

        logger.info("Finding By Id Catechumen");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));

        ensureCatechumenBelongsToCatechist(entity, principal);

        List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar = liturgicalCalendarRepository.findAll();
        List<Mass> masses = massRepository.findAll();

        int totalMasses = massService.getTotalMasses(totalDatesOfLiturgicalCalendar, masses);
        int occurredMasses = massService.getMassesToThisToday(totalDatesOfLiturgicalCalendar, masses);
        return processFrequency(this.mapper.toResponse(entity), presenceRepository.countByCatechumenId(id), totalMasses, occurredMasses);
    }

    public CatechumenResponseDTO update(CatechumenRequestDTO catechumen) {

        logger.info("Updating Catechumen");

        var step = catechumen.getStepId() != null
            ? this.stepRepository.findById(catechumen.getStepId()).orElseThrow()
            : null;

        var entity = this.repository.findById(catechumen.getId())
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + catechumen.getId()));
        entity.setFirstName(catechumen.getFirstName());
        entity.setLastName(catechumen.getLastName());

        if (step != null) entity.setStep(step);

        return this.mapper.toResponse(
            this.repository.save(this.mapper.toEntity(catechumen))
        );
    }

    public CatechumenResponseDTO create(CatechumenRequestDTO catechumen) {

        logger.info("Creating Catechumen");

        return this.mapper.toResponse(
            this.repository.save(this.mapper.toEntity(catechumen))
        );
    }

    public void delete(Long id) {

        logger.info("Deleting By Id Catechumen");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        this.repository.delete(entity);
    }

    private PagedModel<EntityModel<CatechumenResponseDTO>> buildPagedModel(
        ParamsAPI params,
        Pageable pageable,
        Page<Catechumen> catechumens,
        Map<Long, Long> presenceCounts,
        int totalMasses,
        int occurredMasses
    ) {
        Page<CatechumenResponseDTO> dtos = catechumens.map(catechumen -> {
            var dto = this.mapper.toResponse(catechumen);
            processFrequency(dto, presenceCounts.getOrDefault(dto.getId(), 0L), totalMasses, occurredMasses);
            return dto;
        });

        Link filterAllLink = WebMvcLinkBuilder.linkTo(
            WebMvcLinkBuilder.methodOn(CatechumenController.class)
                .filter(
                    pageable.getPageNumber(),
                    pageable.getPageSize(),
                    String.valueOf(pageable.getSort()),
                    params.getFullName(),
                    params.getStepId(),
                    params.getCatechistId(),
                    params.getCommunityOrParish()
                ))
            .withSelfRel();

        return assembler.toModel(dtos, filterAllLink);
    }

    private CatechumenResponseDTO processFrequency(CatechumenResponseDTO catechumen, long presencesAtMasses, int totalMasses, int totalMassesToThisToday) {
        if (totalMasses < 1 || totalMassesToThisToday < 1 || presencesAtMasses < 1) {
            catechumen.setCurrentFrequency(0);
            catechumen.setTotalFrequency(0);
            catechumen.setPresences((int) presencesAtMasses);
            catechumen.setAbsences(Math.max(0, totalMassesToThisToday - (int) presencesAtMasses));
            return catechumen;
        }

        final int CURRENT_FREQUENCY = (int) (presencesAtMasses * 100 / totalMassesToThisToday);
        final int TOTAL_FREQUENCY = (int) (presencesAtMasses * 100 / totalMasses);
        final int ABSENCES = totalMassesToThisToday - (int) presencesAtMasses;

        catechumen.setCurrentFrequency(CURRENT_FREQUENCY);
        catechumen.setTotalFrequency(TOTAL_FREQUENCY);
        catechumen.setPresences((int) presencesAtMasses);
        catechumen.setAbsences(ABSENCES);

        return catechumen;
    }

    private Map<Long, Long> toPresenceCountMap(List<PresenceRepository.CatechumenPresenceCount> counts) {
        return counts.stream()
            .collect(Collectors.toMap(
                PresenceRepository.CatechumenPresenceCount::getCatechumenId,
                PresenceRepository.CatechumenPresenceCount::getPresenceCount
            ));
    }

    private Double calculateMediumFrequency(List<CatechumenResponseDTO> catechumens) {
        if (catechumens.isEmpty()) return 0.0;
        double frequency = 0;
        for (CatechumenResponseDTO catechumen : catechumens) {
            frequency += catechumen.getCurrentFrequency();
        }
        return frequency / catechumens.size();
    }

    private Integer catechumensInAttention(List<CatechumenResponseDTO> catechumens) {
        int inAttention = 0;
        for (CatechumenResponseDTO catechumen : catechumens) {
            if (catechumen.getCurrentFrequency() < 50) {
                inAttention++;
            }
        }
        return inAttention;
    }

    private void ensureCatechumenBelongsToCatechist(Catechumen catechumen, Principal principal) {
        CatechistResponseDTO catechist = null;
        var resultFilter = catechistService.filter(null, principal.getName(), null, null);
        if (!resultFilter.isEmpty()) catechist = resultFilter.get(0);

        if (catechist != null && catechist.getStep().getId() != catechumen.getStep().getId()) {
            throw new UnauthorizedOperationException("O catequizando não percente a este catequista");
        }
    }
}
