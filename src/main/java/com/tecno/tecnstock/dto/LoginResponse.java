package com.tecno.tecnstock.dto;

public record LoginResponse(String token, String expiraEm, UsuarioDTO usuario) {
}
