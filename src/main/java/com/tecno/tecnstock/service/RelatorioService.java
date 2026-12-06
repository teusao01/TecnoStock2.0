package com.tecno.tecnstock.service;

import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.FiltroMovimentacao;
import com.tecno.tecnstock.exception.NaoEncontradoException;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.Fornecedor;
import com.tecno.tecnstock.model.MovimentacaoEstoque;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.model.TipoMovimentacao;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.relatorio.RelatorioTabela;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Coluna;
import com.tecno.tecnstock.relatorio.RelatorioTabela.Tipo;
import com.tecno.tecnstock.repository.FornecedorRepository;
import com.tecno.tecnstock.repository.MovimentacaoConsulta;
import com.tecno.tecnstock.repository.MovimentacaoConsulta.Restricao;
import com.tecno.tecnstock.repository.ProdutoRepository;
import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Documentos;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Relatórios montados direto do banco, conforme o caso de uso da documentação:
 *  - Gerenciais (somente administrador): produtos, estoque e fornecedores.
 *  - Operacionais (administrador e funcionário): movimentações (entradas e saídas) e ficha do produto.
 * Cada método devolve um RelatorioTabela, que o controller entrega como JSON (tela), PDF ou Excel.
 */
@Service
public class RelatorioService {

    public static final List<String> GERENCIAIS = List.of("produtos", "estoque", "fornecedores");
    public static final List<String> OPERACIONAIS = List.of("movimentacoes", "ficha-produto");

    private static final String LEGENDA_MOV = "Data e hora gravadas pelo servidor no momento de cada lançamento (horário de Brasília).";
    private static final Map<String, String> NOME_SITUACAO = Map.of("OK", "Normal", "BAIXO", "Estoque baixo",
            "ZERADO", "Zerado", "ACIMA", "Acima do máximo", "INATIVO", "Inativo");

    private final MovimentacaoConsulta consulta;
    private final MovimentacaoEstoqueService movimentacoes;
    private final ProdutoRepository produtos;
    private final FornecedorRepository fornecedorRepo;
    private final FornecedorService fornecedores;

    public RelatorioService(MovimentacaoConsulta consulta, MovimentacaoEstoqueService movimentacoes, ProdutoRepository produtos,
                            FornecedorRepository fornecedorRepo, FornecedorService fornecedores) {
        this.consulta = consulta;
        this.movimentacoes = movimentacoes;
        this.produtos = produtos;
        this.fornecedorRepo = fornecedorRepo;
        this.fornecedores = fornecedores;
    }

    /** situacao: OK, BAIXO, ZERADO, ACIMA, CRITICO, INATIVO (produtos) ou ATIVO/INATIVO (fornecedores). */
    public record FiltroCadastro(Integer idFornecedor, String situacao, boolean incluirInativos, String busca) {
    }

    public static List<String> disponiveis(boolean admin) {
        List<String> l = new ArrayList<>(OPERACIONAIS);
        if (admin) l.addAll(0, GERENCIAIS);
        return l;
    }

    @Transactional(readOnly = true)
    public RelatorioTabela gerar(String nome, FiltroMovimentacao filtro, FiltroCadastro cadastro, UsuarioLogado quem) {
        if (GERENCIAIS.contains(nome) && !quem.isAdmin()) {
            throw new AccessDeniedException("Relatório gerencial: somente o administrador.");
        }
        RelatorioTabela r = switch (nome) {
            case "produtos" -> produtos(cadastro);
            case "estoque" -> estoque(cadastro);
            case "fornecedores" -> fornecedores(filtro, cadastro);
            case "movimentacoes" -> movimentacoes(filtro);
            case "ficha-produto" -> fichaProduto(filtro);
            default -> throw new NaoEncontradoException("Relatório '" + nome + "' não existe.");
        };
        r.setEmitidoPor(quem.nome() + " (" + quem.codigo() + ")");
        return r;
    }

    // ======================================================================
    // GERENCIAL 1 — PRODUTOS (cadastro)
    // ======================================================================

