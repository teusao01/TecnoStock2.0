package com.tecno.tecnstock.dto;

import com.tecno.tecnstock.relatorio.RelatorioTabela;

import java.util.ArrayList;
import java.util.List;

/** Versão JSON do relatório, para pré-visualizar na tela antes de exportar. */
public record RelatorioVisualizacao(String titulo, String subtitulo, String filtros, String emitidoEm, String observacao,
                                    List<ColunaVis> colunas, List<LinhaVis> linhas, List<String> totais,
                                    List<ResumoVis> resumo, int totalLinhas, boolean truncado) {

    public record ColunaVis(String titulo, String tipo, String alinhamento) {
    }

    public record LinhaVis(List<String> valores, String destaque) {
    }

    public record ResumoVis(String rotulo, String valor) {
    }

    public static final int LIMITE_TELA = 1000;

    public static RelatorioVisualizacao de(RelatorioTabela r) {
        List<ColunaVis> colunas = r.getColunas().stream()
                .map(c -> new ColunaVis(c.titulo(), c.tipo().name(), c.alinhamento().name())).toList();
        List<LinhaVis> linhas = new ArrayList<>();
        for (RelatorioTabela.Linha l : r.getLinhas()) {
            if (linhas.size() >= LIMITE_TELA) break;
            linhas.add(new LinhaVis(formatar(r, l.valores()), l.destaque()));
        }
        List<String> totais = r.getTotais() == null ? null : formatar(r, r.getTotais());
        List<ResumoVis> resumo = r.getResumo().stream()
                .map(x -> new ResumoVis(x.rotulo(), RelatorioTabela.formatar(x.valor(), x.tipo()))).toList();
        return new RelatorioVisualizacao(r.getTitulo(), r.getSubtitulo(), r.getFiltros(),
                com.tecno.tecnstock.util.DataHora.formatar(r.getEmitidoEm()), r.getObservacao(),
                colunas, linhas, totais, resumo, r.getLinhas().size(), r.getLinhas().size() > LIMITE_TELA);
    }

    private static List<String> formatar(RelatorioTabela r, List<Object> valores) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < r.getColunas().size(); i++) {
            Object v = i < valores.size() ? valores.get(i) : null;
            out.add(RelatorioTabela.formatar(v, r.getColunas().get(i).tipo()));
        }
        return out;
    }
}
