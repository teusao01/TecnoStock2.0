package com.tecno.tecnstock.service;

import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.dto.ProdutoDTO;
import com.tecno.tecnstock.dto.ProdutoRequest;
import com.tecno.tecnstock.exception.NaoEncontradoException;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.Fornecedor;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.repository.FornecedorRepository;
import com.tecno.tecnstock.repository.MovimentacaoEstoqueRepository;
import com.tecno.tecnstock.repository.ProdutoRepository;
import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Formatador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** RF03 — Gerenciar produtos: incluir, alterar, inativar, excluir, pesquisar e gerar relatórios. */
@Service
public class ProdutoService {

    private final ProdutoRepository repository;
    private final FornecedorRepository fornecedores;
    private final FornecedorService fornecedorService;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final MovimentacaoEstoqueService estoque;

    public ProdutoService(ProdutoRepository repository, FornecedorRepository fornecedores, FornecedorService fornecedorService,
                          MovimentacaoEstoqueRepository movimentacoes, MovimentacaoEstoqueService estoque) {
        this.repository = repository;
        this.fornecedores = fornecedores;
        this.fornecedorService = fornecedorService;
        this.movimentacoes = movimentacoes;
        this.estoque = estoque;
    }

    @Transactional(readOnly = true)
    public List<ProdutoDTO> listar() {
        Map<Integer, String> nomes = fornecedorService.nomes();
        return repository.findAllByOrderByNomeAsc().stream().map(p -> dto(p, nomes)).toList();
    }

    @Transactional(readOnly = true)
    public ProdutoDTO buscar(Integer id) {
        return dto(entidade(id), fornecedorService.nomes());
    }

    Produto entidade(Integer id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Produto não encontrado."));
    }

    @Transactional
    public ProdutoDTO cadastrar(ProdutoRequest req, UsuarioLogado usuario) {
        Produto p = new Produto();
        aplicar(p, req);
        p.setQuantidadeEstoque(0);
        p.setCriadoEm(DataHora.agora());
        Produto salvo = repository.save(p);

        Integer inicial = req.quantidadeInicial();
        if (inicial != null && inicial < 0) throw new NegocioException("A quantidade inicial não pode ser negativa.");
        if (inicial != null && inicial > 0) {
            if (!salvo.isAtivo()) throw new NegocioException("Não é possível lançar estoque inicial em produto inativo.");
            estoque.registrarEstoqueInicial(salvo, inicial, usuario);
        }
        return dto(salvo, fornecedorService.nomes());
    }

    /** Alterar: o saldo (quantidade_estoque) não é alterado aqui, só por movimentação. */
    @Transactional
    public ProdutoDTO atualizar(Integer id, ProdutoRequest req) {
        Produto p = entidade(id);
        aplicar(p, req);
        return dto(repository.save(p), fornecedorService.nomes());
    }

    /**
     * Excluir: produto com movimentações é INATIVADO (o banco apagaria junto o histórico das
     * movimentações, que deve ser mantido para auditoria). Sem movimentações, é excluído de verdade.
     */
    @Transactional
    public MensagemDTO deletar(Integer id) {
        Produto p = entidade(id);
        if (movimentacoes.existsByIdProduto(id)) {
            p.setAtivo(false);
            repository.save(p);
            return new MensagemDTO("O produto possui movimentações registradas e foi INATIVADO para preservar o histórico.");
        }
        repository.delete(p);
        return new MensagemDTO("Produto excluído com sucesso.");
    }

    private void aplicar(Produto p, ProdutoRequest req) {
        if (req == null) throw new NegocioException("Dados do produto não informados.");

        String nome = Formatador.limpar(req.nome());
        if (nome == null || nome.length() < 2) throw new NegocioException("Informe o nome do produto (mínimo 2 caracteres).");
        if (nome.length() > 100) throw new NegocioException("O nome do produto deve ter no máximo 100 caracteres.");
        String descricao = Formatador.limpar(req.descricao());
        if (descricao != null && descricao.length() > 255) throw new NegocioException("A descrição deve ter no máximo 255 caracteres.");

        int minimo = req.estoqueMinimo() == null ? 0 : req.estoqueMinimo();
        int maximo = req.estoqueMaximo() == null ? 0 : req.estoqueMaximo();
        if (minimo < 0 || minimo > MovimentacaoEstoqueService.QUANTIDADE_MAXIMA) throw new NegocioException("Estoque mínimo inválido.");
        if (maximo < 0 || maximo > MovimentacaoEstoqueService.QUANTIDADE_MAXIMA) throw new NegocioException("Estoque máximo inválido.");
        if (maximo > 0 && maximo <= minimo) {
            throw new NegocioException("O estoque máximo deve ser maior que o mínimo (ou 0 para não ter limite).");
        }

        if (req.idFornecedor() != null) {
            Fornecedor f = fornecedores.findById(req.idFornecedor())
                    .orElseThrow(() -> new NegocioException("Fornecedor selecionado não existe."));
            if (!f.isAtivo() && !req.idFornecedor().equals(p.getIdFornecedor())) {
                throw new NegocioException("O fornecedor '" + f.getNome() + "' está inativo e não pode ser vinculado.");
            }
        }

        p.setNome(nome);
        p.setDescricao(descricao);
        p.setEstoqueMinimo(minimo);
        p.setEstoqueMaximo(maximo);
        p.setIdFornecedor(req.idFornecedor());
        p.setAtivo(req.ativo() == null || req.ativo());
        if (p.getPreco() == null) p.setPreco(BigDecimal.ZERO);
    }

    ProdutoDTO dto(Produto p, Map<Integer, String> fornecedores) {
        return new ProdutoDTO(p.getId(), p.getNome(), p.getDescricao(), p.saldo(), p.minimo(), p.maximo(),
                p.getIdFornecedor(), p.getIdFornecedor() == null ? null : fornecedores.get(p.getIdFornecedor()),
                p.isAtivo(), p.situacao(), DataHora.formatar(p.getCriadoEm()));
    }
}
