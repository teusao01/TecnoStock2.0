package com.tecno.tecnstock.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Sessão de login. O navegador recebe um token aleatório; no banco fica só o hash SHA-256 dele,
 * então quem vir a tabela não consegue usar as sessões. Gravar no banco faz o login sobreviver
 * aos reinícios do servidor gratuito.
 */
@Entity
@Table(name = "sessao_usuario")
public class SessaoUsuario {

    @Id
    @Column(name = "token_hash", length = 64)
    private String tokenHash;

    @Column(name = "id_usuario", nullable = false)
    private Integer idUsuario;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(length = 64)
    private String ip;

    @Column(name = "navegador", length = 255)
    private String navegador;

    public SessaoUsuario() {
    }

    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(LocalDateTime criadoEm) { this.criadoEm = criadoEm; }
    public LocalDateTime getExpiraEm() { return expiraEm; }
    public void setExpiraEm(LocalDateTime expiraEm) { this.expiraEm = expiraEm; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getNavegador() { return navegador; }
    public void setNavegador(String navegador) { this.navegador = navegador; }
}
