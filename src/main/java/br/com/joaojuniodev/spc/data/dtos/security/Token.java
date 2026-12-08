package br.com.joaojuniodev.spc.data.dtos.security;

import br.com.joaojuniodev.spc.models.enums.NameOfTheCommunityOrParishEnum;

import java.util.Date;
import java.util.List;
import java.util.Objects;

public class Token {

    private String username;
    private String fullName;
    private NameOfTheCommunityOrParishEnum communityOrParish;
    private List<String> roles;
    private Boolean authenticated;
    private Date created;
    private Date validity;
    private Date refreshValidity;
    private String accessToken;
    private String refreshToken;

    public Token() {}

    public Token(String username, String fullName, NameOfTheCommunityOrParishEnum communityOrParish, List<String> roles, Boolean authenticated, Date created, Date validity, String accessToken, String refreshToken) {
        this.username = username;
        this.fullName = fullName;
        this.communityOrParish = communityOrParish;
        this.roles = roles;
        this.authenticated = authenticated;
        this.created = created;
        this.validity = validity;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public NameOfTheCommunityOrParishEnum getCommunityOrParish() {
        return communityOrParish;
    }

    public void setCommunityOrParish(NameOfTheCommunityOrParishEnum communityOrParish) {
        this.communityOrParish = communityOrParish;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public Boolean getAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(Boolean authenticated) {
        this.authenticated = authenticated;
    }

    public Date getCreated() {
        return created;
    }

    public void setCreated(Date created) {
        this.created = created;
    }

    public Date getValidity() {
        return validity;
    }

    public void setValidity(Date validity) {
        this.validity = validity;
    }

    public Date getRefreshValidity() {
        return refreshValidity;
    }

    public void setRefreshValidity(Date refreshValidity) {
        this.refreshValidity = refreshValidity;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        Token token = (Token) o;
        return Objects.equals(getUsername(), token.getUsername()) && Objects.equals(getFullName(), token.getFullName()) && getCommunityOrParish() == token.getCommunityOrParish() && Objects.equals(getRoles(), token.getRoles()) && Objects.equals(getAuthenticated(), token.getAuthenticated()) && Objects.equals(getCreated(), token.getCreated()) && Objects.equals(getValidity(), token.getValidity()) && Objects.equals(getRefreshValidity(), token.getRefreshValidity()) && Objects.equals(getAccessToken(), token.getAccessToken()) && Objects.equals(getRefreshToken(), token.getRefreshToken());
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(getUsername());
        result = 31 * result + Objects.hashCode(getFullName());
        result = 31 * result + Objects.hashCode(getCommunityOrParish());
        result = 31 * result + Objects.hashCode(getRoles());
        result = 31 * result + Objects.hashCode(getAuthenticated());
        result = 31 * result + Objects.hashCode(getCreated());
        result = 31 * result + Objects.hashCode(getValidity());
        result = 31 * result + Objects.hashCode(getRefreshValidity());
        result = 31 * result + Objects.hashCode(getAccessToken());
        result = 31 * result + Objects.hashCode(getRefreshToken());
        return result;
    }
}
