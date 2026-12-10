package br.com.joaojuniodev.spc.auth.controller;

import br.com.joaojuniodev.spc.auth.dto.Token;
import br.com.joaojuniodev.spc.auth.dto.RegisterUserDTO;
import br.com.joaojuniodev.spc.auth.dto.CatechistCredentialsDTO;
import br.com.joaojuniodev.spc.auth.dto.AuthenticatedUser;
import br.com.joaojuniodev.spc.auth.dto.AccountCredentialsDTO;
import br.com.joaojuniodev.spc.user.dto.response.UserResponseDTO;
import br.com.joaojuniodev.spc.common.exception.InvalidJwtAuthenticationException;
import br.com.joaojuniodev.spc.auth.service.AuthService;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.coyote.Response;
import org.apache.tomcat.util.http.parser.HttpParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService service;

    @Autowired
    private CookieCsrfTokenRepository csrfTokenRepository;

    @Value("${security.cookie.secure}")
    private boolean cookieSecure;

    @Value("${security.cookie.same-site}")
    private String cookieSameSite;

    @GetMapping("/me")
    public ResponseEntity<AuthenticatedUser> me(Authentication authentication) {
        return ResponseEntity.ok(service.me(authentication.getName()));
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        @CookieValue(name = "spc_refresh", required = false) String refreshToken,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        service.logout(refreshToken);

        csrfTokenRepository.saveToken(null, request, response);

        return ResponseEntity.noContent()
            .header(
                HttpHeaders.SET_COOKIE,
                expireCookie("spc_access", "/", true).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                expireCookie("spc_refresh", "/auth", true).toString()
            )
            .build();
    }

    @PostMapping("/sign")
    public ResponseEntity<?> signIn(
        @RequestBody AccountCredentialsDTO credentials,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        if (credentialsIsInvalid(credentials)) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid client request");
        var token = service.signIn(credentials);

        if (token == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");

        rotateCsrfToken(request, response);

        return ResponseEntity.ok()
            .header(
                HttpHeaders.SET_COOKIE,
                createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                createRefreshCookie(token).toString()
            )
            .body(buildResponse(token));
    }

    @PostMapping("/catechist")
    public ResponseEntity<?> byCatechist(
        @RequestBody CatechistCredentialsDTO credentials,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        if (credentialsCatechistIsInvalid(credentials)) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid client request");
        var token = service.signInCatechist(credentials);

        if (token == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");

        rotateCsrfToken(request, response);

        return ResponseEntity.ok()
            .header(
                HttpHeaders.SET_COOKIE,
                createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                createRefreshCookie(token).toString()
            )
            .body(buildResponse(token));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(
        @CookieValue(name = "spc_refresh", required = false) String refreshToken,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        parametersIsInvalid(refreshToken);

        var token = service.refreshToken(refreshToken);

        rotateCsrfToken(request, response);

        return ResponseEntity.ok()
            .header(
                HttpHeaders.SET_COOKIE,
                createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                createRefreshCookie(token).toString()
            )
            .body(buildResponse(token));
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@RequestBody RegisterUserDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.register(dto));
    }

    private AuthenticatedUser buildResponse(Token token) {
        return new AuthenticatedUser(
            token.getUsername(),
            token.getFullName(),
            token.getCommunityOrParish(),
            token.getRoles(),
            token.getAuthenticated()
        );
    }

    private ResponseCookie createAccessCookie(Token token) {
        return ResponseCookie.from("spc_access", token.getAccessToken())
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite(cookieSameSite)
            .path("/")
            .maxAge(remainingLifetime(token.getValidity()))
            .build();
    }

    private ResponseCookie createRefreshCookie(Token token) {
        return ResponseCookie.from("spc_refresh", token.getRefreshToken())
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite(cookieSameSite)
            .path("/auth")
            .maxAge(remainingLifetime(token.getRefreshValidity()))
            .build();
    }

    private Duration remainingLifetime(Date expiresAt) {
        long seconds = Duration.between(
            Instant.now(),
            expiresAt.toInstant()
        ).getSeconds();

        return Duration.ofSeconds(Math.max(0, seconds));
    }

    private ResponseCookie expireCookie(String name, String path, boolean httpOnly) {
        return ResponseCookie.from(name, "")
            .httpOnly(httpOnly)
            .secure(cookieSecure)
            .sameSite(cookieSameSite)
            .path(path)
            .maxAge(Duration.ZERO)
            .build();
    }

    private void rotateCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken newToken = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(newToken, request, response);
    }

    static boolean credentialsIsInvalid(AccountCredentialsDTO credentials) {
        return credentials == null ||
            StringUtils.isBlank(credentials.getUsername()) ||
            StringUtils.isBlank(credentials.getPassword());
    }

    static boolean credentialsCatechistIsInvalid(CatechistCredentialsDTO credentials) {
        return credentials == null || credentials.getCatechistId() == null || credentials.getCommunityOrParish() == null;
    }

    private static void parametersIsInvalid(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidJwtAuthenticationException("Refresh token ausente");
        }
    }
}