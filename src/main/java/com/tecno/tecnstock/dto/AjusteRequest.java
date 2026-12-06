package com.tecno.tecnstock.dto;

/** Inventário: informa quanto foi contado fisicamente; o sistema lança a diferença. */
public record AjusteRequest(Integer idProduto, Integer quantidadeContada, String observacao) {
}
