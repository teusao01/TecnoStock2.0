package com.tecno.tecnstock.config;

import com.tecno.tecnstock.model.PerfilUsuario;

/** Quem está fazendo a requisição (preenchido pelo TokenAuthFilter). */
public record UsuarioLogado(Integer id, String codigo, String nome, PerfilUsuario perfil, String tokenHash) {

    public boolean isAdmin() {
        return perfil == PerfilUsuario.ADMIN;
    }
}
