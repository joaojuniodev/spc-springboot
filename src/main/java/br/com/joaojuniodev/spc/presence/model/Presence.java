package br.com.joaojuniodev.spc.presence.model;

import br.com.joaojuniodev.spc.security.model.User;
import br.com.joaojuniodev.spc.mass.model.Mass;
import br.com.joaojuniodev.spc.catechumen.model.Catechumen;
import br.com.joaojuniodev.spc.common.enums.PresenceStatusEnum;
import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
    name = "presences",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"catechumen_id", "mass_id", "user_id"})
    }
)
public class Presence implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "catechumen_id", nullable = false)
    private Catechumen catechumen;

    @ManyToOne
    @JoinColumn(name = "mass_id", nullable = false)
    private Mass mass;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private PresenceStatusEnum status;

    @Column
    private String justification;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();

    public Presence() {}

    public Presence(Long id, Catechumen catechumen, Mass mass, User user, PresenceStatusEnum status, String justification) {
        this.id = id;
        this.catechumen = catechumen;
        this.mass = mass;
        this.user = user;
        this.status = status;
        this.justification = justification;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Catechumen getCatechumen() {
        return catechumen;
    }

    public void setCatechumen(Catechumen catechumen) {
        this.catechumen = catechumen;
    }

    public Mass getMass() {
        return mass;
    }

    public void setMass(Mass mass) {
        this.mass = mass;
    }

    public PresenceStatusEnum getStatus() {
        return status;
    }

    public void setStatus(PresenceStatusEnum status) {
        this.status = status;
    }

    public String getJustification() {
        return justification;
    }

    public void setJustification(String justification) {
        this.justification = justification;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        Presence presenca = (Presence) o;
        return Objects.equals(getId(), presenca.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getId());
    }
}
