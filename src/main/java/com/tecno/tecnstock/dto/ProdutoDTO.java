package com.tecno.tecnstock.dto;

public record ProdutoDTO(Integer id, String nome, String descricao, int quantidadeEstoque, int estoqueMinimo,
                         int estoqueMaximo, Integer idFornecedor, String fornecedorNome, boolean ativo, String situacao,
                         String criadoEm) {
}
