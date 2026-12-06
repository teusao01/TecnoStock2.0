package com.tecno.tecnstock.service;

import com.tecno.tecnstock.dto.FornecedorDTO;
import com.tecno.tecnstock.dto.FornecedorRequest;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.exception.NaoEncontradoException;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.Fornecedor;
import com.tecno.tecnstock.model.Produto;
import com.tecno.tecnstock.repository.FornecedorRepository;
import com.tecno.tecnstock.repository.ProdutoRepository;
import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Documentos;
import com.tecno.tecnstock.util.Formatador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FornecedorService {

    private final FornecedorRepository repository;
    private final ProdutoRepository produtos;

    public FornecedorService(FornecedorRepository repository, ProdutoRepository produtos) {
        this.repository = repository;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public List<FornecedorDTO> listar() {
        Map<Integer, Long> contagem = produtos.findAll().stream()
                .filter(p -> p.getIdFornecedor() != null)
                .collect(Collectors.groupingBy(Produto::getIdFornecedor, Collectors.counting()));
        return repository.findAllByOrderByNomeAsc().stream()
                .map(f -> dto(f, contagem.getOrDefault(f.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public FornecedorDTO buscar(Integer id) {
        Fornecedor f = entidade(id);
        return dto(f, produtos.countByIdFornecedor(id));
    }

    Fornecedor entidade(Integer id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado."));
    }

    /** Mapa id → nome, usado para montar listas e relatórios sem consultar o banco linha a linha. */
    @Transactional(readOnly = true)
    public Map<Integer, String> nomes() {
        return repository.findAll().stream().collect(Collectors.toMap(Fornecedor::getId, Fornecedor::getNome, (a, b) -> a));
    }

    @Transactional(readOnly = true)
    public Map<Integer, Fornecedor> mapa() {
        return repository.findAll().stream().collect(Collectors.toMap(Fornecedor::getId, Function.identity()));
    }

    @Transactional
    public FornecedorDTO cadastrar(FornecedorRequest req) {
        Fornecedor f = new Fornecedor();
        f.setCriadoEm(DataHora.agora());
        aplicar(f, req);
        return dto(repository.save(f), 0);
    }

    @Transactional
    public FornecedorDTO atualizar(Integer id, FornecedorRequest req) {
        Fornecedor f = entidade(id);
        aplicar(f, req);
        return dto(repository.save(f), produtos.countByIdFornecedor(id));
    }

    /**
     * Fornecedor com produtos vinculados não é apagado (o banco desvincularia os produtos em silêncio):
     * ele é desativado. Sem vínculos, é excluído de verdade.
     */
    @Transactional
    public MensagemDTO deletar(Integer id) {
        Fornecedor f = entidade(id);
        long vinculados = produtos.countByIdFornecedor(id);
        if (vinculados > 0) {
            f.setAtivo(false);
            repository.save(f);
            return new MensagemDTO("Fornecedor possui " + vinculados + " produto(s) vinculado(s) e foi DESATIVADO em vez de excluído.");
        }
        repository.delete(f);
        return new MensagemDTO("Fornecedor excluído com sucesso.");
    }

    private void aplicar(Fornecedor f, FornecedorRequest req) {
        if (req == null) throw new NegocioException("Dados do fornecedor não informados.");

        String nome = Formatador.limpar(req.nome());
        if (nome == null || nome.length() < 2) throw new NegocioException("Informe o nome do fornecedor (mínimo 2 caracteres).");
        if (nome.length() > 100) throw new NegocioException("O nome do fornecedor deve ter no máximo 100 caracteres.");

        String cnpj = Formatador.somenteDigitos(req.cnpj());
        if (cnpj.isEmpty()) {
            cnpj = null;
        } else {
            if (!Documentos.cnpjValido(cnpj)) throw new NegocioException("CNPJ inválido. Confira os dígitos.");
            String finalCnpj = cnpj;
            repository.findAll().stream()
                    .filter(o -> !Objects.equals(o.getId(), f.getId()))
                    .filter(o -> finalCnpj.equals(Formatador.somenteDigitos(o.getCnpj())))
                    .findFirst()
                    .ifPresent(o -> {
                        throw NegocioException.conflito("Já existe um fornecedor com este CNPJ: " + o.getNome() + ".");
                    });
        }

        String telefone = Formatador.limpar(req.telefone());
        if (telefone != null && !Documentos.telefoneValido(telefone)) {
            throw new NegocioException("Telefone inválido. Use DDD + número, por exemplo (62) 99999-9999.");
        }
        String email = Formatador.limpar(req.email());
        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
            if (!Documentos.emailValido(email)) throw new NegocioException("E-mail inválido.");
        }
        String endereco = Formatador.limpar(req.endereco());
        if (endereco != null && endereco.length() > 200) throw new NegocioException("Endereço: máximo de 200 caracteres.");

        f.setNome(nome);
        f.setCnpj(cnpj);
        f.setTelefone(telefone == null ? null : Documentos.formatarTelefone(telefone));
        f.setEmail(email);
        f.setEndereco(endereco);
        f.setAtivo(req.ativo() == null || req.ativo());
    }

    private FornecedorDTO dto(Fornecedor f, long totalProdutos) {
        return new FornecedorDTO(f.getId(), f.getNome(), f.getCnpj() == null ? null : Documentos.formatarCnpj(f.getCnpj()),
                f.getTelefone(), f.getEmail(), f.getEndereco(), f.isAtivo(), totalProdutos,
                DataHora.formatar(f.getCriadoEm()));
    }
}
