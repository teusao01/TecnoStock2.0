package com.tecno.tecnstock.dto;

/** alerta: aviso de estoque baixo/zerado depois da operação (ou null). */
public record MovimentacaoResultado(MovimentacaoDTO movimentacao, String alerta) {
}
