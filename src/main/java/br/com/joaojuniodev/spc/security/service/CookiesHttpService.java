package br.com.joaojuniodev.spc.security.service;

import br.com.joaojuniodev.spc.security.dto.Token;
import br.com.joaojuniodev.spc.security.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class CookiesHttpService {

    private final AuthProperties authProperties;

    public CookiesHttpService(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    public ResponseCookie createAccessCookie(Token token) {
        var cookies = authProperties.getCookies();
        return ResponseCookie.from(cookies.getAccessTokenName(), token.getAccessToken())
            .httpOnly(true)
            .secure(cookies.isSecure())
            .sameSite(cookies.getSameSite())
            .path(cookies.getAccessTokenPath())
            .maxAge(remainingLifetime(token.getValidity()))
            .build();
    }

    public ResponseCookie createRefreshCookie(Token token) {
        var cookies = authProperties.getCookies();
        return ResponseCookie.from(cookies.getRefreshTokenName(), token.getRefreshToken())
            .httpOnly(true)
            .secure(cookies.isSecure())
            .sameSite(cookies.getSameSite())
            .path(cookies.getRefreshTokenPath())
            .maxAge(remainingLifetime(token.getRefreshValidity()))
            .build();
    }

    public ResponseCookie expireAccessCookie() {
        var cookies = authProperties.getCookies();
        return expireCookie(cookies.getAccessTokenName(), cookies.getAccessTokenPath());
    }

    public ResponseCookie expireRefreshCookie() {
        var cookies = authProperties.getCookies();
        return expireCookie(cookies.getRefreshTokenName(), cookies.getRefreshTokenPath());
    }

    public String readRefreshToken(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, authProperties.getCookies().getRefreshTokenName());
        return cookie != null ? cookie.getValue() : null;
    }

    private ResponseCookie expireCookie(String name, String path) {
        return ResponseCookie.from(name, "")
            .httpOnly(true)
            .secure(authProperties.getCookies().isSecure())
            .sameSite(authProperties.getCookies().getSameSite())
            .path(path)
            .maxAge(Duration.ZERO)
            .build();
    }

    private Duration remainingLifetime(Date expiresAt) {
        long seconds = Duration.between(
            Instant.now(),
            expiresAt.toInstant()
        ).getSeconds();

        return Duration.ofSeconds(Math.max(0, seconds));
    }
}
