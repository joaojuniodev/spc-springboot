package br.com.joaojuniodev.spc.presence.dto.response;

import java.time.LocalDateTime;

public record PresenceUserSummaryDTO(
    String username,
    String fullName,
    Long massId,
    Long totalCatechumens,
    LocalDateTime registeredAt
) {}