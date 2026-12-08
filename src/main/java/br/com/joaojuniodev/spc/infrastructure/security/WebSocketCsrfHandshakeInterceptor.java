package br.com.joaojuniodev.spc.infrastructure.security;

import java.util.Map;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Component
public class WebSocketCsrfHandshakeInterceptor implements HandshakeInterceptor {
    public static final String CSRF_ATTRIBUTE = "expectedCsrfToken";

    private final CookieCsrfTokenRepository csrfRepository;

    public WebSocketCsrfHandshakeInterceptor(CookieCsrfTokenRepository csrfRepository) {
        this.csrfRepository = csrfRepository;
    }

    @Override
    public boolean beforeHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler handler,
        Map<String, Object> attributes
    ) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) return false;

        CsrfToken token = csrfRepository.loadToken(servletRequest.getServletRequest());
        if (token == null || token.getToken() == null || token.getToken().isBlank()) return false;

        attributes.put(CSRF_ATTRIBUTE, token.getToken());
        return true;
    }

    @Override
    public void afterHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler handler,
        Exception exception
    ) {
    }
}