    private RelatorioTabela produtos(FiltroCadastro f) {
        Map<Integer, String> nomesForn = fornecedores.nomes();
        List<Produto> lista = filtrarProdutos(f);
        RelatorioTabela r = new RelatorioTabela("Relatório de Produtos", "produtos")
                .setPaisagem(true)
                .setSubtitulo("Produtos cadastrados em " + DataHora.formatar(DataHora.agora()))
                .setFiltros(descreverCadastro(f, nomesForn));
        r.coluna(Coluna.centro("Cód.", 0.5f))
                .coluna(Coluna.texto("Produto", 2.2f))
                .coluna(Coluna.texto("Descrição", 2.8f))
                .coluna(Coluna.texto("Fornecedor", 1.8f))
                .coluna(Coluna.de("Mínimo", 0.7f, Tipo.INTEIRO))
                .coluna(Coluna.de("Máximo", 0.7f, Tipo.INTEIRO))
                .coluna(Coluna.de("Data de cadastro", 1.3f, Tipo.DATAHORA))
                .coluna(Coluna.centro("Situação", 0.8f));
        int ativos = 0;
        for (Produto p : lista) {
            if (p.isAtivo()) ativos++;
            r.linha(Arrays.asList(String.valueOf(p.getId()), p.getNome(), p.getDescricao(),
                    p.getIdFornecedor() == null ? null : nomesForn.get(p.getIdFornecedor()), p.minimo(),
                    p.maximo() == 0 ? null : (Object) p.maximo(), p.getCriadoEm(), p.isAtivo() ? "Ativo" : "Inativo"),
                    p.isAtivo() ? null : "CINZA");
        }
        r.resumo("Produtos", lista.size(), Tipo.INTEIRO)
                .resumo("Ativos", ativos, Tipo.INTEIRO)
                .resumo("Inativos", lista.size() - ativos, Tipo.INTEIRO)
                .resumo("Sem fornecedor", lista.stream().filter(p -> p.getIdFornecedor() == null).count(), Tipo.INTEIRO);
        return r;
    }

    // ======================================================================
    // GERENCIAL 2 — ESTOQUE (saldos e níveis)
    // ======================================================================

    private RelatorioTabela estoque(FiltroCadastro f) {
        Map<Integer, String> nomesForn = fornecedores.nomes();
        List<Produto> lista = filtrarProdutos(f);
        RelatorioTabela r = new RelatorioTabela("Relatório de Estoque", "estoque")
                .setPaisagem(true)
                .setSubtitulo("Posição do estoque em " + DataHora.formatar(DataHora.agora()))
                .setFiltros(descreverCadastro(f, nomesForn))
                .setObservacao("Estoque baixo: saldo igual ou menor que o mínimo. Zerado: sem saldo. "
                        + "Acima do máximo: saldo maior que o estoque máximo (0 = sem limite).");
        r.coluna(Coluna.centro("Cód.", 0.5f))
                .coluna(Coluna.texto("Produto", 2.6f))
                .coluna(Coluna.texto("Fornecedor", 1.9f))
                .coluna(Coluna.de("Quantidade", 0.9f, Tipo.INTEIRO))
                .coluna(Coluna.de("Mínimo", 0.75f, Tipo.INTEIRO))
                .coluna(Coluna.de("Máximo", 0.75f, Tipo.INTEIRO))
                .coluna(Coluna.de("Falta p/ mínimo", 1.0f, Tipo.INTEIRO))
                .coluna(Coluna.centro("Situação", 1.1f));
        long unidades = 0, repor = 0;
        int baixos = 0, zerados = 0, acima = 0;
        for (Produto p : lista) {
            unidades += p.saldo();
            String sit = p.situacao();
            if ("BAIXO".equals(sit)) baixos++;
            if ("ZERADO".equals(sit)) zerados++;
            if ("ACIMA".equals(sit)) acima++;
            int falta = p.isAtivo() ? Math.max(0, p.minimo() - p.saldo()) : 0;
            repor += falta;
            String destaque = switch (sit) {
                case "ZERADO" -> "VERMELHO";
                case "BAIXO" -> "AMARELO";
                case "INATIVO" -> "CINZA";
                case "ACIMA" -> "AZUL";
                default -> null;
            };
            r.linha(Arrays.asList(String.valueOf(p.getId()), p.getNome(),
                    p.getIdFornecedor() == null ? null : nomesForn.get(p.getIdFornecedor()), p.saldo(), p.minimo(),
                    p.maximo() == 0 ? null : (Object) p.maximo(), falta == 0 ? null : (Object) falta,
                    NOME_SITUACAO.getOrDefault(sit, sit)), destaque);
        }
        r.setTotais(Arrays.asList("", "TOTAL — " + lista.size() + " produto(s)", null, unidades, null, null,
                repor == 0 ? null : (Object) repor, null));
        r.resumo("Produtos", lista.size(), Tipo.INTEIRO)
                .resumo("Unidades em estoque", unidades, Tipo.INTEIRO)
                .resumo("Estoque baixo", baixos, Tipo.INTEIRO)
                .resumo("Zerados", zerados, Tipo.INTEIRO)
                .resumo("Acima do máximo", acima, Tipo.INTEIRO)
                .resumo("Unidades p/ repor", repor, Tipo.INTEIRO);
        return r;
    }

