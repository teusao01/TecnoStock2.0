package com.tecno.tecnstock.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** USUARIO (MER da documentação): id_usuario, nome, codigo, senha, perfil. */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer id;

    /** Login do usuário (único). */
    @Column(nullable = false)
    private String codigo;

    @Column(name = "nome_completo", length = 120)
    private String nome;

    /** Hash BCrypt. Nunca é enviado para o navegador. */
    @Column(nullable = false)
    private String senha;

    /** "perfil" do MER: ADMIN ou FUNCIONARIO (no banco a coluna se chama "tipo"). */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private PerfilUsuario perfil;

    private Boolean ativo;

    @Column(name = "criado_em")
    private LocalDateTime criadoEm;

    @Column(name = "ultimo_acesso")
    private LocalDateTime ultimoAcesso;

    public Usuario() {
    }

    public boolean isAtivo() {
        return ativo == null || ativo;
    }

    public String nomeExibicao() {
        return nome == null || nome.isBlank() ? codigo : nome;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public PerfilUsuario getPerfil() { return perfil; }
    public void setPerfil(PerfilUsuario perfil) { this.perfil = perfil; }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(LocalDateTime criadoEm) { this.criadoEm = criadoEm; }
    public LocalDateTime getUltimoAcesso() { return ultimoAcesso; }
    public void setUltimoAcesso(LocalDateTime ultimoAcesso) { this.ultimoAcesso = ultimoAcesso; }
}
