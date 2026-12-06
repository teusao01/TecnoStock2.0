package com.tecno.tecnstock.dto;

public record FornecedorRequest(String nome, String cnpj, String telefone, String email, String endereco, Boolean ativo) {
}
