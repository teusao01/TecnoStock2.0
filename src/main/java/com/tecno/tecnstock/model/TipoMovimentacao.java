package com.tecno.tecnstock.model;

/** Valores aceitos pela restrição movimentacao_estoque_tipo_check do banco. */
public enum TipoMovimentacao {
    ENTRADA("Entrada"),
    SAIDA("Saída");

    private final String descricao;

    TipoMovimentacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
