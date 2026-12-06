package com.tecno.tecnstock.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Centraliza data e hora do sistema.
 * O servidor de hospedagem e o banco (Neon) rodam em UTC/GMT; aqui tudo é
 * calculado no fuso de Brasília para que o horário gravado seja o horário real da operação.
 */
public final class DataHora {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter ARQUIVO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private DataHora() {
    }

    /** Data e hora exatas (precisão de milissegundos) no fuso de Brasília. */
    public static LocalDateTime agora() {
        return LocalDateTime.now(FUSO).truncatedTo(ChronoUnit.MILLIS);
    }

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    public static String formatar(LocalDateTime dataHora) {
        return dataHora == null ? "" : DATA_HORA.format(dataHora);
    }

    public static String formatar(LocalDate data) {
        return data == null ? "" : DATA.format(data);
    }
}
