package com.tecno.tecnstock.model;

/** Valores aceitos pela restrição usuario_tipo_check do banco. */
public enum PerfilUsuario {
    ADMIN("Administrador"),
    FUNCIONARIO("Funcionário");

    private final String descricao;

    PerfilUsuario(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
