package br.com.joaojuniodev.spc.notification.mapper;

import br.com.joaojuniodev.spc.common.enums.NotificationReferenceType;
import br.com.joaojuniodev.spc.common.enums.NotificationType;
import br.com.joaojuniodev.spc.mapper.ResponseMapper;
import br.com.joaojuniodev.spc.notification.dto.response.NotificationDTO;
import br.com.joaojuniodev.spc.notification.model.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper implements ResponseMapper<Notification, NotificationDTO> {

    public Notification toEntity(String username, NotificationDTO dto) {
        return new Notification(
            username,
            NotificationType.valueOf(dto.type()),
            dto.title(),
            dto.body(),
            false,
            dto.referenceId(),
            dto.referenceType() != null
                ? NotificationReferenceType.valueOf(dto.referenceType())
                : null
        );
    }

    @Override
    public NotificationDTO toResponse(Notification entity) {
        return new NotificationDTO(
            entity.getId(),
            entity.getType().name(),
            entity.getTitle(),
            entity.getBody(),
            entity.getReferenceId(),
            entity.getReferenceType() != null
                ? entity.getReferenceType().name()
                : null,
            entity.getIsRead(),
            entity.getCreatedAt()
        );
    }
}
