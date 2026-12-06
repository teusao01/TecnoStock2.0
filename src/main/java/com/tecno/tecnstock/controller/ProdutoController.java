package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.dto.ProdutoDTO;
import com.tecno.tecnstock.dto.ProdutoRequest;
import com.tecno.tecnstock.service.ProdutoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Conforme a documentação: o funcionário tem "gerenciamento parcial de produtos" (consultar,
 * cadastrar e editar); excluir é exclusivo do administrador.
 */
@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProdutoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ProdutoDTO buscar(@PathVariable Integer id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoDTO cadastrar(@RequestBody ProdutoRequest req) {
        return service.cadastrar(req, SecurityUtils.usuarioAtual());
    }

    @PutMapping("/{id}")
    public ProdutoDTO atualizar(@PathVariable Integer id, @RequestBody ProdutoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MensagemDTO deletar(@PathVariable Integer id) {
        return service.deletar(id);
    }
}
