package br.com.joaojuniodev.spc.data.dtos.security;

import br.com.joaojuniodev.spc.models.enums.NameOfTheCommunityOrParishEnum;

import java.util.List;

public record AuthenticatedUser(
    String username,
    String fullName,
    NameOfTheCommunityOrParishEnum communityOrParish,
    List<String> roles,
    Boolean authenticated
) {}