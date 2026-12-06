package com.tecno.tecnstock.dto;

import com.tecno.tecnstock.model.MovimentacaoEstoque;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.util.DataHora;

import java.time.LocalDateTime;
import java.util.Map;

public record MovimentacaoDTO(Integer id, String tipo, String tipoDescricao, int quantidade, LocalDateTime data,
                              String dataFormatada, Integer idProduto, String nomeProduto, Integer idUsuario,
                              String usuario, Integer saldoAnterior, Integer saldoPosterior, String observacao) {

    /** Nome do produto e login do usuário vêm do cadastro (o MER guarda só os ids). */
    public static MovimentacaoDTO de(MovimentacaoEstoque m, Map<Integer, Produto> produtos, Map<Integer, Usuario> usuarios) {
        Produto p = m.getIdProduto() == null ? null : produtos.get(m.getIdProduto());
        Usuario u = m.getIdUsuario() == null ? null : usuarios.get(m.getIdUsuario());
        return new MovimentacaoDTO(m.getId(),
                m.getTipo() == null ? null : m.getTipo().name(),
                m.getTipo() == null ? null : m.getTipo().getDescricao(),
                m.getQuantidade() == null ? 0 : m.getQuantidade(), m.getData(), DataHora.formatar(m.getData()),
                m.getIdProduto(), p != null ? p.getNome() : "Produto #" + m.getIdProduto(),
                m.getIdUsuario(), u != null ? u.getCodigo() : (m.getIdUsuario() == null ? "—" : "Usuário #" + m.getIdUsuario()),
                m.getSaldoAnterior(), m.getSaldoPosterior(), m.getObservacao());
    }
}
