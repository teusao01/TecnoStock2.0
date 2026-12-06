package com.tecno.tecnstock.service;

import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.*;
import com.tecno.tecnstock.exception.NaoEncontradoException;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.MovimentacaoEstoque;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.model.TipoMovimentacao;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.MovimentacaoConsulta;
import com.tecno.tecnstock.repository.MovimentacaoConsulta.Restricao;
import com.tecno.tecnstock.repository.MovimentacaoEstoqueRepository;
import com.tecno.tecnstock.repository.ProdutoRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Formatador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gerenciar Estoque (caso de uso): lançamentos de entrada/saída, controle de nível e rastreamento.
 * Saldo do produto e lançamento são gravados juntos, na mesma transação, com a linha do produto travada.
 */
@Service
public class MovimentacaoEstoqueService {

    public static final int QUANTIDADE_MAXIMA = 1_000_000;

    private final MovimentacaoEstoqueRepository repository;
    private final MovimentacaoConsulta consulta;
    private final ProdutoRepository produtos;
    private final UsuarioRepository usuarios;

    public MovimentacaoEstoqueService(MovimentacaoEstoqueRepository repository, MovimentacaoConsulta consulta,
                                      ProdutoRepository produtos, UsuarioRepository usuarios) {
        this.repository = repository;
        this.consulta = consulta;
        this.produtos = produtos;
        this.usuarios = usuarios;
    }

    // ======================================================================
    // LANÇAMENTOS
    // ======================================================================

    @Transactional
    public MovimentacaoResultado entrada(MovimentacaoRequest req, UsuarioLogado usuario) {
        return movimentar(req, TipoMovimentacao.ENTRADA, usuario);
    }

    @Transactional
    public MovimentacaoResultado saida(MovimentacaoRequest req, UsuarioLogado usuario) {
        return movimentar(req, TipoMovimentacao.SAIDA, usuario);
    }

    private MovimentacaoResultado movimentar(MovimentacaoRequest req, TipoMovimentacao tipo, UsuarioLogado usuario) {
        if (req == null || req.idProduto() == null) throw new NegocioException("Selecione o produto.");
        int quantidade = validarQuantidade(req.quantidade());
        Produto produto = travar(req.idProduto());
        if (!produto.isAtivo()) {
            throw new NegocioException("O produto '" + produto.getNome() + "' está inativo. Reative-o para movimentar o estoque.");
        }
        MovimentacaoEstoque mov = lancar(produto, tipo, quantidade, req.observacao(), usuario);
        return resultado(mov, produto, usuario);
    }

    /** Controle de nível / inventário: informa a quantidade contada e o sistema lança a diferença. */
    @Transactional
    public MovimentacaoResultado ajustar(AjusteRequest req, UsuarioLogado usuario) {
        if (req == null || req.idProduto() == null) throw new NegocioException("Selecione o produto.");
        if (req.quantidadeContada() == null || req.quantidadeContada() < 0 || req.quantidadeContada() > QUANTIDADE_MAXIMA) {
            throw new NegocioException("Informe a quantidade contada (zero ou mais).");
        }
        Produto produto = travar(req.idProduto());
        int diferenca = req.quantidadeContada() - produto.saldo();
        if (diferenca == 0) {
            throw new NegocioException("O saldo do sistema (" + produto.saldo() + ") já confere com a contagem. Nada a ajustar.");
        }
        String obs = "Ajuste de inventário: sistema " + produto.saldo() + ", contado " + req.quantidadeContada()
                + (Formatador.limpar(req.observacao()) != null ? " — " + Formatador.limpar(req.observacao()) : "");
        MovimentacaoEstoque mov = lancar(produto, diferenca > 0 ? TipoMovimentacao.ENTRADA : TipoMovimentacao.SAIDA,
                Math.abs(diferenca), limitar(obs, 255), usuario);
        return resultado(mov, produto, usuario);
    }

    /** Estoque inicial informado no cadastro do produto (mesma transação do cadastro). */
    @Transactional
    public void registrarEstoqueInicial(Produto produto, int quantidade, UsuarioLogado usuario) {
        validarQuantidade(quantidade);
        lancar(travar(produto.getId()), TipoMovimentacao.ENTRADA, quantidade, "Estoque inicial no cadastro do produto", usuario);
    }

    private Produto travar(Integer idProduto) {
        return produtos.buscarParaAtualizar(idProduto).orElseThrow(() -> new NaoEncontradoException("Produto não encontrado."));
    }

