package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.dto.UsuarioDTO;
import com.tecno.tecnstock.dto.UsuarioRequest;
import com.tecno.tecnstock.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Gestão de usuários: somente administradores. */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public UsuarioDTO buscar(@PathVariable Integer id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDTO cadastrar(@RequestBody UsuarioRequest req) {
        return service.cadastrar(req);
    }

    @PutMapping("/{id}")
    public UsuarioDTO atualizar(@PathVariable Integer id, @RequestBody UsuarioRequest req) {
        return service.atualizar(id, req, SecurityUtils.usuarioAtual());
    }

    @DeleteMapping("/{id}")
    public MensagemDTO deletar(@PathVariable Integer id) {
        return service.deletar(id, SecurityUtils.usuarioAtual());
    }
}
