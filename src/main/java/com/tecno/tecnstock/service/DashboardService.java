package com.tecno.tecnstock.service;

import com.tecno.tecnstock.dto.MovimentacaoDTO;
import com.tecno.tecnstock.dto.ProdutoDTO;
import com.tecno.tecnstock.model.Fornecedor;
import com.tecno.tecnstock.model.MovimentacaoEstoque;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.model.TipoMovimentacao;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.FornecedorRepository;
import com.tecno.tecnstock.repository.MovimentacaoEstoqueRepository;
import com.tecno.tecnstock.repository.ProdutoRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Indicadores da tela inicial: tudo em quantidades (o sistema não trabalha com preço). */
@Service
public class DashboardService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    private final ProdutoRepository produtos;
    private final FornecedorRepository fornecedores;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final ProdutoService produtoService;
    private final FornecedorService fornecedorService;
    private final UsuarioRepository usuarioRepo;

    public DashboardService(ProdutoRepository produtos, FornecedorRepository fornecedores,
                            MovimentacaoEstoqueRepository movimentacoes, ProdutoService produtoService,
                            FornecedorService fornecedorService, UsuarioRepository usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
        this.produtos = produtos;
        this.fornecedores = fornecedores;
        this.movimentacoes = movimentacoes;
        this.produtoService = produtoService;
        this.fornecedorService = fornecedorService;
    }

    public record Indicadores(int produtosAtivos, long unidades, int estoqueBaixo, int zerados, int acimaMaximo,
                              long fornecedoresAtivos, int lancamentosHoje, long entradasHoje, long saidasHoje,
                              long entradasMes, long saidasMes, int lancamentosMes) {
    }

    public record PontoSerie(String dia, long entradas, long saidas) {
    }

    public record ItemRanking(String nome, long quantidade) {
    }

    public record Painel(String atualizadoEm, Indicadores indicadores, List<PontoSerie> serie30Dias,
                         List<ItemRanking> maisMovimentados, List<ItemRanking> unidadesPorFornecedor,
                         List<ProdutoDTO> alertas, List<MovimentacaoDTO> ultimas) {
    }

    @Transactional(readOnly = true)
    public Painel painel() {
        List<Produto> todos = produtos.findAll();
        Map<Integer, Produto> mapa = todos.stream().collect(Collectors.toMap(Produto::getId, Function.identity()));
        List<Produto> ativos = todos.stream().filter(Produto::isAtivo).toList();
        Map<Integer, String> nomesForn = fornecedorService.nomes();

        long unidades = 0;
        int baixo = 0, zerado = 0, acima = 0;
        Map<String, Long> porFornecedor = new TreeMap<>();
        for (Produto p : ativos) {
            unidades += p.saldo();
            switch (p.situacao()) {
                case "BAIXO" -> baixo++;
                case "ZERADO" -> zerado++;
                case "ACIMA" -> acima++;
                default -> { }
            }
            String forn = p.getIdFornecedor() == null ? null : nomesForn.get(p.getIdFornecedor());
            porFornecedor.merge(forn == null ? "Sem fornecedor" : forn, (long) p.saldo(), Long::sum);
        }

        LocalDate hoje = DataHora.hoje();
        LocalDate inicioSerie = hoje.minusDays(29);
        LocalDate inicioMes = hoje.withDayOfMonth(1);
        LocalDate inicio = inicioSerie.isBefore(inicioMes) ? inicioSerie : inicioMes;
        List<MovimentacaoEstoque> periodo = movimentacoes.buscarPeriodo(inicio.atStartOfDay(), hoje.plusDays(1).atStartOfDay());

        Map<LocalDate, long[]> serie = new LinkedHashMap<>();
        for (LocalDate d = inicioSerie; !d.isAfter(hoje); d = d.plusDays(1)) serie.put(d, new long[2]);

        int lancHoje = 0, lancMes = 0;
        long entHoje = 0, saiHoje = 0, entMes = 0, saiMes = 0;
        Map<Integer, Long> movimentados = new HashMap<>();

        for (MovimentacaoEstoque m : periodo) {
            if (m.getData() == null) continue;
            LocalDate dia = m.getData().toLocalDate();
            int q = m.getQuantidade() == null ? 0 : m.getQuantidade();
            boolean entrada = m.getTipo() == TipoMovimentacao.ENTRADA;
            long[] ponto = serie.get(dia);
            if (ponto != null) ponto[entrada ? 0 : 1] += q;
            if (dia.equals(hoje)) {
                lancHoje++;
                if (entrada) entHoje += q; else saiHoje += q;
            }
            if (!dia.isBefore(inicioMes)) {
                lancMes++;
                if (entrada) entMes += q; else saiMes += q;
            }
            if (!entrada && !dia.isBefore(inicioSerie)) {
                movimentados.merge(m.getIdProduto(), (long) q, Long::sum);
            }
        }

        List<PontoSerie> pontos = serie.entrySet().stream()
                .map(e -> new PontoSerie(DIA.format(e.getKey()), e.getValue()[0], e.getValue()[1])).toList();

        List<ItemRanking> ranking = movimentados.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    Produto p = mapa.get(e.getKey());
                    return new ItemRanking(p == null ? "Produto #" + e.getKey() : p.getNome(), e.getValue());
                }).toList();

        List<ItemRanking> fornecedoresUn = porFornecedor.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new ItemRanking(e.getKey(), e.getValue())).toList();

        List<ProdutoDTO> alertas = ativos.stream()
                .filter(p -> Set.of("BAIXO", "ZERADO", "ACIMA").contains(p.situacao()))
                .sorted(Comparator.comparingInt((Produto p) -> "ACIMA".equals(p.situacao()) ? 1 : 0)
                        .thenComparingInt(Produto::saldo).thenComparing(Produto::getNome))
                .limit(8)
                .map(p -> produtoService.dto(p, nomesForn)).toList();

        Map<Integer, Usuario> usuarios = usuarioRepo.findAll().stream().collect(Collectors.toMap(Usuario::getId, Function.identity()));
        List<MovimentacaoDTO> ultimas = movimentacoes.ultimas(PageRequest.of(0, 10)).stream()
                .map(m -> MovimentacaoDTO.de(m, mapa, usuarios)).toList();

        long fornAtivos = fornecedores.findAll().stream().filter(Fornecedor::isAtivo).count();

        Indicadores ind = new Indicadores(ativos.size(), unidades, baixo, zerado, acima, fornAtivos,
                lancHoje, entHoje, saiHoje, entMes, saiMes, lancMes);
        return new Painel(DataHora.formatar(DataHora.agora()), ind, pontos, ranking, fornecedoresUn, alertas, ultimas);
    }
}
