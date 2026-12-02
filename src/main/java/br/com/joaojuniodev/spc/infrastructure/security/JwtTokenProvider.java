package br.com.joaojuniodev.spc.infrastructure.security;

import br.com.joaojuniodev.spc.data.dtos.security.Token;
import br.com.joaojuniodev.spc.exceptions.InvalidJwtAuthenticationException;
import br.com.joaojuniodev.spc.models.enums.NameOfTheCommunityOrParishEnum;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.WebUtils;

import java.util.Base64;
import java.util.Date;
import java.util.List;

@Service
public class JwtTokenProvider {

    @Value("${security.jwt.token.secret-key:57cr37}")
    private String secretKey = "57cr37";

    @Value("${security.jwt.token.expire-length:900000}")
    private long validationInMilliseconds = 900000;

    @Value("${security.jwt.token.refresh-expire-length:604800000}")
    private long refreshValidationInMilliseconds = 604800000;

    @Autowired
    private UserDetailsService userDetailsService;

    private Algorithm algorithm = null;

    @PostConstruct
    void init() {
        secretKey = Base64.getEncoder().encodeToString(secretKey.getBytes());
        algorithm = Algorithm.HMAC256(secretKey.getBytes());
    }

    public Token createAccessToken(String username, String fullName, List<String> roles) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + validationInMilliseconds);
        String accessToken = getAccessToken(username, now, validity, roles);
        String refreshToken = getRefreshToken(username, now, roles);
        return new Token(username, fullName, null, roles, true, now, validity, accessToken, refreshToken);
    }

    public Token createCatechistAccessToken(String username, String fullName, NameOfTheCommunityOrParishEnum communityOrParish, List<String> roles) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + validationInMilliseconds);
        String accessToken = getAccessToken(username, now, validity, roles);
        String refreshToken = getRefreshToken(username, now, roles);
        return new Token(username, fullName, communityOrParish, roles, true, now, validity, accessToken, refreshToken);
    }

    public Token refreshToken(String refreshToken, String fullName) {
        var token = "";
        if (containsBearerToken(refreshToken)) {
            token = refreshToken.substring("Bearer ".length());
        }

        JWTVerifier verifier = JWT.require(algorithm).build();
        DecodedJWT decodedJWT = verifier.verify(token);

        String username = decodedJWT.getSubject();
        List<String> roles = decodedJWT.getClaim("roles").asList(String.class);
        return createAccessToken(username, fullName, roles);
    }

    private String getAccessToken(String username, Date now, Date validity, List<String> roles) {
        String issuerUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toString();
        return JWT.create()
            .withIssuer(issuerUrl)
            .withIssuedAt(now)
            .withExpiresAt(validity)
            .withSubject(username)
            .withClaim("roles", roles)
            .sign(algorithm);
    }

    private String getRefreshToken(String username, Date now, List<String> roles) {
        Date refreshTokenValidity = new Date(now.getTime() + refreshValidationInMilliseconds);
        return JWT.create()
            .withIssuedAt(now)
            .withExpiresAt(refreshTokenValidity)
            .withSubject(username)
            .withClaim("roles", roles)
            .sign(algorithm);
    }

    public Authentication getAuthentication(String token) {
        DecodedJWT decodedJWT = decodedToken(token);
        UserDetails userDetails = userDetailsService.loadUserByUsername(decodedJWT.getSubject());
        return new UsernamePasswordAuthenticationToken(userDetails, "", userDetails.getAuthorities());
    }

    public String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        if (containsBearerToken(bearerToken)) return bearerToken.substring("Bearer ".length());

        Cookie accessCookie = WebUtils.getCookie(request, "spc_access");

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
        Algorithm alg = Algorithm.HMAC256(secretKey.getBytes());
        JWTVerifier verifier = JWT.require(alg).build();
        return verifier.verify(token);
    }

    private Boolean containsBearerToken(String token) {
        return StringUtils.isNotBlank(token) && token.startsWith("Bearer ");
    }
}
