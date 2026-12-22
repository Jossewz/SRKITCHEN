package com.example.rskitchen5.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "password_reset_tokens",
    indexes = @Index(name = "idx_password_reset_email", columnList = "email")
)
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token", length = 120, nullable = false, unique = true)
    private String token;

    @Column(name = "email", length = 255, nullable = false)
    private String email;

    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    @Column(name = "usado", nullable = false)
    private boolean usado = false;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public PasswordResetToken() {
    }

    public PasswordResetToken(String token, String email, LocalDateTime expiraEn) {
        this.token = token;
        this.email = email;
        this.expiraEn = expiraEn;
        this.usado = false;
        this.creadoEn = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getExpiraEn() {
        return expiraEn;
    }

    public void setExpiraEn(LocalDateTime expiraEn) {
        this.expiraEn = expiraEn;
    }

    public boolean isUsado() {
        return usado;
    }

    public void setUsado(boolean usado) {
        this.usado = usado;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public boolean isExpirado() {
        return expiraEn == null || expiraEn.isBefore(LocalDateTime.now());
    }
}
