package com.tecno.tecnstock.relatorio;

import com.tecno.tecnstock.relatorio.RelatorioTabela.Alinhamento;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Coluna;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Linha;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Resumo;
import com.tecno.tecnstock.util.DataHora;

import java.util.List;

/** Desenha um RelatorioTabela em PDF com layout corporativo. */
public final class RelatorioPdf {

    private static final int AZUL_ESCURO = 0x0F172A;
    private static final int AZUL = 0x1D4ED8;
    private static final int AZUL_CLARO = 0xDBEAFE;
    private static final int CINZA_TEXTO = 0x334155;
    private static final int CINZA_SUAVE = 0x64748B;
    private static final int CINZA_LINHA = 0xE2E8F0;
    private static final int ZEBRA = 0xF8FAFC;
    private static final int BRANCO = 0xFFFFFF;
    private static final int VERDE_FUNDO = 0xECFDF5;
    private static final int VERMELHO_FUNDO = 0xFEF2F2;
    private static final int AMARELO_FUNDO = 0xFFFBEB;
    private static final int CINZA_FUNDO = 0xF1F5F9;

    private static final float MARGEM = 32;
    private static final float ALTURA_LINHA = 15;
    private static final float FONTE_TABELA = 7.6f;
    private static final float RODAPE = 34;

    private RelatorioPdf() {
    }

    public static byte[] gerar(RelatorioTabela r) {
        PdfWriter pdf = new PdfWriter(r.isPaisagem(), r.getTitulo());
        float largura = pdf.getLargura();
        float util = largura - 2 * MARGEM;

        List<Coluna> colunas = r.getColunas();
        float somaPesos = 0;
        for (Coluna c : colunas) somaPesos += c.peso();
        float[] larguras = new float[colunas.size()];
        for (int i = 0; i < colunas.size(); i++) larguras[i] = util * colunas.get(i).peso() / somaPesos;

        pdf.novaPagina();
        float y = cabecalhoCompleto(pdf, r);

        if (r.getLinhas().isEmpty()) {
            y = cabecalhoTabela(pdf, colunas, larguras, y);
            pdf.retangulo(MARGEM, y, util, 40, ZEBRA);
            pdf.textoCentro("Nenhum registro encontrado para os filtros selecionados.", largura / 2, y + 24, 9, false, CINZA_SUAVE);
            y += 40;
        } else {
            y = cabecalhoTabela(pdf, colunas, larguras, y);
            int i = 0;
            for (Linha linha : r.getLinhas()) {
                if (y + ALTURA_LINHA > pdf.getAltura() - RODAPE - 6) {
                    pdf.novaPagina();
                    y = cabecalhoCurto(pdf, r);
                    y = cabecalhoTabela(pdf, colunas, larguras, y);
                }
                int fundo = fundo(linha.destaque(), i++);
                desenharLinha(pdf, colunas, larguras, linha.valores(), y, fundo, false);
                y += ALTURA_LINHA;
            }
        }

        if (r.getTotais() != null) {
            if (y + ALTURA_LINHA + 4 > pdf.getAltura() - RODAPE - 6) {
                pdf.novaPagina();
                y = cabecalhoCurto(pdf, r);
                y = cabecalhoTabela(pdf, colunas, larguras, y);
            }
            pdf.linha(MARGEM, y, MARGEM + util, y, AZUL, 1.2f);
            desenharLinha(pdf, colunas, larguras, r.getTotais(), y + 1, AZUL_CLARO, true);
            y += ALTURA_LINHA + 1;
        }

        if (r.getObservacao() != null) {
            List<String> obs = PdfWriter.quebrar(r.getObservacao(), util, 7.5f, false);
            float necessario = 14 + obs.size() * 10;
            if (y + necessario > pdf.getAltura() - RODAPE - 6) {
                pdf.novaPagina();
                y = cabecalhoCurto(pdf, r);
            }
            y += 14;
            for (String l : obs) {
                pdf.texto(l, MARGEM, y, 7.5f, false, CINZA_SUAVE);
                y += 10;
            }
        }

        // Rodapé em todas as páginas, agora que o total é conhecido
        int total = pdf.getTotalPaginas();
        for (int p = 0; p < total; p++) {
            pdf.irParaPagina(p);
            float yr = pdf.getAltura() - 22;
            pdf.linha(MARGEM, yr - 10, largura - MARGEM, yr - 10, CINZA_LINHA, 0.6f);
            pdf.texto("TecnoStock  •  Sistema de Gerenciamento de Estoque  •  Documento gerado automaticamente",
                    MARGEM, yr, 7, false, CINZA_SUAVE);
            pdf.textoDireita("Página " + (p + 1) + " de " + total, largura - MARGEM, yr, 7, true, CINZA_TEXTO);
        }
        return pdf.gerar();
    }

    private static int fundo(String destaque, int indice) {
        if (destaque != null) {
            switch (destaque) {
                case "VERDE": return VERDE_FUNDO;
                case "VERMELHO": return VERMELHO_FUNDO;
                case "AMARELO": return AMARELO_FUNDO;
                case "CINZA": return CINZA_FUNDO;
                case "AZUL": return 0xEFF6FF;
                default: break;
            }
        }
        return indice % 2 == 0 ? BRANCO : ZEBRA;
    }

