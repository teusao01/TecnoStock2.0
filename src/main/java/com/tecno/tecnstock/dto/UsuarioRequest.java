package com.tecno.tecnstock.dto;

/** Senha é opcional na edição: em branco mantém a atual. perfil: ADMIN ou FUNCIONARIO. */
public record UsuarioRequest(String codigo, String nome, String senha, String perfil, Boolean ativo) {
}
