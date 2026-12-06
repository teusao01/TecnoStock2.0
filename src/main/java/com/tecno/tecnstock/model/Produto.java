package com.tecno.tecnstock.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PRODUTO (MER da documentação): id_produto, nome, descricao, quantidade_estoque, estoque_minimo, id_fornecedor.
 * estoque_maximo atende ao caso de uso "Controle de níveis mínimos/máximos" e ativo ao RF03 ("inativar").
 */
@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_produto")
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 255)
    private String descricao;

    /** quantidade_estoque do MER (no banco a coluna se chama "quantidade"). Só muda por movimentação. */
    @Column(name = "quantidade", nullable = false)
    private Integer quantidadeEstoque;

    @Column(name = "estoque_minimo")
    private Integer estoqueMinimo;

    @Column(name = "estoque_maximo")
    private Integer estoqueMaximo;

    @Column(name = "id_fornecedor")
    private Integer idFornecedor;

    private Boolean ativo;

    /** Coluna legada do banco (NOT NULL). O produto não tem preço na documentação: grava 0 e não é exibida. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco = BigDecimal.ZERO;

    @Column(name = "criado_em")
    private LocalDateTime criadoEm;

    public Produto() {
    }

    public int saldo() { return quantidadeEstoque == null ? 0 : quantidadeEstoque; }
    public int minimo() { return estoqueMinimo == null ? 0 : estoqueMinimo; }
    public int maximo() { return estoqueMaximo == null ? 0 : estoqueMaximo; }
    public boolean isAtivo() { return ativo == null || ativo; }

    /** OK, BAIXO (no mínimo ou abaixo), ZERADO, ACIMA (passou do máximo) ou INATIVO. */
    public String situacao() {
        if (!isAtivo()) return "INATIVO";
        if (saldo() <= 0) return "ZERADO";
        if (saldo() <= minimo()) return "BAIXO";
        if (maximo() > 0 && saldo() > maximo()) return "ACIMA";
        return "OK";
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Integer getQuantidadeEstoque() { return quantidadeEstoque; }
    public void setQuantidadeEstoque(Integer quantidadeEstoque) { this.quantidadeEstoque = quantidadeEstoque; }
    public Integer getEstoqueMinimo() { return estoqueMinimo; }
    public void setEstoqueMinimo(Integer estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }
    public Integer getEstoqueMaximo() { return estoqueMaximo; }
    public void setEstoqueMaximo(Integer estoqueMaximo) { this.estoqueMaximo = estoqueMaximo; }
    public Integer getIdFornecedor() { return idFornecedor; }
    public void setIdFornecedor(Integer idFornecedor) { this.idFornecedor = idFornecedor; }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
    public BigDecimal getPreco() { return preco; }
    public void setPreco(BigDecimal preco) { this.preco = preco; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(LocalDateTime criadoEm) { this.criadoEm = criadoEm; }
}
