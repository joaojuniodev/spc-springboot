package br.com.joaojuniodev.spc.security.controller;

import br.com.joaojuniodev.spc.security.dto.Token;
import br.com.joaojuniodev.spc.security.dto.RegisterUserDTO;
import br.com.joaojuniodev.spc.security.dto.CatechistCredentialsDTO;
import br.com.joaojuniodev.spc.security.dto.AuthenticatedUser;
import br.com.joaojuniodev.spc.security.dto.AccountCredentialsDTO;
import br.com.joaojuniodev.spc.security.service.CookiesHttpService;
import br.com.joaojuniodev.spc.security.dto.response.UserResponseDTO;
import br.com.joaojuniodev.spc.security.exception.InvalidJwtAuthenticationException;
import br.com.joaojuniodev.spc.security.service.AuthService;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService service;

    @Autowired
    private CookiesHttpService cookies;

    @Autowired
    private CookieCsrfTokenRepository csrfTokenRepository;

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
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        service.logout(cookies.readRefreshToken(request));

        csrfTokenRepository.saveToken(null, request, response);

        return ResponseEntity.noContent()
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.expireAccessCookie().toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.expireRefreshCookie().toString()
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
                cookies.createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.createRefreshCookie(token).toString()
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
                cookies.createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.createRefreshCookie(token).toString()
            )
            .body(buildResponse(token));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        String refreshToken = cookies.readRefreshToken(request);
        parametersIsInvalid(refreshToken);

        var token = service.refreshToken(refreshToken);

        rotateCsrfToken(request, response);

        return ResponseEntity.ok()
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.createAccessCookie(token).toString()
            )
            .header(
                HttpHeaders.SET_COOKIE,
                cookies.createRefreshCookie(token).toString()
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
