package br.com.joaojuniodev.spc.presence.service;

import br.com.joaojuniodev.spc.notification.service.NotificationService;
import br.com.joaojuniodev.spc.presence.dto.request.PresenceRequestDTO;
import br.com.joaojuniodev.spc.presence.dto.response.PresenceRegisterDTO;
import br.com.joaojuniodev.spc.presence.dto.response.PresenceRegisterRetroactiveDTO;
import br.com.joaojuniodev.spc.presence.dto.response.PresenceResponseDTO;
import br.com.joaojuniodev.spc.presence.dto.response.PresenceUserSummaryDTO;
import br.com.joaojuniodev.spc.common.exception.ConflictInTheDatabaseException;
import br.com.joaojuniodev.spc.common.exception.NotFoundException;
import br.com.joaojuniodev.spc.common.exception.RequiredFieldsException;
import br.com.joaojuniodev.spc.presence.mapper.PresenceMapper;
import br.com.joaojuniodev.spc.catechumen.model.Catechumen;
import br.com.joaojuniodev.spc.mass.model.Mass;
import br.com.joaojuniodev.spc.presence.model.Presence;
import br.com.joaojuniodev.spc.security.model.User;
import br.com.joaojuniodev.spc.common.enums.PresenceStatusEnum;
import br.com.joaojuniodev.spc.catechumen.repository.CatechumenRepository;
import br.com.joaojuniodev.spc.mass.repository.MassRepository;
import br.com.joaojuniodev.spc.presence.repository.PresenceRepository;
import br.com.joaojuniodev.spc.presence.repository.spec.PresenceSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PresenceService {

    private final Logger logger = LoggerFactory.getLogger(PresenceService.class.getName());

    @Autowired
    private PresenceRepository repository;

    @Autowired
    private CatechumenRepository catechumenRepository;

    @Autowired
    private MassRepository massRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PresenceMapper mapper;

    @Transactional(readOnly = true)
    public List<PresenceResponseDTO> filter(Long catechumenId, Long massId, String titleMass, String fullNameCatechumen) {

        logger.info("Filtering All Presences");

        PresenceSpecification spec = new PresenceSpecification();
        spec.addToSpecifications(catechumenId, massId, titleMass, fullNameCatechumen);

        return this.repository
            .findAll(spec.apply())
            .stream()
            .map(this.mapper::toResponse)
            .toList();
    }

    public PresenceResponseDTO getById(Long id) {

        logger.info("Finding By Id Presence");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        return this.mapper.toResponse(entity);
    }

    public PresenceRegisterDTO registerPresences(List<PresenceRequestDTO> presences) {

        logger.info("Registering Presences");

        presences.forEach(this::register);

        User user = getAuthenticatedUser();
        Integer numberOfCatechumens = presences.size();
        Long massId = presences.stream().findFirst().get().getMassId();

        notificationService.notifyPresenceRegistered(
            user.getUsername(),
            user.getFullName(),
            presences.size(),
            massId
        );

        return new PresenceRegisterDTO(user.getUsername(), user.getFullName(), numberOfCatechumens);
    }

    public PresenceRegisterRetroactiveDTO registerRetroactive(PresenceRequestDTO presence) {

        logger.info("Registering Presence retroactive");

        register(presence);

        User user = getAuthenticatedUser();

        Catechumen catechumen = catechumenRepository.findById(presence.getCatechumenId())
            .orElseThrow(() -> new NotFoundException("Catechumen ID: " + presence.getCatechumenId() + " not found"));
        Mass mass = massRepository.findById(presence.getMassId())
            .orElseThrow(() -> new NotFoundException("Mass ID: " + presence.getMassId() + " not found"));

        String catechumenFullName = catechumen.getFirstName() + " " + catechumen.getLastName();
        String massTitle = mass.getTitle();
        Long massId = mass.getId();

        notificationService.notifyPresenceRetroactiveRegistered(
            user.getUsername(),
            user.getFullName(),
            catechumenFullName,
            massTitle,
            massId
        );

        return new PresenceRegisterRetroactiveDTO(
            user.getUsername(),
            user.getFullName(),
            catechumenFullName,
            presence.getJustification()
        );
    }

    private void register(PresenceRequestDTO presence) {
        Presence entity = this.mapper.toEntity(presence);

        boolean isPresent = verifyAttendanceExists(entity);

        if (!isPresent) {
            ensureJustification(presence.getStatus(), presence.getJustification());
            this.repository.save(entity);
            markMassAsRegisteredAttendance(presence);
        }
    }

    public List<PresenceUserSummaryDTO> getSummaryByMass(Long massId) {

        logger.info("Finding User Summary by Mass");

        return this.repository.findUserSummaryByMassId(massId);
    }

    public PresenceResponseDTO update(PresenceRequestDTO presence) {

        logger.info("Updating Presence");

        var catechumen = presence.getCatechumenId() != null
            ? catechumenRepository.findById(presence.getCatechumenId()).orElseThrow()
            : null;

        var mass = presence.getMassId() != null
            ? massRepository.findById(presence.getMassId()).orElseThrow()
            : null;

        var entity = this.repository.findById(presence.getId())
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + presence.getId()));
        entity.setCatechumen(catechumen);
        entity.setMass(mass);
        entity.setJustification(presence.getJustification());
        entity.setStatus(presence.getStatus());

        return this.mapper.toResponse(this.repository.save(entity));
    }

    public void delete(Long id) {

        logger.info("Deleting By Id Presence");

        var entity = this.repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found this ID: " + id));
        this.repository.delete(entity);
    }

    private User getAuthenticatedUser() {
        return (User) SecurityContextHolder
            .getContext()
            .getAuthentication()
            .getPrincipal();
    }

    private boolean verifyAttendanceExists(Presence entity) {
        return this.repository.existsByMassIdAndCatechumenId(
            entity.getMass().getId(),
            entity.getCatechumen().getId()
        );
    }

    private void markMassAsRegisteredAttendance(PresenceRequestDTO presence) {
        Mass massWithRegisteredPresence = massRepository.findById(presence.getMassId())
            .orElseThrow(() -> new NotFoundException("Mass ID: " + presence.getMassId() + " not found"));
        massWithRegisteredPresence.setRegisteredAttendance(true);
        massRepository.save(massWithRegisteredPresence);
    }

    private void ensureJustification(PresenceStatusEnum status, String justification) {
        if ((status.equals(PresenceStatusEnum.PRESENT_LATE) || status.equals(PresenceStatusEnum.ABSENT)) && justification == null) {
            throw new RequiredFieldsException("Justify the recurring delay in registering attendance");
        }
    }
}
