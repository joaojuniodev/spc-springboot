package br.com.joaojuniodev.spc.security.dto;

import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;

import java.util.List;

public record AuthenticatedUser(
    String username,
    String fullName,
    NameOfTheCommunityOrParishEnum communityOrParish,
    List<String> roles,
    Boolean authenticated
) {}