    private int validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) throw new NegocioException("A quantidade deve ser maior que zero.");
        if (quantidade > QUANTIDADE_MAXIMA) throw new NegocioException("Quantidade acima do limite permitido por lançamento.");
        return quantidade;
    }

    /** Grava o lançamento e o novo saldo. A data e a hora vêm do servidor (horário de Brasília). */
    private MovimentacaoEstoque lancar(Produto produto, TipoMovimentacao tipo, int quantidade, String observacao,
                                       UsuarioLogado usuario) {
        int anterior = produto.saldo();
        int posterior = tipo == TipoMovimentacao.ENTRADA ? anterior + quantidade : anterior - quantidade;
        if (posterior < 0) {
            throw new NegocioException("Estoque insuficiente para '" + produto.getNome() + "': saldo atual "
                    + anterior + ", solicitado " + quantidade + ".");
        }
        String obs = Formatador.limpar(observacao);
        if (obs != null && obs.length() > 255) throw new NegocioException("Observação: máximo de 255 caracteres.");

        produto.setQuantidadeEstoque(posterior);
        produtos.save(produto);

        MovimentacaoEstoque m = new MovimentacaoEstoque();
        m.setTipo(tipo);
        m.setQuantidade(quantidade);
        m.setData(DataHora.agora());
        m.setIdProduto(produto.getId());
        m.setIdUsuario(usuario == null ? null : usuario.id());
        m.setSaldoAnterior(anterior);
        m.setSaldoPosterior(posterior);
        m.setObservacao(obs);
        return repository.save(m);
    }

    private MovimentacaoResultado resultado(MovimentacaoEstoque mov, Produto p, UsuarioLogado usuario) {
        Map<Integer, Usuario> us = usuario == null ? Map.of()
                : usuarios.findById(usuario.id()).map(u -> Map.of(u.getId(), u)).orElse(Map.of());
        return new MovimentacaoResultado(MovimentacaoDTO.de(mov, Map.of(p.getId(), p), us), alerta(p));
    }

    private static String alerta(Produto p) {
        if (p.saldo() == 0) return "Atenção: o estoque de '" + p.getNome() + "' ficou ZERADO.";
        if (p.minimo() > 0 && p.saldo() <= p.minimo()) {
            return "Atenção: '" + p.getNome() + "' está com estoque baixo (" + p.saldo() + " / mínimo " + p.minimo() + ").";
        }
        if (p.maximo() > 0 && p.saldo() > p.maximo()) {
            return "Atenção: '" + p.getNome() + "' passou do estoque máximo (" + p.saldo() + " / máximo " + p.maximo() + ").";
        }
        return null;
    }

    private static String limitar(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    // ======================================================================
    // CONSULTAS (rastreamento de movimentações)
    // ======================================================================

    /** Converte filtros por fornecedor, login e nome de produto em listas de ids (o MER guarda só ids). */
    @Transactional(readOnly = true)
    public Restricao restricao(FiltroMovimentacao f) {
        if (f == null) return Restricao.NENHUMA;
        List<Integer> porFornecedor = null;
        if (f.idFornecedor() != null) {
            porFornecedor = produtos.findAll().stream().filter(p -> f.idFornecedor().equals(p.getIdFornecedor()))
                    .map(Produto::getId).toList();
        }
        Integer idUsuario = null;
        if (f.usuario() != null && !f.usuario().isBlank()) {
            idUsuario = usuarios.findByCodigoIgnoreCase(f.usuario().trim()).map(Usuario::getId).orElse(-1);
        }
        List<Integer> porNome = null;
        if (f.busca() != null && !f.busca().isBlank()) {
            String termo = f.busca().trim().toLowerCase(Locale.ROOT);
            porNome = produtos.findAll().stream()
                    .filter(p -> (p.getNome() != null && p.getNome().toLowerCase(Locale.ROOT).contains(termo))
                            || (p.getDescricao() != null && p.getDescricao().toLowerCase(Locale.ROOT).contains(termo)))
                    .map(Produto::getId).toList();
        }
        return new Restricao(porFornecedor, idUsuario, porNome);
    }

    @Transactional(readOnly = true)
    public Pagina<MovimentacaoDTO> listar(FiltroMovimentacao filtro, int pagina, int tamanho) {
        int tam = Math.max(5, Math.min(tamanho, 200));
        int pag = Math.max(0, pagina);
        Restricao r = restricao(filtro);
        long total = consulta.contar(filtro, r);
        Map<Integer, Produto> mp = mapaProdutos();
        Map<Integer, Usuario> mu = mapaUsuarios();
        List<MovimentacaoDTO> itens = consulta.buscar(filtro, r, pag * tam, tam, false).stream()
                .map(m -> MovimentacaoDTO.de(m, mp, mu)).toList();
        int paginas = (int) Math.max(1, (total + tam - 1) / tam);
        return new Pagina<>(itens, pag, tam, total, paginas);
    }

    /** Histórico completo de um produto, do mais antigo para o mais recente. */
    @Transactional(readOnly = true)
    public List<MovimentacaoDTO> historicoProduto(Integer idProduto) {
        Produto p = produtos.findById(idProduto).orElseThrow(() -> new NaoEncontradoException("Produto não encontrado."));
        Map<Integer, Usuario> mu = mapaUsuarios();
        return repository.findByIdProdutoOrderByDataAscIdAsc(idProduto).stream()
                .map(m -> MovimentacaoDTO.de(m, Map.of(p.getId(), p), mu)).toList();
    }

    public Map<Integer, Produto> mapaProdutos() {
        return produtos.findAll().stream().collect(Collectors.toMap(Produto::getId, Function.identity()));
    }

    public Map<Integer, Usuario> mapaUsuarios() {
        return usuarios.findAll().stream().collect(Collectors.toMap(Usuario::getId, Function.identity()));
    }
}
