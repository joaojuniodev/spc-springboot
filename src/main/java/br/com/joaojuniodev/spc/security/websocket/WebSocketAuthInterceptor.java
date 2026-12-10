package br.com.joaojuniodev.spc.security.websocket;

import br.com.joaojuniodev.spc.security.config.AuthProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {
    private final AuthProperties authProperties;

    public WebSocketAuthInterceptor(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        StompCommand command = accessor.getCommand();
        if (command != StompCommand.CONNECT && command != StompCommand.SUBSCRIBE && command != StompCommand.SEND) {
            return message;
        }

        if (!(accessor.getUser() instanceof Authentication authentication)
            || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("WebSocket requer autenticação");
        }

        if (command == StompCommand.CONNECT) {
            Map<String, Object> session = accessor.getSessionAttributes();
            String expected = session == null
                ? null
                : (String) session.get(WebSocketCsrfHandshakeInterceptor.CSRF_ATTRIBUTE);
            String supplied = accessor.getFirstNativeHeader(authProperties.getCookies().getCsrfHeaderName());

            if (expected == null || supplied == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8)
            )) {
                throw new AccessDeniedException("CSRF inválido no CONNECT");
            }
            return message;
        }

        if (command == StompCommand.SEND) {
            throw new AccessDeniedException("Envio de mensagens não permitido");
        }

        String destination = accessor.getDestination();
        if ("/user/queue/notifications".equals(destination)) return message;
        if ("/topic/coordinator".equals(destination) && hasAuthority(authentication, "ROLE_COORDINATOR")) return message;
        if ("/topic/admin".equals(destination) && hasAuthority(authentication, "ROLE_ADMIN")) return message;
        throw new AccessDeniedException("Assinatura não permitida");
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(authority::equals);
    }
}
