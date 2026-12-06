package com.tecno.tecnstock.relatorio;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gerador de PDF próprio, sem bibliotecas externas (PDF 1.4).
 * Usa as fontes padrão Helvetica e Helvetica-Bold com codificação WinAnsi,
 * que cobre todos os acentos do português. Coordenadas com origem no canto
 * SUPERIOR esquerdo, em pontos (1/72 de polegada).
 */
public class PdfWriter {

    public static final float A4_LARGURA = 595.28f;
    public static final float A4_ALTURA = 841.89f;

    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    /** Larguras dos caracteres (1/1000 do tamanho da fonte), índice = código WinAnsi. */
    private static final int[] W_REGULAR = {0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,278,278,355,556,556,889,667,191,333,333,389,584,278,333,278,278,556,556,556,556,556,556,556,556,556,556,278,278,584,584,584,556,1015,667,667,722,722,667,611,778,722,278,500,667,556,833,722,778,667,778,722,667,611,722,667,944,667,667,611,278,278,278,469,556,333,556,556,500,556,556,278,556,556,222,222,500,222,833,556,556,556,556,333,500,278,556,500,722,500,500,500,334,260,334,584,350,556,350,222,556,333,1000,556,556,333,1000,667,333,1000,350,611,350,350,222,222,333,333,350,556,1000,333,1000,500,333,944,350,500,667,278,333,556,556,556,556,260,556,333,737,370,556,584,333,737,333,400,584,333,333,333,556,537,278,333,333,365,556,834,834,834,611,667,667,667,667,667,667,1000,722,667,667,667,667,278,278,278,278,722,722,778,778,778,778,778,584,778,722,722,722,722,667,667,611,556,556,556,556,556,556,889,500,556,556,556,556,278,278,278,278,556,556,556,556,556,556,556,584,611,556,556,556,556,500,556,500};
    private static final int[] W_BOLD = {0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,278,333,474,556,556,889,722,238,333,333,389,584,278,333,278,278,556,556,556,556,556,556,556,556,556,556,333,333,584,584,584,611,975,722,722,722,722,667,611,778,722,278,556,722,611,833,722,778,667,778,722,667,611,722,667,944,667,667,611,333,278,333,584,556,333,556,611,556,611,556,333,611,611,278,278,556,278,889,611,611,611,611,389,556,333,611,556,778,556,556,500,389,280,389,584,350,556,350,278,556,500,1000,556,556,333,1000,667,333,1000,350,611,350,350,278,278,500,500,350,556,1000,333,1000,556,333,944,350,500,667,278,333,556,556,556,556,280,556,333,737,370,556,584,333,737,333,400,584,333,333,333,611,556,278,333,333,365,556,834,834,834,611,722,722,722,722,722,722,1000,722,667,667,667,667,278,278,278,278,722,722,778,778,778,778,778,584,778,722,722,722,722,667,667,611,556,556,556,556,556,556,889,556,556,556,556,556,278,278,278,278,611,611,611,611,611,611,611,584,611,611,611,611,611,556,611,556};

    private final float largura;
    private final float altura;
    private final List<StringBuilder> paginas = new ArrayList<>();
    private StringBuilder atual;
    private final String tituloDocumento;

    public PdfWriter(boolean paisagem, String tituloDocumento) {
        this.largura = paisagem ? A4_ALTURA : A4_LARGURA;
        this.altura = paisagem ? A4_LARGURA : A4_ALTURA;
        this.tituloDocumento = tituloDocumento;
    }

    public float getLargura() { return largura; }
    public float getAltura() { return altura; }
    public int getTotalPaginas() { return paginas.size(); }

    public void novaPagina() {
        atual = new StringBuilder();
        paginas.add(atual);
    }

    /** Volta a desenhar numa página já criada (usado para o rodapé "Página X de Y"). */
    public void irParaPagina(int indice) {
        atual = paginas.get(indice);
    }

    // ------------------------------------------------------------------ medidas

    public static float larguraTexto(String texto, float tamanho, boolean negrito) {
        if (texto == null) return 0;
        int[] w = negrito ? W_BOLD : W_REGULAR;
        byte[] bytes = texto.getBytes(WIN_ANSI);
        float total = 0;
        for (byte b : bytes) total += w[b & 0xFF];
        return total * tamanho / 1000f;
    }

    /** Corta o texto com "..." para caber na largura. */
    public static String caber(String texto, float maxLargura, float tamanho, boolean negrito) {
        if (texto == null) return "";
        if (larguraTexto(texto, tamanho, negrito) <= maxLargura) return texto;
        String reticencias = "...";
        float lr = larguraTexto(reticencias, tamanho, negrito);
        int fim = texto.length();
        while (fim > 0 && larguraTexto(texto.substring(0, fim), tamanho, negrito) + lr > maxLargura) fim--;
        return texto.substring(0, fim).stripTrailing() + reticencias;
    }

    /** Quebra o texto em linhas que caibam na largura. */
    public static List<String> quebrar(String texto, float maxLargura, float tamanho, boolean negrito) {
        List<String> linhas = new ArrayList<>();
        if (texto == null || texto.isEmpty()) return linhas;
        StringBuilder linha = new StringBuilder();
        for (String palavra : texto.split(" ")) {
            String teste = linha.length() == 0 ? palavra : linha + " " + palavra;
            if (larguraTexto(teste, tamanho, negrito) <= maxLargura || linha.length() == 0) {
                linha.setLength(0);
                linha.append(teste);
            } else {
                linhas.add(linha.toString());
                linha.setLength(0);
                linha.append(palavra);
            }
        }
        if (linha.length() > 0) linhas.add(linha.toString());
        return linhas;
    }