    private List<Produto> filtrarProdutos(FiltroCadastro f) {
        String situacao = f == null || f.situacao() == null || f.situacao().isBlank() ? null : f.situacao().trim().toUpperCase(Locale.ROOT);
        if (situacao != null && !Set.of("OK", "BAIXO", "ZERADO", "ACIMA", "INATIVO", "CRITICO").contains(situacao)) {
            throw new NegocioException("Situação inválida.");
        }
        boolean inativos = f != null && (f.incluirInativos() || "INATIVO".equals(situacao));
        String busca = f == null || f.busca() == null ? "" : f.busca().trim().toLowerCase(Locale.ROOT);
        return produtos.findAllByOrderByNomeAsc().stream()
                .filter(p -> inativos || p.isAtivo())
                .filter(p -> f == null || f.idFornecedor() == null || f.idFornecedor().equals(p.getIdFornecedor()))
                .filter(p -> situacao == null
                        || ("CRITICO".equals(situacao) ? Set.of("BAIXO", "ZERADO").contains(p.situacao()) : situacao.equals(p.situacao())))
                .filter(p -> busca.isEmpty() || contem(busca, p.getNome(), p.getDescricao()))
                .toList();
    }

    private static String descreverCadastro(FiltroCadastro f, Map<Integer, String> nomesForn) {
        List<String> l = new ArrayList<>();
        if (f != null && f.busca() != null && !f.busca().isBlank()) l.add("Pesquisa: \"" + f.busca().trim() + "\"");
        if (f != null && f.idFornecedor() != null) l.add("Fornecedor: " + nomesForn.getOrDefault(f.idFornecedor(), "#" + f.idFornecedor()));
        String s = f == null || f.situacao() == null ? "" : f.situacao().trim().toUpperCase(Locale.ROOT);
        if (!s.isEmpty()) l.add("Situação: " + ("CRITICO".equals(s) ? "baixo ou zerado" : NOME_SITUACAO.getOrDefault(s, s)));
        l.add(f != null && (f.incluirInativos() || "INATIVO".equals(s)) ? "Inclui inativos" : "Somente ativos");
        return String.join("  •  ", l);
    }

    // ======================================================================
    // GERENCIAL 3 — FORNECEDORES
    // ======================================================================

