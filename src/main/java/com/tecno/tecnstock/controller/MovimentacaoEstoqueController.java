package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.dto.*;
import com.tecno.tecnstock.service.MovimentacaoEstoqueService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Gerenciar Estoque: lançamentos de entrada/saída, controle de nível e rastreamento (administrador e funcionário). */
@RestController
@RequestMapping("/api/estoque")
public class MovimentacaoEstoqueController {

    private final MovimentacaoEstoqueService service;

    public MovimentacaoEstoqueController(MovimentacaoEstoqueService service) {
        this.service = service;
    }

    @PostMapping("/entrada")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResultado entrada(@RequestBody MovimentacaoRequest req) {
        return service.entrada(req, SecurityUtils.usuarioAtual());
    }

    @PostMapping("/saida")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResultado saida(@RequestBody MovimentacaoRequest req) {
        return service.saida(req, SecurityUtils.usuarioAtual());
    }

    /** Controle de níveis / inventário (caso de uso do funcionário). */
    @PostMapping("/ajuste")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResultado ajuste(@RequestBody AjusteRequest req) {
        return service.ajustar(req, SecurityUtils.usuarioAtual());
    }

    @GetMapping("/movimentacoes")
    public Pagina<MovimentacaoDTO> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Integer idProduto,
            @RequestParam(required = false) Integer idFornecedor,
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "25") int tamanho) {
        return service.listar(new FiltroMovimentacao(inicio, fim, tipo, idProduto, idFornecedor, usuario, busca),
                pagina, tamanho);
    }

    @GetMapping("/produto/{idProduto}/historico")
    public List<MovimentacaoDTO> historico(@PathVariable Integer idProduto) {
        return service.historicoProduto(idProduto);
    }
}
