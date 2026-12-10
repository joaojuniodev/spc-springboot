package br.com.joaojuniodev.spc.infrastructure.security;

import br.com.joaojuniodev.spc.common.exception.InvalidJwtAuthenticationException;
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