    private RelatorioTabela fornecedores(FiltroMovimentacao fm, FiltroCadastro f) {
        LocalDate[] per = MovimentacaoConsulta.periodo(fm);
        String situacao = f == null || f.situacao() == null ? "" : f.situacao().trim().toUpperCase(Locale.ROOT);
        String busca = f == null || f.busca() == null ? "" : f.busca().trim().toLowerCase(Locale.ROOT);

        Map<Integer, Produto> mapa = movimentacoes.mapaProdutos();
        Map<Integer, long[]> porFornecedor = new HashMap<>(); // [produtos, unidades, abaixo do mínimo]
        for (Produto p : mapa.values()) {
            if (p.getIdFornecedor() == null || !p.isAtivo()) continue;
            long[] v = porFornecedor.computeIfAbsent(p.getIdFornecedor(), k -> new long[3]);
            v[0]++;
            v[1] += p.saldo();
            if (Set.of("BAIXO", "ZERADO").contains(p.situacao())) v[2]++;
        }
        // Entradas no período: pelo fornecedor do produto (o MER liga fornecedor ao produto)
        Map<Integer, Long> recebido = new HashMap<>();
        FiltroMovimentacao fe = new FiltroMovimentacao(per[0], per[1], "ENTRADA", null, null, null, null);
        for (MovimentacaoEstoque m : consulta.buscar(fe, Restricao.NENHUMA, null, null, true)) {
            Produto p = mapa.get(m.getIdProduto());
            if (p == null || p.getIdFornecedor() == null) continue;
            recebido.merge(p.getIdFornecedor(), (long) qtd(m), Long::sum);
        }

        List<Fornecedor> lista = fornecedorRepo.findAllByOrderByNomeAsc().stream()
                .filter(x -> situacao.isEmpty() || ("ATIVO".equals(situacao) ? x.isAtivo() : !x.isAtivo()))
                .filter(x -> busca.isEmpty() || contem(busca, x.getNome(), x.getCnpj(), x.getEmail(), x.getEndereco(), x.getTelefone()))
                .toList();

        List<String> filtros = new ArrayList<>();
        if (!busca.isEmpty()) filtros.add("Pesquisa: \"" + f.busca().trim() + "\"");
        filtros.add("ATIVO".equals(situacao) ? "Somente ativos" : "INATIVO".equals(situacao) ? "Somente inativos" : "Ativos e inativos");

        RelatorioTabela r = new RelatorioTabela("Relatório de Fornecedores", "fornecedores")
                .setPaisagem(true)
                .setSubtitulo("Entradas consideradas no período: " + DataHora.formatar(per[0]) + " a " + DataHora.formatar(per[1]))
                .setFiltros(String.join("  •  ", filtros))
                .setObservacao("Produtos e unidades consideram apenas produtos ativos. Unidades recebidas: entradas no período "
                        + "dos produtos vinculados ao fornecedor.");
        r.coluna(Coluna.texto("Fornecedor", 2.1f))
                .coluna(Coluna.texto("CNPJ", 1.3f))
                .coluna(Coluna.texto("Telefone", 1.1f))
                .coluna(Coluna.texto("E-mail", 1.7f))
                .coluna(Coluna.texto("Endereço", 2.1f))
                .coluna(Coluna.de("Produtos", 0.75f, Tipo.INTEIRO))
                .coluna(Coluna.de("Unidades", 0.8f, Tipo.INTEIRO))
                .coluna(Coluna.de("Abaixo mín.", 0.85f, Tipo.INTEIRO))
                .coluna(Coluna.de("Recebidas", 0.85f, Tipo.INTEIRO))
                .coluna(Coluna.centro("Situação", 0.8f));
        long totProd = 0, totUn = 0, totRec = 0;
        for (Fornecedor x : lista) {
            long[] v = porFornecedor.getOrDefault(x.getId(), new long[3]);
            long rec = recebido.getOrDefault(x.getId(), 0L);
            totProd += v[0];
            totUn += v[1];
            totRec += rec;
            r.linha(Arrays.asList(x.getNome(), x.getCnpj() == null ? null : Documentos.formatarCnpj(x.getCnpj()),
                    x.getTelefone(), x.getEmail(), x.getEndereco(), v[0], v[1], v[2] == 0 ? null : (Object) v[2],
                    rec == 0 ? null : (Object) rec, x.isAtivo() ? "Ativo" : "Inativo"),
                    x.isAtivo() ? (v[2] > 0 ? "AMARELO" : null) : "CINZA");
        }
        r.setTotais(Arrays.asList("TOTAL — " + lista.size() + " fornecedor(es)", null, null, null, null, totProd, totUn, null, totRec, null));
        r.resumo("Fornecedores", lista.size(), Tipo.INTEIRO)
                .resumo("Ativos", lista.stream().filter(Fornecedor::isAtivo).count(), Tipo.INTEIRO)
                .resumo("Produtos vinculados", totProd, Tipo.INTEIRO)
                .resumo("Unidades em estoque", totUn, Tipo.INTEIRO)
                .resumo("Unidades recebidas", totRec, Tipo.INTEIRO);
        return r;
    }

    // ======================================================================
    // OPERACIONAL 1 — MOVIMENTAÇÕES (entradas e saídas)
    // ======================================================================

