package com.tecno.tecnstock.dto;

import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.util.DataHora;

/** Dados públicos do usuário — sem o hash da senha. */
public record UsuarioDTO(Integer id, String codigo, String nome, String perfil, String perfilDescricao,
                         boolean ativo, String criadoEm, String ultimoAcesso) {

    public static UsuarioDTO de(Usuario u) {
        return new UsuarioDTO(u.getId(), u.getCodigo(), u.nomeExibicao(),
                u.getPerfil() == null ? null : u.getPerfil().name(),
                u.getPerfil() == null ? null : u.getPerfil().getDescricao(),
                u.isAtivo(), DataHora.formatar(u.getCriadoEm()), DataHora.formatar(u.getUltimoAcesso()));
    }
}
