package com.tecno.tecnstock.relatorio;

import com.tecno.tecnstock.relatorio.RelatorioTabela.Coluna;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Linha;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Resumo;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Tipo;
import com.tecno.tecnstock.util.DataHora;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gerador de planilha Excel (.xlsx / Office Open XML) próprio, sem bibliotecas externas.
 * Aba 1: dados com cabeçalho congelado, filtro automático e formatos nativos
 * (moeda, data/hora, número), então o usuário pode somar, ordenar e filtrar no Excel.
 * Aba 2: resumo e informações de emissão.
 */
public final class RelatorioXlsx {

    // Índices dos estilos definidos em styles.xml (cellXfs)
    private static final int S_TITULO = 1, S_INFO = 2, S_CABECALHO = 3, S_TEXTO = 4, S_INTEIRO = 5, S_MOEDA = 6,
            S_DATAHORA = 7, S_PERCENTUAL = 8, S_DECIMAL = 9, S_TOTAL_TEXTO = 10, S_TOTAL_INTEIRO = 11,
            S_TOTAL_MOEDA = 12, S_ROTULO = 13, S_TOTAL_DECIMAL = 14, S_TOTAL_PERCENTUAL = 15;

    private static final LocalDateTime EPOCA_EXCEL = LocalDateTime.of(1899, 12, 30, 0, 0);

    private RelatorioXlsx() {
    }

