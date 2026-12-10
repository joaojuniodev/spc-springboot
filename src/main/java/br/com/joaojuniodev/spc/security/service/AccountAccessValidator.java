package br.com.joaojuniodev.spc.security.service;

import br.com.joaojuniodev.spc.security.exception.InvalidJwtAuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;

public class AccountAccessValidator {

    private AccountAccessValidator() {}

    public static void validate(UserDetails user) {
        if (!user.isEnabled()
            || !user.isAccountNonLocked()
            || !user.isAccountNonExpired()
            || !user.isCredentialsNonExpired()) {

            throw new InvalidJwtAuthenticationException("Conta indisponível para autenticação");
        }
    }
}