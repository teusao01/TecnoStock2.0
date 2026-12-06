package com.tecno.tecnstock.controller;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.FiltroMovimentacao;
import com.tecno.tecnstock.dto.RelatorioVisualizacao;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.relatorio.RelatorioPdf;
import com.tecno.tecnstock.relatorio.RelatorioTabela;
import com.tecno.tecnstock.relatorio.RelatorioXlsx;
import com.tecno.tecnstock.service.RelatorioService;
import com.tecno.tecnstock.util.DataHora;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * GET /api/relatorios/{nome}?formato=json|pdf|xlsx&inicio=2026-11-01&fim=2026-11-30&...
 * Gerenciais (somente ADMIN): produtos, estoque, fornecedores. Operacionais: movimentacoes, ficha-produto.
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private static final Logger log = LoggerFactory.getLogger(RelatorioController.class);
    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @GetMapping
    public List<String> disponiveis() {
        return RelatorioService.disponiveis(SecurityUtils.usuarioAtual().isAdmin());
    }

    @GetMapping("/{nome}")
    public ResponseEntity<?> gerar(
            @PathVariable String nome,
            @RequestParam(defaultValue = "json") String formato,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Integer idProduto,
            @RequestParam(required = false) Integer idFornecedor,
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) String situacao,
            @RequestParam(defaultValue = "false") boolean incluirInativos) {

        UsuarioLogado logado = SecurityUtils.usuarioAtual();
        FiltroMovimentacao filtro = new FiltroMovimentacao(inicio, fim, tipo, idProduto, idFornecedor, usuario, busca);
        RelatorioService.FiltroCadastro cadastro = new RelatorioService.FiltroCadastro(idFornecedor, situacao, incluirInativos, busca);
        RelatorioTabela r = service.gerar(nome, filtro, cadastro, logado);

        String f = formato.toLowerCase(Locale.ROOT);
        String arquivo = "tecnostock-" + r.getNomeArquivo() + "-" + DataHora.ARQUIVO.format(r.getEmitidoEm());
        switch (f) {
            case "json":
                return ResponseEntity.ok(RelatorioVisualizacao.de(r));
            case "pdf":
                log.info("Relatório {} (PDF, {} linhas) emitido por {}", nome, r.getLinhas().size(), logado.codigo());
                return arquivo(RelatorioPdf.gerar(r), arquivo + ".pdf", MediaType.APPLICATION_PDF);
            case "xlsx":
            case "excel":
                log.info("Relatório {} (Excel, {} linhas) emitido por {}", nome, r.getLinhas().size(), logado.codigo());
                return arquivo(RelatorioXlsx.gerar(r), arquivo + ".xlsx", XLSX);
            default:
                throw new NegocioException("Formato inválido. Use json, pdf ou xlsx.");
        }
    }

    private static ResponseEntity<byte[]> arquivo(byte[] conteudo, String nome, MediaType tipo) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(tipo);
        h.setContentDisposition(ContentDisposition.attachment().filename(nome, StandardCharsets.UTF_8).build());
        h.setCacheControl("no-store");
        return ResponseEntity.ok().headers(h).body(conteudo);
    }
}