    private RelatorioTabela movimentacoes(FiltroMovimentacao f) {
        LocalDate[] per = MovimentacaoConsulta.periodo(f);
        Map<Integer, Produto> mp = movimentacoes.mapaProdutos();
        Map<Integer, Usuario> mu = movimentacoes.mapaUsuarios();
        List<MovimentacaoEstoque> lista = consulta.buscar(f, movimentacoes.restricao(f), null, null, false);

        RelatorioTabela r = new RelatorioTabela("Relatório de Entradas e Saídas", "movimentacoes")
                .setPaisagem(true)
                .setSubtitulo("Período: " + DataHora.formatar(per[0]) + " a " + DataHora.formatar(per[1]))
                .setFiltros(descreverMov(f, mp))
                .setObservacao(LEGENDA_MOV);
        r.coluna(Coluna.de("Data / Hora", 1.45f, Tipo.DATAHORA))
                .coluna(Coluna.centro("Nº", 0.5f))
                .coluna(Coluna.centro("Tipo", 0.85f))
                .coluna(Coluna.texto("Produto", 2.4f))
                .coluna(Coluna.de("Quantidade", 0.9f, Tipo.INTEIRO))
                .coluna(Coluna.de("Saldo antes", 0.95f, Tipo.INTEIRO))
                .coluna(Coluna.de("Saldo depois", 1.0f, Tipo.INTEIRO))
                .coluna(Coluna.texto("Usuário", 1.0f))
                .coluna(Coluna.texto("Observação", 2.6f));
        long qe = 0, qs = 0;
        int le = 0, ls = 0;
        Set<Integer> movidos = new HashSet<>();
        for (MovimentacaoEstoque m : lista) {
            boolean ent = m.getTipo() == TipoMovimentacao.ENTRADA;
            if (ent) { qe += qtd(m); le++; } else { qs += qtd(m); ls++; }
            movidos.add(m.getIdProduto());
            r.linha(Arrays.asList(m.getData(), "#" + m.getId(), ent ? "ENTRADA" : "SAÍDA", nomeProduto(m, mp), qtd(m),
                    m.getSaldoAnterior(), m.getSaldoPosterior(), login(m, mu), m.getObservacao()));
        }
        r.resumo("Lançamentos", lista.size(), Tipo.INTEIRO)
                .resumo("Entradas (" + le + ")", qe, Tipo.INTEIRO)
                .resumo("Saídas (" + ls + ")", qs, Tipo.INTEIRO)
                .resumo("Variação de unidades", qe - qs, Tipo.INTEIRO)
                .resumo("Produtos movimentados", movidos.size(), Tipo.INTEIRO);
        return r;
    }

    // ======================================================================
    // OPERACIONAL 2 — FICHA DO PRODUTO (rastreamento de movimentações)
    // ======================================================================

