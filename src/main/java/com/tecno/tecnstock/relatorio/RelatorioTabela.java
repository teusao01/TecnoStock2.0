package com.tecno.tecnstock.relatorio;

import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Formatador;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo único de relatório. O mesmo objeto é desenhado em PDF (RelatorioPdf)
 * e em Excel (RelatorioXlsx), então os dois formatos sempre trazem os mesmos dados.
 */
public class RelatorioTabela {

    public enum Tipo { TEXTO, INTEIRO, MOEDA, DECIMAL, PERCENTUAL, DATAHORA }

    public enum Alinhamento { ESQUERDA, CENTRO, DIREITA }

    public record Coluna(String titulo, float peso, Tipo tipo, Alinhamento alinhamento) {
        public static Coluna texto(String titulo, float peso) {
            return new Coluna(titulo, peso, Tipo.TEXTO, Alinhamento.ESQUERDA);
        }

        public static Coluna centro(String titulo, float peso) {
            return new Coluna(titulo, peso, Tipo.TEXTO, Alinhamento.CENTRO);
        }

        public static Coluna de(String titulo, float peso, Tipo tipo) {
            Alinhamento a = switch (tipo) {
                case TEXTO -> Alinhamento.ESQUERDA;
                case DATAHORA -> Alinhamento.CENTRO;
                default -> Alinhamento.DIREITA;
            };
            return new Coluna(titulo, peso, tipo, a);
        }
    }

    public record Resumo(String rotulo, Object valor, Tipo tipo) {
    }

    /** destaque: cor de fundo da linha no PDF (null = padrão). */
    public record Linha(List<Object> valores, String destaque) {
    }

    private final String titulo;
    private final String nomeArquivo;
    private String subtitulo;
    private String filtros;
    private String emitidoPor;
    private LocalDateTime emitidoEm = DataHora.agora();
    private boolean paisagem;
    private String observacao;
    private final List<Coluna> colunas = new ArrayList<>();
    private final List<Linha> linhas = new ArrayList<>();
    private final List<Resumo> resumo = new ArrayList<>();
    private List<Object> totais;

    public RelatorioTabela(String titulo, String nomeArquivo) {
        this.titulo = titulo;
        this.nomeArquivo = nomeArquivo;
    }

    public static String formatar(Object valor, Tipo tipo) {
        if (valor == null) return "";
        if (valor instanceof LocalDateTime dt) return DataHora.formatar(dt);
        if (valor instanceof Number n) {
            return switch (tipo) {
                case INTEIRO -> Formatador.inteiro(n);
                case MOEDA -> Formatador.moeda(n);
                case DECIMAL -> Formatador.decimal(n);
                case PERCENTUAL -> Formatador.percentual(n);
                default -> n.toString();
            };
        }
        return valor.toString();
    }

    public RelatorioTabela coluna(Coluna c) { colunas.add(c); return this; }
    public RelatorioTabela linha(List<Object> valores) { linhas.add(new Linha(valores, null)); return this; }
    public RelatorioTabela linha(List<Object> valores, String destaque) { linhas.add(new Linha(valores, destaque)); return this; }
    public RelatorioTabela resumo(String rotulo, Object valor, Tipo tipo) { resumo.add(new Resumo(rotulo, valor, tipo)); return this; }

    public String getTitulo() { return titulo; }
    public String getNomeArquivo() { return nomeArquivo; }
    public String getSubtitulo() { return subtitulo; }
    public RelatorioTabela setSubtitulo(String subtitulo) { this.subtitulo = subtitulo; return this; }
    public String getFiltros() { return filtros; }
    public RelatorioTabela setFiltros(String filtros) { this.filtros = filtros; return this; }
    public String getEmitidoPor() { return emitidoPor; }
    public RelatorioTabela setEmitidoPor(String emitidoPor) { this.emitidoPor = emitidoPor; return this; }
    public LocalDateTime getEmitidoEm() { return emitidoEm; }
    public boolean isPaisagem() { return paisagem; }
    public RelatorioTabela setPaisagem(boolean paisagem) { this.paisagem = paisagem; return this; }
    public String getObservacao() { return observacao; }
    public RelatorioTabela setObservacao(String observacao) { this.observacao = observacao; return this; }
    public List<Coluna> getColunas() { return colunas; }
    public List<Linha> getLinhas() { return linhas; }
    public List<Resumo> getResumo() { return resumo; }
    public List<Object> getTotais() { return totais; }
    public RelatorioTabela setTotais(List<Object> totais) { this.totais = totais; return this; }
}
