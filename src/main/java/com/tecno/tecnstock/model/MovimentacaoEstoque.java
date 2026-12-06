package com.tecno.tecnstock.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * MOVIMENTACAO_ESTOQUE (MER da documentação): id_movimentacao, tipo (ENTRADA/SAIDA), quantidade, data,
 * id_produto, id_usuario. Para a auditoria pedida nas atas ("registrar todas as movimentações para
 * auditoria futura") também ficam gravados o saldo antes/depois e uma observação.
 * Lançamentos nunca são alterados nem apagados.
 */
@Entity
@Table(name = "movimentacao_estoque", indexes = {
        @Index(name = "idx_mov_data", columnList = "data_movimentacao"),
        @Index(name = "idx_mov_produto_data", columnList = "id_produto, data_movimentacao")
})
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimentacao")
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private Integer quantidade;

    /** "data" do MER: data e hora exatas, definidas pelo servidor no horário de Brasília. */
    @Column(name = "data_movimentacao", nullable = false)
    private LocalDateTime data;

    @Column(name = "id_produto", nullable = false)
    private Integer idProduto;

    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Column(name = "saldo_anterior")
    private Integer saldoAnterior;

    @Column(name = "saldo_posterior")
    private Integer saldoPosterior;

    @Column(length = 255)
    private String observacao;

    public MovimentacaoEstoque() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public TipoMovimentacao getTipo() { return tipo; }
    public void setTipo(TipoMovimentacao tipo) { this.tipo = tipo; }
    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }
    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }
    public Integer getIdProduto() { return idProduto; }
    public void setIdProduto(Integer idProduto) { this.idProduto = idProduto; }
    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }
    public Integer getSaldoAnterior() { return saldoAnterior; }
    public void setSaldoAnterior(Integer saldoAnterior) { this.saldoAnterior = saldoAnterior; }
    public Integer getSaldoPosterior() { return saldoPosterior; }
    public void setSaldoPosterior(Integer saldoPosterior) { this.saldoPosterior = saldoPosterior; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
}
