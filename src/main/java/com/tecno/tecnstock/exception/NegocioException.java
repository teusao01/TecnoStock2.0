package com.tecno.tecnstock.exception;

/** Violação de regra de negócio (HTTP 400, ou 409 quando é conflito). */
public class NegocioException extends RuntimeException {

    private final boolean conflito;

    public NegocioException(String mensagem) {
        this(mensagem, false);
    }

    public NegocioException(String mensagem, boolean conflito) {
        super(mensagem);
        this.conflito = conflito;
    }

    public static NegocioException conflito(String mensagem) {
        return new NegocioException(mensagem, true);
    }

    public boolean isConflito() {
        return conflito;
    }
}
