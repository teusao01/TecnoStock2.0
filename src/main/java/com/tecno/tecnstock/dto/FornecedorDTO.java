package com.tecno.tecnstock.dto;

public record FornecedorDTO(Integer id, String nome, String cnpj, String telefone, String email, String endereco,
                            boolean ativo, long totalProdutos, String criadoEm) {
}