    /** Faixa do topo, título, filtros e cartões de resumo. Devolve o y onde a tabela começa. */
    private static float cabecalhoCompleto(PdfWriter pdf, RelatorioTabela r) {
        float largura = pdf.getLargura();
        pdf.retangulo(0, 0, largura, 64, AZUL_ESCURO);
        pdf.retangulo(0, 64, largura, 3, AZUL);
        pdf.retangulo(MARGEM, 18, 26, 26, AZUL);
        pdf.textoCentro("TS", MARGEM + 13, 35.5f, 11, true, BRANCO);
        pdf.texto("TecnoStock", MARGEM + 34, 30, 15, true, BRANCO);
        pdf.texto("Sistema de Gerenciamento de Estoque", MARGEM + 34, 42, 7.5f, false, 0xCBD5E1);

        pdf.textoDireita(r.getTitulo(), largura - MARGEM, 30, 13, true, BRANCO);
        String emissao = "Emitido em " + DataHora.formatar(r.getEmitidoEm())
                + (r.getEmitidoPor() != null ? "  por " + r.getEmitidoPor() : "");
        pdf.textoDireita(emissao, largura - MARGEM, 43, 7.5f, false, 0xCBD5E1);

        float y = 86;
        if (r.getSubtitulo() != null) {
            pdf.texto(r.getSubtitulo(), MARGEM, y, 10, true, CINZA_TEXTO);
            y += 13;
        }
        if (r.getFiltros() != null) {
            for (String l : PdfWriter.quebrar("Filtros: " + r.getFiltros(), largura - 2 * MARGEM, 7.8f, false)) {
                pdf.texto(l, MARGEM, y, 7.8f, false, CINZA_SUAVE);
                y += 10;
            }
        }
        y += 4;

        List<Resumo> resumo = r.getResumo();
        if (!resumo.isEmpty()) {
            float util = largura - 2 * MARGEM;
            int porLinha = Math.min(resumo.size(), r.isPaisagem() ? 6 : 4);
            float gap = 8;
            float w = (util - gap * (porLinha - 1)) / porLinha;
            float h = 38;
            for (int i = 0; i < resumo.size(); i++) {
                int col = i % porLinha;
                if (i > 0 && col == 0) y += h + gap;
                float x = MARGEM + col * (w + gap);
                Resumo item = resumo.get(i);
                pdf.retangulo(x, y, w, h, CINZA_FUNDO);
                pdf.retangulo(x, y, 3, h, AZUL);
                pdf.texto(PdfWriter.caber(item.rotulo().toUpperCase(), w - 14, 6.6f, true), x + 9, y + 13, 6.6f, true, CINZA_SUAVE);
                String valor = RelatorioTabela.formatar(item.valor(), item.tipo());
                pdf.texto(PdfWriter.caber(valor, w - 14, 12, true), x + 9, y + 30, 12, true, AZUL_ESCURO);
            }
            y += h + 14;
        }
        return y;
    }

    private static float cabecalhoCurto(PdfWriter pdf, RelatorioTabela r) {
        float largura = pdf.getLargura();
        pdf.retangulo(0, 0, largura, 30, AZUL_ESCURO);
        pdf.texto("TecnoStock", MARGEM, 19.5f, 10, true, BRANCO);
        pdf.textoDireita(r.getTitulo() + " (continuação)", largura - MARGEM, 19.5f, 8.5f, true, BRANCO);
        return 44;
    }

    private static float cabecalhoTabela(PdfWriter pdf, List<Coluna> colunas, float[] larguras, float y) {
        float x = MARGEM;
        float total = 0;
        for (float l : larguras) total += l;
        pdf.retangulo(MARGEM, y, total, 18, AZUL);
        for (int i = 0; i < colunas.size(); i++) {
            Coluna c = colunas.get(i);
            String t = PdfWriter.caber(c.titulo(), larguras[i] - 8, 7.4f, true);
            escreverCelula(pdf, t, x, larguras[i], y + 12, 7.4f, true, BRANCO, c.alinhamento());
            x += larguras[i];
        }
        return y + 18;
    }

    private static void desenharLinha(PdfWriter pdf, List<Coluna> colunas, float[] larguras, List<Object> valores,
                                      float y, int fundo, boolean negrito) {
        float total = 0;
        for (float l : larguras) total += l;
        pdf.retangulo(MARGEM, y, total, ALTURA_LINHA, fundo);
        pdf.linha(MARGEM, y + ALTURA_LINHA, MARGEM + total, y + ALTURA_LINHA, CINZA_LINHA, 0.4f);
        float x = MARGEM;
        for (int i = 0; i < colunas.size(); i++) {
            Coluna c = colunas.get(i);
            Object v = i < valores.size() ? valores.get(i) : null;
            String texto = PdfWriter.caber(RelatorioTabela.formatar(v, c.tipo()), larguras[i] - 8, FONTE_TABELA, negrito);
            escreverCelula(pdf, texto, x, larguras[i], y + 10.2f, FONTE_TABELA, negrito, negrito ? 0x0F172A : CINZA_TEXTO, c.alinhamento());
            x += larguras[i];
        }
    }

    private static void escreverCelula(PdfWriter pdf, String texto, float x, float w, float base, float tam,
                                       boolean negrito, int cor, Alinhamento a) {
        switch (a) {
            case DIREITA -> pdf.textoDireita(texto, x + w - 4, base, tam, negrito, cor);
            case CENTRO -> pdf.textoCentro(texto, x + w / 2, base, tam, negrito, cor);
            default -> pdf.texto(texto, x + 4, base, tam, negrito, cor);
        }
    }
}