    // ------------------------------------------------------------------ desenho

    private static String n(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String cor(int rgb) {
        return n(((rgb >> 16) & 0xFF) / 255f) + " " + n(((rgb >> 8) & 0xFF) / 255f) + " " + n((rgb & 0xFF) / 255f);
    }

    public void retangulo(float x, float y, float w, float h, int corFundo) {
        atual.append(cor(corFundo)).append(" rg ")
                .append(n(x)).append(' ').append(n(altura - y - h)).append(' ').append(n(w)).append(' ').append(n(h))
                .append(" re f\n");
    }

    public void contorno(float x, float y, float w, float h, int corLinha, float espessura) {
        atual.append(cor(corLinha)).append(" RG ").append(n(espessura)).append(" w ")
                .append(n(x)).append(' ').append(n(altura - y - h)).append(' ').append(n(w)).append(' ').append(n(h))
                .append(" re S\n");
    }

    public void linha(float x1, float y1, float x2, float y2, int corLinha, float espessura) {
        atual.append(cor(corLinha)).append(" RG ").append(n(espessura)).append(" w ")
                .append(n(x1)).append(' ').append(n(altura - y1)).append(" m ")
                .append(n(x2)).append(' ').append(n(altura - y2)).append(" l S\n");
    }

    /** y = linha de base do texto. */
    public void texto(String texto, float x, float y, float tamanho, boolean negrito, int corTexto) {
        if (texto == null || texto.isEmpty()) return;
        atual.append("BT ").append(cor(corTexto)).append(" rg /").append(negrito ? "F2" : "F1").append(' ')
                .append(n(tamanho)).append(" Tf ").append(n(x)).append(' ').append(n(altura - y)).append(" Td (")
                .append(escapar(texto)).append(") Tj ET\n");
    }

    public void textoDireita(String texto, float xDireita, float y, float tamanho, boolean negrito, int corTexto) {
        texto(texto, xDireita - larguraTexto(texto, tamanho, negrito), y, tamanho, negrito, corTexto);
    }

    public void textoCentro(String texto, float xCentro, float y, float tamanho, boolean negrito, int corTexto) {
        texto(texto, xCentro - larguraTexto(texto, tamanho, negrito) / 2, y, tamanho, negrito, corTexto);
    }

    /** Escapa o texto para PDF. Caracteres fora do WinAnsi viram '?'. Bytes acima de 127 saem em octal. */
    private static String escapar(String texto) {
        byte[] bytes = texto.getBytes(WIN_ANSI);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            int c = b & 0xFF;
            if (c == '(' || c == ')' || c == '\\') {
                sb.append('\\').append((char) c);
            } else if (c < 32 || c > 126) {
                sb.append('\\').append(String.format("%03o", c));
            } else {
                sb.append((char) c);
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ arquivo

    public byte[] gerar() {
        if (paginas.isEmpty()) novaPagina();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        int total = 4 + paginas.size() * 2 + 1; // catálogo, páginas, 2 fontes, (página+conteúdo)×N, info
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < paginas.size(); i++) kids.append(5 + i * 2).append(" 0 R ");

        escrever(out, "%PDF-1.4\n%âãÏÓ\n");
        objeto(out, offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        objeto(out, offsets, 2, "<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + paginas.size() + " >>");
        objeto(out, offsets, 3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        objeto(out, offsets, 4, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        for (int i = 0; i < paginas.size(); i++) {
            int pagina = 5 + i * 2;
            int conteudo = pagina + 1;
            objeto(out, offsets, pagina, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + n(largura) + " " + n(altura)
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + conteudo + " 0 R >>");
            byte[] stream = paginas.get(i).toString().getBytes(WIN_ANSI);
            offsets.add(out.size());
            escrever(out, conteudo + " 0 obj\n<< /Length " + stream.length + " >>\nstream\n");
            out.writeBytes(stream);
            escrever(out, "\nendstream\nendobj\n");
        }
        String data = "D:" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        objeto(out, offsets, total, "<< /Title (" + escapar(tituloDocumento) + ") /Producer (TecnoStock) /Creator (TecnoStock)"
                + " /CreationDate (" + data + ") >>");

        int xref = out.size();
        StringBuilder sb = new StringBuilder("xref\n0 ").append(total + 1).append("\n0000000000 65535 f \n");
        for (int off : offsets) sb.append(String.format("%010d 00000 n \n", off));
        sb.append("trailer\n<< /Size ").append(total + 1).append(" /Root 1 0 R /Info ").append(total)
                .append(" 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        escrever(out, sb.toString());
        return out.toByteArray();
    }

    private void objeto(ByteArrayOutputStream out, List<Integer> offsets, int numero, String corpo) {
        offsets.add(out.size());
        escrever(out, numero + " 0 obj\n" + corpo + "\nendobj\n");
    }

    private static void escrever(ByteArrayOutputStream out, String s) {
        out.writeBytes(s.getBytes(WIN_ANSI));
    }
}
