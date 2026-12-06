package com.tecno.tecnstock.service;

import com.tecno.tecnstock.config.SecurityUtils;
import com.tecno.tecnstock.config.UsuarioLogado;
import com.tecno.tecnstock.dto.AlterarSenhaRequest;
import com.tecno.tecnstock.dto.LoginRequest;
import com.tecno.tecnstock.dto.LoginResponse;
import com.tecno.tecnstock.dto.UsuarioDTO;
import com.tecno.tecnstock.exception.NegocioException;
import com.tecno.tecnstock.model.SessaoUsuario;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.SessaoUsuarioRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    static final Duration DURACAO_SESSAO = Duration.ofHours(10);
    private static final int MAX_TENTATIVAS = 5;
    private static final Duration BLOQUEIO = Duration.ofMinutes(5);
    public static final int SENHA_MINIMA = 6;

    private final UsuarioRepository usuarios;
    private final SessaoUsuarioRepository sessoes;
    private final BCryptPasswordEncoder encoder;

    /** Tentativas erradas por login, para barrar ataques de força bruta. */
    private final Map<String, Tentativas> tentativas = new ConcurrentHashMap<>();

    private static final class Tentativas {
        int erros;
        LocalDateTime bloqueadoAte;
    }

    public AuthService(UsuarioRepository usuarios, SessaoUsuarioRepository sessoes, BCryptPasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.sessoes = sessoes;
        this.encoder = encoder;
    }

    @Transactional
    public LoginResponse login(LoginRequest req, String ip, String navegador) {
        if (req == null || req.codigo() == null || req.codigo().isBlank() || req.senha() == null || req.senha().isEmpty()) {
            throw new NegocioException("Informe usuário e senha.");
        }
        String chave = req.codigo().trim().toLowerCase(Locale.ROOT);
        LocalDateTime agora = DataHora.agora();

        Tentativas t = tentativas.get(chave);
        if (t != null && t.bloqueadoAte != null && t.bloqueadoAte.isAfter(agora)) {
            long minutos = Math.max(1, Duration.between(agora, t.bloqueadoAte).toMinutes() + 1);
            throw new NegocioException("Muitas tentativas erradas. Aguarde " + minutos + " minuto(s) e tente de novo.");
        }

        Usuario usuario = usuarios.findByCodigoIgnoreCase(req.codigo().trim())
                .filter(u -> senhaConfere(req.senha(), u.getSenha()))
                .orElse(null);

        if (usuario == null) {
            registrarErro(chave, agora);
            throw new NegocioException("Usuário ou senha inválidos.");
        }
        if (!usuario.isAtivo()) {
            throw new NegocioException("Usuário desativado. Procure um administrador.");
        }

        tentativas.remove(chave);
        sessoes.apagarExpiradas(agora);

        String token = SecurityUtils.novoToken();
        SessaoUsuario s = new SessaoUsuario();
        s.setTokenHash(SecurityUtils.sha256(token));
        s.setIdUsuario(usuario.getId());
        s.setCriadoEm(agora);
        s.setExpiraEm(agora.plus(DURACAO_SESSAO));
        s.setIp(limitar(ip, 64));
        s.setNavegador(limitar(navegador, 255));
        sessoes.save(s);

        usuario.setUltimoAcesso(agora);
        usuarios.save(usuario);

        log.info("Login de '{}' a partir de {}", usuario.getCodigo(), ip);
        return new LoginResponse(token, DataHora.formatar(s.getExpiraEm()), UsuarioDTO.de(usuario));
    }

    private boolean senhaConfere(String senha, String hash) {
        try {
            return hash != null && encoder.matches(senha, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void registrarErro(String chave, LocalDateTime agora) {
        Tentativas t = tentativas.computeIfAbsent(chave, k -> new Tentativas());
        synchronized (t) {
            if (t.bloqueadoAte != null && !t.bloqueadoAte.isAfter(agora)) {
                t.erros = 0;
                t.bloqueadoAte = null;
            }
            t.erros++;
            if (t.erros >= MAX_TENTATIVAS) {
                t.bloqueadoAte = agora.plus(BLOQUEIO);
                log.warn("Login '{}' bloqueado por {} minutos após {} erros", chave, BLOQUEIO.toMinutes(), t.erros);
            }
        }
    }

    @Transactional
    public void logout(UsuarioLogado logado) {
        sessoes.deleteById(logado.tokenHash());
    }

    @Transactional(readOnly = true)
    public UsuarioDTO eu(UsuarioLogado logado) {
        return usuarios.findById(logado.id()).map(UsuarioDTO::de)
                .orElseThrow(() -> new NegocioException("Usuário não encontrado."));
    }

    /** Troca a própria senha e encerra as outras sessões abertas desse usuário. */
    @Transactional
    public void alterarSenha(UsuarioLogado logado, AlterarSenhaRequest req) {
        Usuario u = usuarios.findById(logado.id()).orElseThrow(() -> new NegocioException("Usuário não encontrado."));
        if (req == null || !senhaConfere(req.senhaAtual() == null ? "" : req.senhaAtual(), u.getSenha())) {
            throw new NegocioException("Senha atual incorreta.");
        }
        validarSenha(req.novaSenha());
        if (encoder.matches(req.novaSenha(), u.getSenha())) {
            throw new NegocioException("A nova senha deve ser diferente da atual.");
        }
        u.setSenha(encoder.encode(req.novaSenha()));
        usuarios.save(u);
        sessoes.apagarDoUsuario(u.getId());
    }

    public static void validarSenha(String senha) {
        if (senha == null || senha.length() < SENHA_MINIMA) {
            throw new NegocioException("A senha deve ter pelo menos " + SENHA_MINIMA + " caracteres.");
        }
        if (senha.length() > 72) {
            throw new NegocioException("A senha deve ter no máximo 72 caracteres.");
        }
        if (!senha.matches(".*[A-Za-z].*") || !senha.matches(".*\\d.*")) {
            throw new NegocioException("A senha deve conter letras e números.");
        }
    }

    private static String limitar(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