    private RelatorioTabela fichaProduto(FiltroMovimentacao f) {
        if (f == null || f.idProduto() == null) throw new NegocioException("Selecione o produto.");
        Produto p = produtos.findById(f.idProduto()).orElseThrow(() -> new NaoEncontradoException("Produto não encontrado."));
        LocalDate[] per = MovimentacaoConsulta.periodo(f);
        boolean soTipo = f.tipo() != null && !f.tipo().isBlank();
        FiltroMovimentacao filtro = new FiltroMovimentacao(per[0], per[1], f.tipo(), p.getId(), null, null, null);
        List<MovimentacaoEstoque> lista = consulta.buscar(filtro, Restricao.NENHUMA, null, null, true);
        Map<Integer, Usuario> mu = movimentacoes.mapaUsuarios();

        LocalDate hoje = DataHora.hoje();
        FiltroMovimentacao depois = new FiltroMovimentacao(per[0], per[0].isAfter(hoje) ? per[0] : hoje, null, p.getId(), null, null, null);
        long saldoInicial = p.saldo();
        for (MovimentacaoEstoque m : consulta.buscar(depois, Restricao.NENHUMA, null, null, true)) {
            saldoInicial += m.getTipo() == TipoMovimentacao.ENTRADA ? -qtd(m) : qtd(m);
        }

        RelatorioTabela r = new RelatorioTabela("Ficha do Produto", "ficha-produto-" + p.getId())
                .setPaisagem(true)
                .setSubtitulo("#" + p.getId() + " — " + p.getNome() + "   |   Período: " + DataHora.formatar(per[0]) + " a " + DataHora.formatar(per[1]))
                .setFiltros(soTipo ? "Somente " + MovimentacaoConsulta.tipo(f.tipo()).getDescricao().toLowerCase(Locale.ROOT) + "s" : null)
                .setObservacao(LEGENDA_MOV);
        r.coluna(Coluna.de("Data / Hora", 1.45f, Tipo.DATAHORA))
                .coluna(Coluna.centro("Nº", 0.5f))
                .coluna(Coluna.de("Entrada", 0.8f, Tipo.INTEIRO))
                .coluna(Coluna.de("Saída", 0.8f, Tipo.INTEIRO))
                .coluna(Coluna.de("Saldo", 0.85f, Tipo.INTEIRO))
                .coluna(Coluna.texto("Usuário", 1.0f))
                .coluna(Coluna.texto("Observação", 3.4f));
        if (!soTipo) {
            r.linha(Arrays.asList(per[0].atStartOfDay(), "", null, null, saldoInicial, null, "SALDO INICIAL DO PERÍODO"), "CINZA");
        }
        long saldo = saldoInicial, ent = 0, sai = 0;
        for (MovimentacaoEstoque m : lista) {
            boolean e = m.getTipo() == TipoMovimentacao.ENTRADA;
            if (e) { saldo += qtd(m); ent += qtd(m); } else { saldo -= qtd(m); sai += qtd(m); }
            r.linha(Arrays.asList(m.getData(), "#" + m.getId(), e ? (Object) qtd(m) : null, e ? null : (Object) qtd(m),
                    soTipo ? m.getSaldoPosterior() : (Object) saldo, login(m, mu), m.getObservacao()));
        }
        r.setTotais(Arrays.asList(null, "TOTAL", ent, sai, soTipo ? null : (Object) saldo, null, null));
        r.resumo("Saldo inicial", saldoInicial, Tipo.INTEIRO)
                .resumo("Entradas", ent, Tipo.INTEIRO)
                .resumo("Saídas", sai, Tipo.INTEIRO)
                .resumo("Quantidade atual", p.saldo(), Tipo.INTEIRO)
                .resumo("Mínimo / máximo", p.minimo() + " / " + (p.maximo() == 0 ? "—" : String.valueOf(p.maximo())), Tipo.TEXTO);
        return r;
    }

    // ======================================================================
    // AUXILIARES
    // ======================================================================

    private static boolean contem(String termo, String... campos) {
        for (String c : campos) if (c != null && c.toLowerCase(Locale.ROOT).contains(termo)) return true;
        return false;
    }

    private static int qtd(MovimentacaoEstoque m) {
        return m.getQuantidade() == null ? 0 : m.getQuantidade();
    }

    private static String nomeProduto(MovimentacaoEstoque m, Map<Integer, Produto> mp) {
        Produto p = mp.get(m.getIdProduto());
        return p != null ? p.getNome() : "Produto #" + m.getIdProduto();
    }

    private static String login(MovimentacaoEstoque m, Map<Integer, Usuario> mu) {
        if (m.getIdUsuario() == null) return "—";
        Usuario u = mu.get(m.getIdUsuario());
        return u != null ? u.getCodigo() : "Usuário #" + m.getIdUsuario();
    }

    private String descreverMov(FiltroMovimentacao f, Map<Integer, Produto> mp) {
        List<String> partes = new ArrayList<>();
        TipoMovimentacao t = f == null ? null : MovimentacaoConsulta.tipo(f.tipo());
        partes.add("Tipo: " + (t == null ? "entradas e saídas" : t.getDescricao().toLowerCase(Locale.ROOT) + "s"));
        if (f != null) {
            if (f.idProduto() != null) {
                Produto p = mp.get(f.idProduto());
                partes.add("Produto: " + (p == null ? "#" + f.idProduto() : p.getNome()));
            }
            if (f.idFornecedor() != null) partes.add("Fornecedor: " + fornecedores.nomes().getOrDefault(f.idFornecedor(), "#" + f.idFornecedor()));
            if (f.usuario() != null && !f.usuario().isBlank()) partes.add("Usuário: " + f.usuario().trim());
            if (f.busca() != null && !f.busca().isBlank()) partes.add("Pesquisa: \"" + f.busca().trim() + "\"");
        }
        return String.join("  •  ", partes);
    }
}
