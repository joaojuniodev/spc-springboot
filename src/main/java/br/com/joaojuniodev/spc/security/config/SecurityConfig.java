package br.com.joaojuniodev.spc.security.config;

import br.com.joaojuniodev.spc.security.jwt.JwtTokenFilter;
import br.com.joaojuniodev.spc.security.jwt.JwtTokenProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

    private final JwtTokenProvider tokenProvider;
    private final AuthProperties authProperties;

    public SecurityConfig(JwtTokenProvider tokenProvider, AuthProperties authProperties) {
        this.tokenProvider = tokenProvider;
        this.authProperties = authProperties;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        PasswordEncoder pbkdf2Encoder = new Pbkdf2PasswordEncoder(
            "", 8, 1815000,
            Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256
        );

        Map<String, PasswordEncoder> encoders = new HashMap<>();
        encoders.put("pbkdf2", pbkdf2Encoder);
        DelegatingPasswordEncoder passwordEncoder = new DelegatingPasswordEncoder("pbkdf2", encoders);

        passwordEncoder.setDefaultPasswordEncoderForMatches(pbkdf2Encoder);
        return passwordEncoder;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    CookieCsrfTokenRepository cookieCsrfTokenRepository() {
        var cookies = authProperties.getCookies();
        var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieName(cookies.getCsrfTokenName());
        repository.setHeaderName(cookies.getCsrfHeaderName());
        repository.setCookieCustomizer(cookie -> {
            cookie.secure(cookies.isSecure()).sameSite(cookies.getSameSite()).path(cookies.getCsrfTokenPath());
            if (!cookies.getCsrfDomain().isBlank()) cookie.domain(cookies.getCsrfDomain());
        });
        return repository;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository) throws Exception {
        JwtTokenFilter filter = new JwtTokenFilter(tokenProvider);

        return http
            .httpBasic(AbstractHttpConfigurer::disable)
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/ws/**")
                .csrfTokenRepository(csrfTokenRepository)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
            )
            .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
            .sessionManagement(
                session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(
                authorizeHttpRequests -> authorizeHttpRequests
                .requestMatchers(
                    "/auth/csrf",
                    "/auth/logout",
                    "/auth/sign",
                    "/auth/catechist",
                    "/auth/refresh/**",
                    "/auth/register",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/api/health"
                ).permitAll()
                .requestMatchers("/ws/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/catechists/v1").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/masses/v1").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/masses/v1/massesDates").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**", "/auth/me").authenticated()
                .requestMatchers("/users").denyAll()
            )
            .cors(cors -> {})
            .exceptionHandling(exceptions -> exceptions
                // Define a resposta quando a requisição precisa de autenticação válida: 401
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                })
                // Trata acesso negado por falta de permissão: 403
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                })
            )
            .build();
    }
}
