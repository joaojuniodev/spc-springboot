package br.com.joaojuniodev.spc.security.jwt;

import br.com.joaojuniodev.spc.security.dto.Token;
import br.com.joaojuniodev.spc.security.config.AuthProperties;
import br.com.joaojuniodev.spc.security.exception.InvalidJwtAuthenticationException;
import br.com.joaojuniodev.spc.security.model.Role;
import br.com.joaojuniodev.spc.security.model.User;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import br.com.joaojuniodev.spc.security.repository.AuthSessionRepository;
import br.com.joaojuniodev.spc.security.repository.UserRepository;
import br.com.joaojuniodev.spc.security.service.AccountAccessValidator;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.WebUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.List;

@Service
public class JwtTokenProvider {

    @Autowired
    private AuthProperties authProperties;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthSessionRepository sessionRepository;

    private Algorithm algorithm = null;

    @PostConstruct
    void init() {
        String secretKey = Base64.getEncoder().encodeToString(authProperties.getSecretKey().getBytes());
        algorithm = Algorithm.HMAC256(secretKey.getBytes());
    }

    public Token createAccessToken(
        String username,
        String sessionId,
        String refreshJti,
        List<String> roles,
        Date sessionExpiresAt
    ) {
        Date now = new Date();
        Date accessExpiry = new Date(Math.min(now.getTime() + authProperties.getAccessTokenDuration().toMillis(), sessionExpiresAt.getTime()));

        var fullName = userRepository.findFullNameByUser(username);

        String accessToken = getAccessToken(username, now, accessExpiry, sessionId, roles);
        String refreshToken = getRefreshToken(username, now, sessionExpiresAt, sessionId, refreshJti, roles);
        Token tokens = new Token(
            username,
            fullName,
            null,
            roles,
            true,
            now,
            accessExpiry,
            accessToken,
            refreshToken
        );
        tokens.setRefreshValidity(sessionExpiresAt);
        return tokens;
    }

    public Token createCatechistAccessToken(
        String username,
        NameOfTheCommunityOrParishEnum communityOrParish,
        String sessionId,
        String refreshJti,
        List<String> roles,
        Date sessionExpiresAt
    ) {
        Date now = new Date();
        Date accessExpiry = new Date(Math.min(now.getTime() + authProperties.getAccessTokenDuration().toMillis(), sessionExpiresAt.getTime()));

        var fullName = userRepository.findFullNameByUser(username);

        String accessToken = getAccessToken(username, now, accessExpiry, sessionId, roles);
        String refreshToken = getRefreshToken(username, now, sessionExpiresAt, sessionId, refreshJti, roles);
        Token tokens = new Token(
            username,
            fullName,
            communityOrParish,
            roles,
            true,
            now,
            accessExpiry,
            accessToken,
            refreshToken
        );
        tokens.setRefreshValidity(sessionExpiresAt);
        return tokens;
    }

    private String getAccessToken(String username, Date now, Date validity, String sessionId, List<String> roles) {
        String issuerUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toString();
        return JWT.create()
            .withIssuer(issuerUrl)
            .withIssuedAt(now)
            .withExpiresAt(validity)
            .withSubject(username)
            .withClaim("roles", roles)
            .withClaim("token_use", "access")
            .withClaim("sid", sessionId)
            .sign(algorithm);
    }

    private String getRefreshToken(String username, Date issuedAt, Date sessionExpiresAt, String sessionId, String refreshJti, List<String> roles) {
        return JWT.create()
            .withIssuedAt(issuedAt)
            .withExpiresAt(sessionExpiresAt)
            .withSubject(username)
            .withClaim("roles", roles)
            .withClaim("token_use", "refresh")
            .withClaim("sid", sessionId)
            .withJWTId(refreshJti)
            .sign(algorithm);
    }

    public DecodedJWT verifyRefreshToken(String token) {
        try {
            DecodedJWT jwt = JWT.require(algorithm)
                .withClaim("token_use", "refresh")
                .build()
                .verify(token);

            if (StringUtils.isBlank(jwt.getSubject())
                || StringUtils.isBlank(jwt.getClaim("sid").asString())
                || StringUtils.isBlank(jwt.getId())) {
                throw new InvalidJwtAuthenticationException("Refresh token inválido");
            }

            return jwt;
        }
        catch (JWTVerificationException e) {
            throw new InvalidJwtAuthenticationException("Refresh token inválido");
        }
    }

    public Token issueTokens(
        User user,
        String sessionId,
        String refreshJti,
        LocalDateTime sessionExpiresAt
    ) {
        List<String> roles = user.getRoles()
            .stream()
            .map(Role::getAuthority)
            .toList();

        Date expiresAt = Date.from(sessionExpiresAt.toInstant(ZoneOffset.UTC));

        return createAccessToken(
            user.getUsername(),
            sessionId,
            refreshJti,
            roles,
            expiresAt
        );
    }

    public Authentication getAuthentication(String token) {
        DecodedJWT jwt = decodedToken(token);

        String sessionId = jwt.getClaim("sid").asString();
        String username = jwt.getSubject();

        if (StringUtils.isBlank(sessionId)
            || StringUtils.isBlank(username)
            || !sessionRepository
            .existsByIdAndUser_UsernameAndRevokedAtIsNullAndExpiresAtAfter(
                sessionId,
                username,
                LocalDateTime.now(ZoneOffset.UTC)
            )) {
            throw new InvalidJwtAuthenticationException("Sessão expirada ou revogada");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(jwt.getSubject());

        AccountAccessValidator.validate(userDetails);

        return new UsernamePasswordAuthenticationToken(userDetails, "", userDetails.getAuthorities());
    }

    public String resolveToken(HttpServletRequest request) {
        Cookie accessCookie = WebUtils.getCookie(request, authProperties.getCookies().getAccessTokenName());

        return accessCookie != null ? accessCookie.getValue() : null;
    }

    public Boolean validateToken(String token) {
        DecodedJWT decodedJWT = decodedToken(token);
        try {
            return !decodedJWT.getExpiresAt().before(new Date());
        }
        catch (Exception e) {
            throw new InvalidJwtAuthenticationException("Expired os Invalid Jwt Token!");
        }
    }

    private DecodedJWT decodedToken(String token) {
        return JWT.require(algorithm)
            .withClaim("token_use", "access")
            .build()
            .verify(token);
    }
}
