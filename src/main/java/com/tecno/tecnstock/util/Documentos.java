package com.tecno.tecnstock.util;

import java.util.regex.Pattern;

/** Validação de CNPJ e CPF (dígitos verificadores), e-mail e telefone. */
public final class Documentos {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Documentos() {
    }

    public static boolean cnpjValido(String cnpj) {
        String d = Formatador.somenteDigitos(cnpj);
        if (d.length() != 14 || d.chars().distinct().count() == 1) return false;
        int[] p1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] p2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return digito(d, p1) == d.charAt(12) - '0' && digito(d, p2) == d.charAt(13) - '0';
    }

    private static int digito(String d, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) soma += (d.charAt(i) - '0') * pesos[i];
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    public static String formatarCnpj(String cnpj) {
        String d = Formatador.somenteDigitos(cnpj);
        if (d.length() != 14) return cnpj;
        return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/"
                + d.substring(8, 12) + "-" + d.substring(12);
    }

    public static boolean cpfValido(String cpf) {
        String d = Formatador.somenteDigitos(cpf);
        if (d.length() != 11 || d.chars().distinct().count() == 1) return false;
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) soma += (d.charAt(i) - '0') * (t + 1 - i);
            int dv = (soma * 10) % 11 % 10;
            if (dv != d.charAt(t) - '0') return false;
        }
        return true;
    }

    public static String formatarCpf(String cpf) {
        String d = Formatador.somenteDigitos(cpf);
        if (d.length() != 11) return cpf;
        return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }

    public static boolean emailValido(String email) {
        return email != null && email.length() <= 100 && EMAIL.matcher(email).matches();
    }

    public static boolean telefoneValido(String telefone) {
        String d = Formatador.somenteDigitos(telefone);
        return d.length() >= 10 && d.length() <= 13;
    }

    public static String formatarTelefone(String telefone) {
        String d = Formatador.somenteDigitos(telefone);
        if (d.length() == 11) return "(" + d.substring(0, 2) + ") " + d.substring(2, 7) + "-" + d.substring(7);
        if (d.length() == 10) return "(" + d.substring(0, 2) + ") " + d.substring(2, 6) + "-" + d.substring(6);
        return telefone;
    }
}
