package com.tecno.tecnstock.config;

import com.tecno.tecnstock.exception.NegocioException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class SecurityUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private SecurityUtils() {
    }

    /** Usuário autenticado da requisição atual. */
    public static UsuarioLogado usuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioLogado u) {
            return u;
        }
        throw new NegocioException("Sessão inválida. Faça login novamente.");
    }

    /** Token de 256 bits, impossível de adivinhar. */
    public static String novoToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
