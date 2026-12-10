package br.com.joaojuniodev.spc.security.service;

import br.com.joaojuniodev.spc.security.repository.UserRepository;
import br.com.joaojuniodev.spc.security.config.AuthProperties;
import br.com.joaojuniodev.spc.security.model.User;
import br.com.joaojuniodev.spc.catechist.repository.CatechistRepository;
import br.com.joaojuniodev.spc.catechist.model.Catechist;
import br.com.joaojuniodev.spc.security.repository.RoleRepository;
import br.com.joaojuniodev.spc.security.repository.RefreshTokenRepository;
import br.com.joaojuniodev.spc.security.repository.AuthSessionRepository;
import br.com.joaojuniodev.spc.security.model.Role;
import br.com.joaojuniodev.spc.security.model.RefreshToken;
import br.com.joaojuniodev.spc.security.model.AuthSession;
import br.com.joaojuniodev.spc.security.dto.Token;
import br.com.joaojuniodev.spc.security.dto.RegisterUserDTO;
import br.com.joaojuniodev.spc.security.dto.CatechistCredentialsDTO;
import br.com.joaojuniodev.spc.security.dto.AuthenticatedUser;
import br.com.joaojuniodev.spc.security.dto.AdminCreateUserDTO;
import br.com.joaojuniodev.spc.security.dto.AccountCredentialsDTO;
import br.com.joaojuniodev.spc.security.dto.response.UserResponseDTO;
import br.com.joaojuniodev.spc.security.mapper.UserMapper;
import br.com.joaojuniodev.spc.security.exception.InvalidJwtAuthenticationException;
import br.com.joaojuniodev.spc.common.exception.NotFoundException;
import br.com.joaojuniodev.spc.common.exception.ObjectIsNullException;
import br.com.joaojuniodev.spc.security.service.AccountAccessValidator;
import br.com.joaojuniodev.spc.security.jwt.JwtTokenProvider;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.apache.logging.log4j.util.InternalException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final Logger logger = LoggerFactory.getLogger(AuthService.class.getName());

    @Autowired
    private AuthProperties authProperties;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private UserRepository repository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CatechistRepository catechistRepository;

    @Autowired
    private AuthSessionRepository sessionRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMapper userMapper;

    @Transactional(readOnly = true)
    public AuthenticatedUser me(String username) {
        var user = repository.findByUserName(username);

        if (user == null) {
            throw new UsernameNotFoundException("Usuário não encontrado");
        }

        var communityOrParish = catechistRepository
            .findByUser_Id(user.getId())
            .map(Catechist::getNameCommunityOrParish)
            .orElse(null);

        var roles = user.getRoles()
            .stream()
            .map(Role::getAuthority)
            .toList();

        return new AuthenticatedUser(
            user.getUsername(),
            user.getFullName(),
            communityOrParish,
            roles,
            true
        );
    }

    @Transactional
    public Token signIn(AccountCredentialsDTO credentials) {
        logger.info("Performing the login");

        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                credentials.getUsername(),
                credentials.getPassword()
            )
        );

        var user = repository.findByUserName(credentials.getUsername());
        if (user == null) {
            throw new UsernameNotFoundException("Username " + credentials.getUsername() + " not found!");
        }

        AccountAccessValidator.validate(user);

        var roles = user.getRoles()
            .stream()
            .map(Role::getAuthority)
            .toList();

        Instant now = Instant.now();
        Instant sessionExpiry = now.plus(authProperties.getRefreshTokenDuration());

        String sessionId = UUID.randomUUID().toString();
        String refreshJti = UUID.randomUUID().toString();

        AuthSession session = new AuthSession(
            sessionId,
            user,
            LocalDateTime.ofInstant(now, ZoneOffset.UTC),
            LocalDateTime.ofInstant(sessionExpiry, ZoneOffset.UTC)
        );

        sessionRepository.save(session);

        Token tokens = tokenProvider.createAccessToken(
            credentials.getUsername(),
            sessionId,
            refreshJti,
            roles,
            Date.from(sessionExpiry)
        );

        RefreshToken refreshRecord = new RefreshToken(
            refreshJti,
            session,
            hashTokens(tokens.getRefreshToken()),
            LocalDateTime.ofInstant(now, ZoneOffset.UTC),
            LocalDateTime.ofInstant(sessionExpiry, ZoneOffset.UTC)
        );
        refreshTokenRepository.save(refreshRecord);

        return tokens;
    }

    @Transactional
    public Token signInCatechist(CatechistCredentialsDTO credentials) {
        logger.info("Performing the Login by Catechist");

        Catechist catechist = catechistRepository.findAll()
            .stream()
            .filter(c -> isValidCatechist(credentials, c))
            .findFirst()
            .orElseThrow(() -> new UsernameNotFoundException("Catechist not found!"));

        var user = catechist.getUser();
        if (user == null) {
            throw new UsernameNotFoundException("Catechist has no linked user!");
        }

        AccountAccessValidator.validate(user);

        var roles = user.getRoles()
            .stream()
            .map(Role::getAuthority)
            .toList();

        Instant now = Instant.now();
        Instant sessionExpiry = now.plus(authProperties.getRefreshTokenDuration());

        String sessionId = UUID.randomUUID().toString();
        String refreshJti = UUID.randomUUID().toString();

        AuthSession session = new AuthSession(
            sessionId,
            user,
            LocalDateTime.ofInstant(now, ZoneOffset.UTC),
            LocalDateTime.ofInstant(sessionExpiry, ZoneOffset.UTC)
        );

        sessionRepository.save(session);

        Token tokens = tokenProvider.createCatechistAccessToken(
            user.getUsername(),
            catechist.getNameCommunityOrParish(),
            sessionId,
            refreshJti,
            roles,
            Date.from(sessionExpiry)
        );

        RefreshToken refreshRecord = new RefreshToken(
            refreshJti,
            session,
            hashTokens(tokens.getRefreshToken()),
            LocalDateTime.ofInstant(now, ZoneOffset.UTC),
            LocalDateTime.ofInstant(sessionExpiry, ZoneOffset.UTC)
        );
        refreshTokenRepository.save(refreshRecord);

        return tokens;
    }

    @Transactional
    public void logout(String refreshToken) {
        logger.info("Performing logout");

        if (refreshToken == null || refreshToken.isBlank()) return;

        DecodedJWT jwt = null;
        try {
            jwt = tokenProvider.verifyRefreshToken(refreshToken);
        }
        catch (InvalidJwtAuthenticationException e) {
            return;
        }

        String sessionId = jwt.getClaim("sid").asString();

        AuthSession session = sessionRepository
            .findByIdForUpdate(sessionId)
            .orElse(null);

        if (session == null || session.getRevokedAt() != null) {
            return;
        }

        if (!session.getUser().getUsername().equals(jwt.getSubject())) {
            throw new InvalidJwtAuthenticationException("Sessão inválida");
        }

        session.setRevokedAt(LocalDateTime.now(ZoneOffset.UTC));
        session.setRevocationReason("LOGOUT");
    }

    @Transactional(noRollbackFor = InvalidJwtAuthenticationException.class)
    public Token refreshToken(String token) {
        DecodedJWT jwt = tokenProvider.verifyRefreshToken(token);

        String sessionId = jwt.getClaim("sid").asString();
        String oldJti = jwt.getId();
        String username = jwt.getSubject();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        AuthSession session = sessionRepository.findByIdForUpdate(sessionId)
            .orElseThrow(() -> new InvalidJwtAuthenticationException("Sessão inválida"));

        RefreshToken old = refreshTokenRepository.findByJtiForUpdate(oldJti)
            .orElseThrow(() -> new InvalidJwtAuthenticationException("Refresh token inválido"));

        if (!old.getSession().getId().equals(session.getId())
            || !session.getUser().getUsername().equals(username)
            || !MessageDigest.isEqual(
                old.getTokenHash().getBytes(StandardCharsets.US_ASCII),
                hashTokens(token).getBytes(StandardCharsets.US_ASCII)
            )) {
            throw new InvalidJwtAuthenticationException("Refresh token inválido");
        }

        if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)) {
            throw new InvalidJwtAuthenticationException("Sessão expirou ou revogada");
        }

        if (old.getConsumedAt() != null) {
            session.setRevokedAt(now);
            session.setRevocationReason("REFRESH_TOKEN_REUSE");

            throw new InvalidJwtAuthenticationException("Refresh token reutilizado; sessão revogada");
        }

        if (!old.getExpiresAt().isAfter(now)) {
            throw new InvalidJwtAuthenticationException("Refresh token expirado");
        }

        AccountAccessValidator.validate(session.getUser());

        String newJti = UUID.randomUUID().toString();

        Token newTokens = tokenProvider.issueTokens(
            session.getUser(),
            sessionId,
            newJti,
            session.getExpiresAt()
        );

        old.setConsumedAt(now);
        old.setReplacedByJti(newJti);
        session.setLastUsedAt(now);

        refreshTokenRepository.save(new RefreshToken(
            newJti,
            session,
            hashTokens(newTokens.getRefreshToken()),
            now,
            session.getExpiresAt()
        ));

        return newTokens;
    }

    public UserResponseDTO register(RegisterUserDTO dto) {
        Role defaultRole = roleRepository.findByName("ROLE_CATECHIST")
            .orElseThrow(() -> new NotFoundException("Role : 'ROLE_CATECHIST'" + " not found!"));

        User user = buildUser(dto.getUsername(), dto.getPassword(), dto.getFullName());
        user.setRoles(List.of(defaultRole));

        User savedUser = repository.save(user);

        return userMapper.toResponse(savedUser);
    }

    public UserResponseDTO createByAdmin(AdminCreateUserDTO dto) {
        List<Role> authorities = roleRepository.findAllById(dto.getRoleIds());

        User user = buildUser(dto.getUsername(), dto.getPassword(), dto.getFullName());
        user.setRoles(authorities);

        User savedUser = repository.save(user);

        return userMapper.toResponse(savedUser);
    }

    private User buildUser(String username, String password, String fullName) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(generatedPassword(password));
        user.setFullName(fullName);
        user.setEnabled(true);
        user.setAccountNonLocked(true);
        user.setAccountNonExpired(true);
        user.setCredentialsNonExpired(true);
        return user;
    }

    public AccountCredentialsDTO create(AccountCredentialsDTO user) {
        User entity = new User();
        entity.setUsername(user.getUsername());
        entity.setPassword(generatedPassword(user.getPassword()));
        entity.setFullName(user.getFullName());
        entity.setEnabled(true);
        entity.setAccountNonLocked(true);
        entity.setAccountNonExpired(true);
        entity.setCredentialsNonExpired(true);

        var dto = repository.save(entity);
        return new AccountCredentialsDTO(dto.getUsername(), dto.getPassword(),dto.getFullName());
    }

    private String generatedPassword(String passwordString) {
        return passwordEncoder.encode(passwordString);
    }

    private String hashTokens(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("O refresh token não pode ser vazio");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        }
        catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("SHA-256 não está disponível", e);
        }
    }

    private static boolean isValidCatechist(CatechistCredentialsDTO credentials, Catechist catechist) {
        return catechist.getId().equals(credentials.getCatechistId()) && catechist.getNameCommunityOrParish().equals(credentials.getCommunityOrParish());
    }
}
