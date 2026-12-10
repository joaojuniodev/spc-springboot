package br.com.joaojuniodev.spc.security.websocket;

import br.com.joaojuniodev.spc.security.config.AuthProperties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.socket.handler.TextWebSocketHandler;

class WebSocketSecurityTest {
    private final WebSocketAuthInterceptor messages = new WebSocketAuthInterceptor(new AuthProperties());

    @Test
    void handshakeRequiresCsrfCookie() {
        var interceptor = new WebSocketCsrfHandshakeInterceptor(
            CookieCsrfTokenRepository.withHttpOnlyFalse()
        );
        var request = new MockHttpServletRequest("GET", "/ws");
        var attributes = new HashMap<String, Object>();
        var handler = new TextWebSocketHandler();
        var response = new ServletServerHttpResponse(new MockHttpServletResponse());

        assertFalse(interceptor.beforeHandshake(
            new ServletServerHttpRequest(request), response, handler, attributes
        ));

        request.setCookies(new Cookie("XSRF-TOKEN", "csrf-value"));
        assertTrue(interceptor.beforeHandshake(
            new ServletServerHttpRequest(request), response, handler, attributes
        ));
        assertEquals("csrf-value", attributes.get(WebSocketCsrfHandshakeInterceptor.CSRF_ATTRIBUTE));
    }

    @Test
    void connectRequiresAuthenticatedPrincipalAndMatchingCsrfHeader() {
        assertThrows(AccessDeniedException.class, () -> messages.preSend(
            frame(StompCommand.CONNECT, null, null, "csrf-value"), null
        ));
        assertThrows(AccessDeniedException.class, () -> messages.preSend(
            frame(StompCommand.CONNECT, user("ROLE_CATECHIST"), null, "wrong"), null
        ));
        assertNotNull(messages.preSend(
            frame(StompCommand.CONNECT, user("ROLE_CATECHIST"), null, "csrf-value"), null
        ));
    }

    @Test
    void subscriptionsRequireExactDestinationAndRole() {
        assertNotNull(messages.preSend(
            frame(StompCommand.SUBSCRIBE, user("ROLE_CATECHIST"), "/user/queue/notifications", null), null
        ));
        assertThrows(AccessDeniedException.class, () -> messages.preSend(
            frame(StompCommand.SUBSCRIBE, user("ROLE_CATECHIST"), "/topic/admin", null), null
        ));
        assertNotNull(messages.preSend(
            frame(StompCommand.SUBSCRIBE, user("ROLE_ADMIN"), "/topic/admin", null), null
        ));
        assertThrows(AccessDeniedException.class, () -> messages.preSend(
            frame(StompCommand.SUBSCRIBE, user("ROLE_ADMIN"), "/topic/other", null), null
        ));
        assertThrows(AccessDeniedException.class, () -> messages.preSend(
            frame(StompCommand.SEND, user("ROLE_ADMIN"), "/topic/admin", null), null
        ));
    }

    private Authentication user(String role) {
        return new UsernamePasswordAuthenticationToken(
            "user", "", List.of(new SimpleGrantedAuthority(role))
        );
    }

    private Message<byte[]> frame(StompCommand command, Authentication user, String destination, String csrf) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setUser(user);
        accessor.setSessionAttributes(Map.of(
            WebSocketCsrfHandshakeInterceptor.CSRF_ATTRIBUTE, "csrf-value"
        ));
        if (destination != null) accessor.setDestination(destination);
        if (csrf != null) accessor.setNativeHeader("X-XSRF-TOKEN", csrf);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
