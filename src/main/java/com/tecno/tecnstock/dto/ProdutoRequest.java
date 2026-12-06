package com.tecno.tecnstock.dto;

/** quantidadeInicial só no cadastro: vira uma ENTRADA gravada com data e hora. Na edição o saldo não muda por aqui. */
public record ProdutoRequest(String nome, String descricao, Integer estoqueMinimo, Integer estoqueMaximo,
                             Integer idFornecedor, Boolean ativo, Integer quantidadeInicial) {
}
