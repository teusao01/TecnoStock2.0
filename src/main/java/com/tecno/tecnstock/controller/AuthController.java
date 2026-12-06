package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.dto.*;
import com.tecno.tecnstock.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest req, HttpServletRequest http) {
        String ip = http.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = http.getRemoteAddr();
        else ip = ip.split(",")[0].trim();
        return service.login(req, ip, http.getHeader("User-Agent"));
    }

    @PostMapping("/logout")
    public MensagemDTO logout() {
        service.logout(SecurityUtils.usuarioAtual());
        return new MensagemDTO("Sessão encerrada.");
    }

    @GetMapping("/eu")
    public UsuarioDTO eu() {
        return service.eu(SecurityUtils.usuarioAtual());
    }

    @PutMapping("/senha")
    public MensagemDTO alterarSenha(@RequestBody AlterarSenhaRequest req) {
        service.alterarSenha(SecurityUtils.usuarioAtual(), req);
        return new MensagemDTO("Senha alterada. Faça login novamente com a nova senha.");
    }
}
