package com.tecno.tecnstock.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formatação de números no padrão brasileiro (1.234,56). */
public final class Formatador {

    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private Formatador() {
    }

    private static DecimalFormat df(String padrao) {
        DecimalFormatSymbols s = new DecimalFormatSymbols(BR);
        s.setDecimalSeparator(',');
        s.setGroupingSeparator('.');
        DecimalFormat f = new DecimalFormat(padrao, s);
        f.setRoundingMode(RoundingMode.HALF_UP);
        return f;
    }

    public static String moeda(Number valor) {
        if (valor == null) return "";
        return "R$ " + df("#,##0.00").format(valor);
    }

    public static String inteiro(Number valor) {
        if (valor == null) return "";
        return df("#,##0").format(valor);
    }

    public static String decimal(Number valor) {
        if (valor == null) return "";
        return df("#,##0.00").format(valor);
    }

    /** Recebe a fração (0.153 = 15,30%). */
    public static String percentual(Number fracao) {
        if (fracao == null) return "";
        return df("#,##0.00").format(fracao.doubleValue() * 100) + "%";
    }

    public static BigDecimal dinheiro(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO.setScale(2) : valor.setScale(2, RoundingMode.HALF_UP);
    }

    public static String somenteDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    /** Remove espaços extras; devolve null quando o texto fica vazio. */
    public static String limpar(String texto) {
        if (texto == null) return null;
        String t = texto.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }
}
