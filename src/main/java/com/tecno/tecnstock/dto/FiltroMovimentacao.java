package com.tecno.tecnstock.dto;

import java.time.LocalDate;

/** Todos os campos são opcionais. Período padrão: últimos 30 dias. usuario = login. */
public record FiltroMovimentacao(LocalDate inicio, LocalDate fim, String tipo, Integer idProduto,
                                 Integer idFornecedor, String usuario, String busca) {
}
