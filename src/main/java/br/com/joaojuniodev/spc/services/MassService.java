package br.com.joaojuniodev.spc.services;

import br.com.joaojuniodev.spc.data.dtos.request.MassRequestDTO;
import br.com.joaojuniodev.spc.data.dtos.response.mass.MassResponseDTO;
import br.com.joaojuniodev.spc.data.dtos.response.mass.NumberOfMassesDTO;
import br.com.joaojuniodev.spc.exceptions.ConflictInTheDatabaseException;
import br.com.joaojuniodev.spc.mapper.ObjectMapperManually;
import br.com.joaojuniodev.spc.models.LiturgicalCalendar;
import br.com.joaojuniodev.spc.models.Mass;
import br.com.joaojuniodev.spc.models.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.repositories.LiturgicalCalendarRepository;
import br.com.joaojuniodev.spc.repositories.MassRepository;
import br.com.joaojuniodev.spc.repositories.PresenceRepository;
import br.com.joaojuniodev.spc.repositories.specs.MassSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class MassService {

    private final Logger logger = LoggerFactory.getLogger(MassService.class.getName());

    @Autowired
    private MassRepository repository;

    @Autowired
    private PresenceRepository presenceRepository;

    @Autowired
    private LiturgicalCalendarRepository liturgicalCalendarRepository;

    @Autowired
    private ObjectMapperManually mapper;

    public List<MassResponseDTO> filter(NameOfTheCommunityOrParishEnum communityOrParish, String title, LocalDateTime occurredUntil, LocalDateTime occurredUntilByMassTitle) {

        logger.info("Filtering All Masses");

        MassSpecification spec = new MassSpecification();
        spec.addToSpecifications(communityOrParish, title, occurredUntil, occurredUntilByMassTitle);

        return this.repository
            .findAll(spec.apply())
            .stream()
            .map(this.mapper::convertMassEntityToResponseDTO)
            .toList();
    }

    public MassResponseDTO getById(Long id) {

        logger.info("Finding by Id Mass");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        return this.mapper.convertMassEntityToResponseDTO(entity);
    }

    public List<LocalDateTime> getMassesDatesByCommunityOrParish(NameOfTheCommunityOrParishEnum communityOrParish) {
        logger.info("Finding Masses Dates by Community or Parish");

        List<LocalDateTime> dates;

        if (communityOrParish != null) {
            dates = repository.findAllMassesDatesByCommunityOrParish(communityOrParish);
        } else {
            dates = repository.findAllMassesDates();
        }

        return dates.stream()
            .sorted(Comparator.comparing(LocalDateTime::toLocalTime))
            .toList();
    }

    public NumberOfMassesDTO getNumberOfMasses() {
        logger.info("Finding for number of Masses");

        var totalDatesOfLiturgicalCalendar = liturgicalCalendarRepository.findAll();
        List<Mass> masses = repository.findAll();

        var totalMasses = getTotalMasses(totalDatesOfLiturgicalCalendar, masses);
        var totalMassesToThisToday = getMassesToThisToday(totalDatesOfLiturgicalCalendar, masses);
        return new NumberOfMassesDTO(totalMasses, totalMassesToThisToday);
    }

    public Integer getTotalMasses(List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar, List<Mass> masses) {
        return returnedMassLength(masses, totalDatesOfLiturgicalCalendar);
    }

    public Integer getMassesToThisToday(List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar, List<Mass> masses) {
        var today = LocalDateTime.now();

        List<Mass> occurredMasses = masses.stream()
            .filter(mass -> hasOccurredUntil(mass, today))
            .toList();
        return returnedMassLength(occurredMasses, totalDatesOfLiturgicalCalendar);
    }

    private int returnedMassLength(List<Mass> masses, List<LiturgicalCalendar> totalDatesOfLiturgicalCalendar) {
        var counterMass = new ArrayList<Long>();

        masses.stream().forEach(mass -> {
            totalDatesOfLiturgicalCalendar.stream().forEach(liturgicalCalendar -> {
                if (Objects.equals(liturgicalCalendar.getId(), mass.getMassOfLiturgicalCalendar().getId())) {
                    if (!counterMass.contains(liturgicalCalendar.getId())) {
                        counterMass.add(liturgicalCalendar.getId());
                    }
                }
            });
        });

        return counterMass.toArray().length;
    }

    private boolean hasOccurredUntil(Mass mass, LocalDateTime occurredUntil) {
        LocalDateTime startDate = LocalDateTime.of(2026, 1, 1, 0, 0);

        return !mass.getDateTime().isBefore(startDate)
            && !mass.getDateTime().isAfter(occurredUntil);
    }

    public MassResponseDTO create(MassRequestDTO mass) {

        logger.info("Creating Mass");

        LocalDateTime dateTimeThisCreatedMass = LocalDateTime.parse(mass.getDateTime());

        for (Mass m : this.repository.findAll()) {
            if (m.getDateTime().equals(dateTimeThisCreatedMass) && m.getLocation().equals(mass.getLocation())) {
                throw new RuntimeException("Já existe missa neste dia e horário");
            }
        }

        return this.mapper.convertMassEntityToResponseDTO(
            this.repository.save(this.mapper.convertMassRequestToEntity(mass))
        );
    }

    public MassResponseDTO update(MassRequestDTO mass) {

        logger.info("Updating Mass");

        var entity = this.repository.findById(mass.getId())
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + mass.getId()));

        var massOfLiturgicalCalendar = this.liturgicalCalendarRepository.findById(mass.getMassOfLiturgicalCalendarId())
            .orElseThrow(() -> new RuntimeException("Not found Mass of Liturgical Calendar this ID: " + mass.getId()));

        entity.setTitle(massOfLiturgicalCalendar.getTitle());
        entity.setDateTime(LocalDateTime.parse(mass.getDateTime()));

        return this.mapper.convertMassEntityToResponseDTO(this.repository.save(entity));
    }

    public void delete(Long id) {

        logger.info("Deleting By Id Mass");

        var existsPresenceByMassId = presenceRepository.existsByMassId(id);

        if (existsPresenceByMassId) {
            throw new ConflictInTheDatabaseException("Existem presenças registradas a essa Missa");
        }

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        this.repository.delete(entity);
    }
}