package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.dto.FornecedorDTO;
import com.tecno.tecnstock.dto.FornecedorRequest;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.service.FornecedorService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consulta: qualquer usuário logado. Cadastrar, alterar e remover: somente o administrador. */
@RestController
@RequestMapping("/api/fornecedores")
public class FornecedorController {

    private final FornecedorService service;

    public FornecedorController(FornecedorService service) {
        this.service = service;
    }

    @GetMapping
    public List<FornecedorDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public FornecedorDTO buscar(@PathVariable Integer id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public FornecedorDTO cadastrar(@RequestBody FornecedorRequest req) {
        return service.cadastrar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FornecedorDTO atualizar(@PathVariable Integer id, @RequestBody FornecedorRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MensagemDTO deletar(@PathVariable Integer id) {
        return service.deletar(id);
    }
}
