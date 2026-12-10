package br.com.joaojuniodev.spc.security.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "security.auth")
public class AuthProperties {

    @NotBlank
    @Size(min = 30)
    private String secretKey;

    @NotNull
    private Duration accessTokenDuration = Duration.ofMinutes(20);

    @NotNull
    private Duration refreshTokenDuration = Duration.ofDays(15);

    @Valid
    @NotNull
    private Cookies cookies = new Cookies();

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public Duration getAccessTokenDuration() {
        return accessTokenDuration;
    }

    public void setAccessTokenDuration(Duration accessTokenDuration) {
        this.accessTokenDuration = accessTokenDuration;
    }

    public Duration getRefreshTokenDuration() {
        return refreshTokenDuration;
    }

    public void setRefreshTokenDuration(Duration refreshTokenDuration) {
        this.refreshTokenDuration = refreshTokenDuration;
    }

    public Cookies getCookies() {
        return cookies;
    }

    public void setCookies(Cookies cookies) {
        this.cookies = cookies;
    }

    public static class Cookies {

        @NotBlank
        private String accessTokenName = "spc_access";

        @NotBlank
        private String refreshTokenName = "spc_refresh";

        @NotBlank
        private String csrfTokenName = "XSRF-TOKEN";

        @NotBlank
        private String csrfHeaderName = "X-XSRF-TOKEN";

        private boolean secure;

        private String csrfDomain = "";

        @NotBlank
        @Pattern(regexp = "(?i)Strict|Lax|None")
        private String sameSite = "Lax";

        @NotBlank
        @Pattern(regexp = "/.*")
        private String accessTokenPath = "/";

        @NotBlank
        @Pattern(regexp = "/.*")
        private String refreshTokenPath = "/auth";

        @NotBlank
        @Pattern(regexp = "/.*")
        private String csrfTokenPath = "/";

        public String getAccessTokenName() { return accessTokenName; }
        public void setAccessTokenName(String accessTokenName) { this.accessTokenName = accessTokenName; }

        public String getRefreshTokenName() { return refreshTokenName; }
        public void setRefreshTokenName(String refreshTokenName) { this.refreshTokenName = refreshTokenName; }

        public String getCsrfTokenName() { return csrfTokenName; }
        public void setCsrfTokenName(String csrfTokenName) { this.csrfTokenName = csrfTokenName; }

        public String getCsrfHeaderName() { return csrfHeaderName; }
        public void setCsrfHeaderName(String csrfHeaderName) { this.csrfHeaderName = csrfHeaderName; }

        public boolean isSecure() { return secure; }
        public void setSecure(boolean secure) { this.secure = secure; }

        public String getCsrfDomain() { return csrfDomain; }
        public void setCsrfDomain(String csrfDomain) { this.csrfDomain = csrfDomain; }

        public String getSameSite() { return sameSite; }
        public void setSameSite(String sameSite) { this.sameSite = sameSite; }

        public String getAccessTokenPath() { return accessTokenPath; }
        public void setAccessTokenPath(String accessTokenPath) { this.accessTokenPath = accessTokenPath; }

        public String getRefreshTokenPath() { return refreshTokenPath; }
        public void setRefreshTokenPath(String refreshTokenPath) { this.refreshTokenPath = refreshTokenPath; }

        public String getCsrfTokenPath() { return csrfTokenPath; }
        public void setCsrfTokenPath(String csrfTokenPath) { this.csrfTokenPath = csrfTokenPath; }
    }
}
