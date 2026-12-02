package br.com.joaojuniodev.spc.controllers;

import br.com.joaojuniodev.spc.data.dtos.security.*;
import br.com.joaojuniodev.spc.data.dtos.response.user.UserResponseDTO;
import br.com.joaojuniodev.spc.services.AuthService;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.coyote.Response;
import org.apache.tomcat.util.http.parser.HttpParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService service;

    @Autowired
    private CookieCsrfTokenRepository csrfTokenRepository;

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        HttpServletRequest request,
        HttpServletResponse response
    ) {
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
        if (credentialsIsInvalid(credentials)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");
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
        if (credentialsCatechistIsInvalid(credentials)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");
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

    @PutMapping("/refresh/{username}")
    public ResponseEntity<?> refreshToken(
        @PathVariable("username") String username,
        @RequestHeader("Authorization") String refreshToken
    ) {
        /*
        if (parametersAreInvalid(username, refreshToken)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");
        var token = service.refreshToken(username, refreshToken);
        if (token == null) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid client request");
        return ResponseEntity.ok().body(token);
        */
        return null;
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
            .secure(false)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofMinutes(15))
            .build();
    }

    private ResponseCookie createRefreshCookie(Token token) {
        return ResponseCookie.from("spc_refresh", token.getRefreshToken())
            .httpOnly(true)
            .secure(false)
            .sameSite("Lax")
            .path("/auth")
            .maxAge(Duration.ofDays(7))
            .build();
    }

    private ResponseCookie expireCookie(String name, String path, boolean httpOnly) {
        return ResponseCookie.from(name, "")
            .httpOnly(httpOnly)
            .secure(false)
            .sameSite("Lax")
            .path(path)
            .maxAge(Duration.ZERO)
            .build();
    }

    private void rotateCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken newToken = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(newToken, request, response);
    }

    boolean parametersAreInvalid(String username, String refreshToken) {
        return StringUtils.isBlank(username) || StringUtils.isBlank(refreshToken);
    }

    static boolean credentialsIsInvalid(AccountCredentialsDTO credentials) {
        return credentials == null ||
            StringUtils.isBlank(credentials.getUsername()) ||
            StringUtils.isBlank(credentials.getPassword());
    }

    static boolean credentialsCatechistIsInvalid(CatechistCredentialsDTO credentials) {
        return credentials == null || credentials.getCatechistId() == null || credentials.getCommunityOrParish() == null;
    }
}
