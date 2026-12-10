package br.com.joaojuniodev.spc.security.websocket;

import br.com.joaojuniodev.spc.security.websocket.WebSocketAuthInterceptor;
import br.com.joaojuniodev.spc.security.websocket.WebSocketCsrfHandshakeInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.Arrays;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Autowired
    private WebSocketAuthInterceptor authInterceptor;

    @Autowired
    private WebSocketCsrfHandshakeInterceptor csrfHandshakeInterceptor;

    @Value("${cors.originPatterns}")
    private String corsOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String[] allowedOrigins = Arrays.stream(corsOrigins.split(","))
            .map(String::trim)
            .toArray(String[]::new);

        registry.addEndpoint("/ws")
            .setAllowedOrigins(allowedOrigins)
            .addInterceptors(csrfHandshakeInterceptor)
            .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        // O Principal vem do cookie validado no handshake HTTP.
        registration.interceptors(authInterceptor);
    }
}
