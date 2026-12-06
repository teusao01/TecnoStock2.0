package com.tecno.tecnstock.service;

import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.MensagemDTO;
import com.tecno.tecnstock.dto.UsuarioDTO;
import com.tecno.tecnstock.dto.UsuarioRequest;
import com.tecno.tecnstock.exception.NaoEncontradoException;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.PerfilUsuario;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.MovimentacaoEstoqueRepository;
import com.tecno.tecnstock.repository.SessaoUsuarioRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import com.tecno.tecnstock.util.Formatador;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final SessaoUsuarioRepository sessoes;
    private final BCryptPasswordEncoder encoder;
    private final MovimentacaoEstoqueRepository movimentacoes;

    public UsuarioService(UsuarioRepository repository, SessaoUsuarioRepository sessoes, BCryptPasswordEncoder encoder,
                          MovimentacaoEstoqueRepository movimentacoes) {
        this.repository = repository;
        this.sessoes = sessoes;
        this.encoder = encoder;
        this.movimentacoes = movimentacoes;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return repository.findAllByOrderByCodigoAsc().stream().map(UsuarioDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO buscar(Integer id) {
        return UsuarioDTO.de(entidade(id));
    }

    private Usuario entidade(Integer id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado."));
    }

    @Transactional
    public UsuarioDTO cadastrar(UsuarioRequest req) {
        if (req == null) throw new NegocioException("Dados do usuário não informados.");
        Usuario u = new Usuario();
        u.setCodigo(validarCodigo(req.codigo(), null));
        u.setNome(validarNome(req.nome()));
        AuthService.validarSenha(req.senha());
        u.setSenha(encoder.encode(req.senha()));
        u.setPerfil(perfil(req.perfil()));
        u.setAtivo(req.ativo() == null || req.ativo());
        u.setCriadoEm(DataHora.agora());
        return UsuarioDTO.de(repository.save(u));
    }

    @Transactional
    public UsuarioDTO atualizar(Integer id, UsuarioRequest req, UsuarioLogado logado) {
        if (req == null) throw new NegocioException("Dados do usuário não informados.");
        Usuario u = entidade(id);
        PerfilUsuario novoPerfil = perfil(req.perfil());
        boolean novoAtivo = req.ativo() == null ? u.isAtivo() : req.ativo();

        if (u.getId().equals(logado.id())) {
            if (!novoAtivo) throw new NegocioException("Você não pode desativar o seu próprio usuário.");
            if (novoPerfil != PerfilUsuario.ADMIN) throw new NegocioException("Você não pode remover o seu próprio perfil de administrador.");
        }
        boolean deixaDeSerAdminAtivo = u.getPerfil() == PerfilUsuario.ADMIN && u.isAtivo()
                && (novoPerfil != PerfilUsuario.ADMIN || !novoAtivo);
        if (deixaDeSerAdminAtivo && repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new NegocioException("O sistema precisa ter pelo menos um administrador ativo.");
        }

        u.setCodigo(validarCodigo(req.codigo(), u.getId()));
        u.setNome(validarNome(req.nome()));
        u.setPerfil(novoPerfil);
        u.setAtivo(novoAtivo);

        boolean revogar = !novoAtivo;
        if (req.senha() != null && !req.senha().isEmpty()) {
            AuthService.validarSenha(req.senha());
            u.setSenha(encoder.encode(req.senha()));
            revogar = true;
        }
        Usuario salvo = repository.save(u);
        if (revogar && !u.getId().equals(logado.id())) {
            sessoes.apagarDoUsuario(u.getId()); // senha trocada ou usuário desativado: derruba as sessões dele
        }
        return UsuarioDTO.de(salvo);
    }

    /** Usuário com movimentações é INATIVADO: o histórico precisa continuar mostrando quem fez cada lançamento. */
    @Transactional
    public MensagemDTO deletar(Integer id, UsuarioLogado logado) {
        Usuario u = entidade(id);
        if (u.getId().equals(logado.id())) {
            throw new NegocioException("Você não pode excluir o seu próprio usuário.");
        }
        if (u.getPerfil() == PerfilUsuario.ADMIN && u.isAtivo() && repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new NegocioException("Não é possível excluir o último administrador ativo.");
        }
        sessoes.apagarDoUsuario(u.getId());
        if (movimentacoes.existsByIdUsuario(u.getId())) {
            u.setAtivo(false);
            repository.save(u);
            return new MensagemDTO("O usuário tem movimentações registradas e foi INATIVADO (não poderá mais entrar no sistema).");
        }
        repository.delete(u);
        return new MensagemDTO("Usuário excluído com sucesso.");
    }

    private String validarCodigo(String codigo, Integer idAtual) {
        String c = Formatador.limpar(codigo);
        if (c == null) throw new NegocioException("Informe o login do usuário.");
        if (!c.matches("[A-Za-z0-9._-]{3,40}")) {
            throw new NegocioException("O login deve ter de 3 a 40 caracteres, sem espaços (letras, números, ponto, hífen ou _).");
        }
        repository.findByCodigoIgnoreCase(c).ifPresent(existente -> {
            if (!existente.getId().equals(idAtual)) throw NegocioException.conflito("Já existe um usuário com o login '" + c + "'.");
        });
        return c;
    }

    private String validarNome(String nome) {
        String n = Formatador.limpar(nome);
        if (n != null && n.length() > 120) throw new NegocioException("O nome deve ter no máximo 120 caracteres.");
        return n;
    }

    private PerfilUsuario perfil(String tipo) {
        if (tipo == null || tipo.isBlank()) return PerfilUsuario.FUNCIONARIO;
        try {
            return PerfilUsuario.valueOf(tipo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new NegocioException("Perfil inválido. Use ADMIN ou FUNCIONARIO.");
        }
    }
}