    public static byte[] gerar(RelatorioTabela r) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            entrada(zip, "[Content_Types].xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
                    </Types>""");
            entrada(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
                    </Relationships>""");
            entrada(zip, "docProps/core.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
                    <dc:title>%s</dc:title><dc:creator>TecnoStock</dc:creator>
                    </cp:coreProperties>""".formatted(xml(r.getTitulo())));
            entrada(zip, "xl/workbook.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets><sheet name="Dados" sheetId="1" r:id="rId1"/><sheet name="Resumo" sheetId="2" r:id="rId2"/></sheets>
                    <definedNames><definedName name="_xlnm._FilterDatabase" localSheetId="0" hidden="1">%s</definedName></definedNames>
                    </workbook>""".formatted(xml("Dados!" + intervaloFiltro(r, true))));
            entrada(zip, "xl/_rels/workbook.xml.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
                    <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                    </Relationships>""");
            entrada(zip, "xl/styles.xml", ESTILOS);
            entrada(zip, "xl/worksheets/sheet1.xml", planilhaDados(r));
            entrada(zip, "xl/worksheets/sheet2.xml", planilhaResumo(r));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private static final int LINHA_CABECALHO = 5; // linhas 1-3: título/informações; 5: cabeçalho

    private static String intervaloFiltro(RelatorioTabela r, boolean absoluto) {
        int ultima = LINHA_CABECALHO + Math.max(1, r.getLinhas().size());
        String col = coluna(r.getColunas().size() - 1);
        return absoluto ? "$A$" + LINHA_CABECALHO + ":$" + col + "$" + ultima : "A" + LINHA_CABECALHO + ":" + col + ultima;
    }

    private static String planilhaDados(RelatorioTabela r) {
        List<Coluna> colunas = r.getColunas();
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
                .append("<sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>")
                .append("<sheetViews><sheetView workbookViewId=\"0\" showGridLines=\"0\">")
                .append("<pane ySplit=\"").append(LINHA_CABECALHO).append("\" topLeftCell=\"A").append(LINHA_CABECALHO + 1)
                .append("\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
                .append("<sheetFormatPr defaultRowHeight=\"16\"/><cols>");
        for (int i = 0; i < colunas.size(); i++) {
            sb.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1).append("\" width=\"")
                    .append(larguraColuna(r, i)).append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols><sheetData>");

        // Título e informações
        sb.append("<row r=\"1\" ht=\"24\" customHeight=\"1\">").append(celulaTexto("A1", "TecnoStock — " + r.getTitulo(), S_TITULO)).append("</row>");
        String info = "Emitido em " + DataHora.formatar(r.getEmitidoEm()) + (r.getEmitidoPor() != null ? " por " + r.getEmitidoPor() : "");
        sb.append("<row r=\"2\">").append(celulaTexto("A2", (r.getSubtitulo() != null ? r.getSubtitulo() + "  |  " : "") + info, S_INFO)).append("</row>");
        if (r.getFiltros() != null) {
            sb.append("<row r=\"3\">").append(celulaTexto("A3", "Filtros: " + r.getFiltros(), S_INFO)).append("</row>");
        }

        // Cabeçalho
        sb.append("<row r=\"").append(LINHA_CABECALHO).append("\" ht=\"20\" customHeight=\"1\">");
        for (int i = 0; i < colunas.size(); i++) {
            sb.append(celulaTexto(coluna(i) + LINHA_CABECALHO, colunas.get(i).titulo(), S_CABECALHO));
        }
        sb.append("</row>");

        int numero = LINHA_CABECALHO + 1;
        for (Linha linha : r.getLinhas()) {
            sb.append("<row r=\"").append(numero).append("\">");
            for (int i = 0; i < colunas.size(); i++) {
                Object v = i < linha.valores().size() ? linha.valores().get(i) : null;
                sb.append(celula(coluna(i) + numero, v, colunas.get(i).tipo(), false));
            }
            sb.append("</row>");
            numero++;
        }

        if (r.getTotais() != null) {
            sb.append("<row r=\"").append(numero).append("\" ht=\"18\" customHeight=\"1\">");
            for (int i = 0; i < colunas.size(); i++) {
                Object v = i < r.getTotais().size() ? r.getTotais().get(i) : null;
                sb.append(celula(coluna(i) + numero, v, colunas.get(i).tipo(), true));
            }
            sb.append("</row>");
        }

        sb.append("</sheetData>");
        if (!r.getLinhas().isEmpty()) sb.append("<autoFilter ref=\"").append(intervaloFiltro(r, false)).append("\"/>");
        sb.append("<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.5\" bottom=\"0.5\" header=\"0.3\" footer=\"0.3\"/>")
                .append("<pageSetup paperSize=\"9\" orientation=\"").append(r.isPaisagem() ? "landscape" : "portrait")
                .append("\" fitToWidth=\"1\" fitToHeight=\"0\"/>")
                .append("</worksheet>");
        return sb.toString();
    }

    private static String planilhaResumo(RelatorioTabela r) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                .append("<sheetViews><sheetView workbookViewId=\"0\" showGridLines=\"0\"/></sheetViews>")
                .append("<cols><col min=\"1\" max=\"1\" width=\"38\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"28\" customWidth=\"1\"/></cols>")
                .append("<sheetData>");
        sb.append("<row r=\"1\" ht=\"24\" customHeight=\"1\">").append(celulaTexto("A1", "Resumo — " + r.getTitulo(), S_TITULO)).append("</row>");
        int n = 3;
        sb.append(linhaPar(n++, "Emitido em", DataHora.formatar(r.getEmitidoEm())));
        if (r.getEmitidoPor() != null) sb.append(linhaPar(n++, "Emitido por", r.getEmitidoPor()));
        if (r.getSubtitulo() != null) sb.append(linhaPar(n++, "Período / escopo", r.getSubtitulo()));
        if (r.getFiltros() != null) sb.append(linhaPar(n++, "Filtros", r.getFiltros()));
        sb.append(linhaPar(n++, "Registros", String.valueOf(r.getLinhas().size())));
        n++;
        sb.append("<row r=\"").append(n).append("\">").append(celulaTexto("A" + n, "Indicador", S_CABECALHO))
                .append(celulaTexto("B" + n, "Valor", S_CABECALHO)).append("</row>");
        n++;
        for (Resumo item : r.getResumo()) {
            sb.append("<row r=\"").append(n).append("\">").append(celulaTexto("A" + n, item.rotulo(), S_TEXTO))
                    .append(celula("B" + n, item.valor(), item.tipo(), false)).append("</row>");
            n++;
        }
        if (r.getObservacao() != null) {
            n++;
            sb.append("<row r=\"").append(n).append("\">").append(celulaTexto("A" + n, r.getObservacao(), S_INFO)).append("</row>");
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static String linhaPar(int n, String rotulo, String valor) {
        return "<row r=\"" + n + "\">" + celulaTexto("A" + n, rotulo, S_ROTULO) + celulaTexto("B" + n, valor, S_TEXTO) + "</row>";
    }

    private static String celula(String ref, Object valor, Tipo tipo, boolean total) {
        if (valor == null) {
            return "<c r=\"" + ref + "\" s=\"" + (total ? S_TOTAL_TEXTO : S_TEXTO) + "\"/>";
        }
        if (valor instanceof LocalDateTime dt) {
            double serial = ChronoUnit.MILLIS.between(EPOCA_EXCEL, dt) / 86_400_000d;
            return "<c r=\"" + ref + "\" s=\"" + S_DATAHORA + "\"><v>" + serial + "</v></c>";
        }
        if (valor instanceof Number num) {
            int estilo = switch (tipo) {
                case MOEDA -> total ? S_TOTAL_MOEDA : S_MOEDA;
                case PERCENTUAL -> total ? S_TOTAL_PERCENTUAL : S_PERCENTUAL;
                case DECIMAL -> total ? S_TOTAL_DECIMAL : S_DECIMAL;
                default -> total ? S_TOTAL_INTEIRO : S_INTEIRO;
            };
            return "<c r=\"" + ref + "\" s=\"" + estilo + "\"><v>" + num.toString() + "</v></c>";
        }
        return celulaTexto(ref, valor.toString(), total ? S_TOTAL_TEXTO : S_TEXTO);
    }

    private static String celulaTexto(String ref, String texto, int estilo) {
        return "<c r=\"" + ref + "\" s=\"" + estilo + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" + xml(texto) + "</t></is></c>";
    }

    private static int larguraColuna(RelatorioTabela r, int i) {
        Coluna c = r.getColunas().get(i);
        int max = c.titulo().length() + 4;
        int amostra = 0;
        for (Linha l : r.getLinhas()) {
            if (amostra++ > 500) break;
            Object v = i < l.valores().size() ? l.valores().get(i) : null;
            max = Math.max(max, RelatorioTabela.formatar(v, c.tipo()).length() + 2);
        }
        if (c.tipo() == Tipo.DATAHORA) max = Math.max(max, 20);
        return Math.min(Math.max(max, 8), 60);
    }

    /** 0 → A, 25 → Z, 26 → AA ... */
    private static String coluna(int indice) {
        StringBuilder sb = new StringBuilder();
        int n = indice + 1;
        while (n > 0) {
            int resto = (n - 1) % 26;
            sb.insert(0, (char) ('A' + resto));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    private static String xml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch);
                }
            }
        }
        return sb.toString();
    }

    private static void entrada(ZipOutputStream zip, String nome, String conteudo) throws IOException {
        zip.putNextEntry(new ZipEntry(nome));
        zip.write(conteudo.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static final String ESTILOS = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
            <numFmts count="3">
              <numFmt numFmtId="164" formatCode="&quot;R$&quot;\\ #,##0.00"/>
              <numFmt numFmtId="165" formatCode="dd/mm/yyyy\\ hh:mm:ss"/>
              <numFmt numFmtId="166" formatCode="#,##0"/>
            </numFmts>
            <fonts count="5">
              <font><sz val="10"/><color rgb="FF1E293B"/><name val="Calibri"/><family val="2"/></font>
              <font><b/><sz val="15"/><color rgb="FF0F172A"/><name val="Calibri"/><family val="2"/></font>
              <font><i/><sz val="9"/><color rgb="FF64748B"/><name val="Calibri"/><family val="2"/></font>
              <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/><family val="2"/></font>
              <font><b/><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/><family val="2"/></font>
            </fonts>
            <fills count="4">
              <fill><patternFill patternType="none"/></fill>
              <fill><patternFill patternType="gray125"/></fill>
              <fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/><bgColor indexed="64"/></patternFill></fill>
              <fill><patternFill patternType="solid"><fgColor rgb="FFDBEAFE"/><bgColor indexed="64"/></patternFill></fill>
            </fills>
            <borders count="3">
              <border><left/><right/><top/><bottom/><diagonal/></border>
              <border><left/><right/><top/><bottom style="thin"><color rgb="FFE2E8F0"/></bottom><diagonal/></border>
              <border><left/><right/><top style="medium"><color rgb="FF1D4ED8"/></top><bottom style="thin"><color rgb="FF1D4ED8"/></bottom><diagonal/></border>
            </borders>
            <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
            <cellXfs count="16">
              <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
              <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
              <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
              <xf numFmtId="0" fontId="3" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
              <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
              <xf numFmtId="166" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
              <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
              <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center"/></xf>
              <xf numFmtId="10" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
              <xf numFmtId="4" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
              <xf numFmtId="0" fontId="4" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
              <xf numFmtId="166" fontId="4" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
              <xf numFmtId="164" fontId="4" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
              <xf numFmtId="0" fontId="4" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1"/>
              <xf numFmtId="4" fontId="4" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
              <xf numFmtId="10" fontId="4" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            </cellXfs>
            <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
            </styleSheet>""";
}
